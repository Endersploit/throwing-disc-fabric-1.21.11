package com.noa.throwingdisc;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.BlockState;
import net.minecraft.block.DecoratedPotBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * The throwing disc projectile. Behaviour (from the TwitchCon 2026 reveal / official game drop article):
 * flies straight (no gravity) in the direction the thrower looks, spinning; passes through and hurts every mob in its
 * path; flies back to the thrower after a short distance (about 1 second) and hurts anything on the way back;
 * ricochets off hard surfaces, getting faster and staying airborne longer with each bounce. Fully server-controlled;
 * clients only interpolate along the synced velocity.
 */
public class ThrowingDiscEntity extends ProjectileEntity {
	private static final TrackedData<ItemStack> STACK =
		DataTracker.registerData(ThrowingDiscEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);

	public static final double BASE_SPEED = 1.2;       // blocks per tick when thrown
	public static final int BASE_OUTBOUND_TICKS = 10;  // ~1 second round trip without ricochet
	public static final int RICOCHET_EXTRA_TICKS = 6;  // each ricochet extends airtime
	public static final double RICOCHET_SPEED_FACTOR = 1.2;
	public static final double MAX_SPEED = 3.0;
	public static final int MAX_OUTBOUND_TICKS = 100;   // after 5 seconds airborne it stops ricocheting and flies home
	public static final int MAX_LIFETIME = 20 * 15;

	private float damage = 8.0f;
	private boolean thrownFromOffhand;
	private boolean creative;
	private int outboundTicks = BASE_OUTBOUND_TICKS;
	private int flightTicks;
	private boolean returning;
	private double speed = BASE_SPEED;
	private boolean returned;
	private int halfPoints; // 0 or 1: a pending half durability point from an odd number of bounces
	private final Set<UUID> alreadyHit = new HashSet<>();

	public ThrowingDiscEntity(EntityType<? extends ThrowingDiscEntity> type, World world) {
		super(type, world);
		this.noClip = false;
	}

	public ThrowingDiscEntity(ServerWorld world, PlayerEntity owner, ItemStack stack, Hand hand, float damage, boolean creative) {
		this(ThrowingDiscMod.DISC_ENTITY, world);
		this.setOwner(owner);
		this.dataTracker.set(STACK, stack);
		NbtComponent carried = stack.get(DataComponentTypes.CUSTOM_DATA);
		this.halfPoints = carried == null ? 0 : carried.copyNbt().getInt("HalfDurability", 0);
		this.thrownFromOffhand = hand == Hand.OFF_HAND;
		this.damage = damage;
		this.creative = creative;
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		builder.add(STACK, ItemStack.EMPTY);
	}

	public ItemStack getDiscStack() {
		return this.dataTracker.get(STACK);
	}

	public void launch(Vec3d direction) {
		Vec3d dir = direction.normalize();
		this.setVelocity(dir.multiply(speed));
		this.setYaw((float) (Math.atan2(dir.x, dir.z) * 180.0 / Math.PI));
		this.lastYaw = this.getYaw();
	}

	@Override
	public boolean hasNoGravity() {
		return true;
	}

	@Override
	public void tick() {
		// Intentionally not calling ProjectileEntity#tick: movement/collision is fully custom.
		this.baseTick();
		if (this.getEntityWorld().isClient()) {
			this.setPosition(this.getEntityPos().add(this.getVelocity()));
			return;
		}
		ServerWorld world = (ServerWorld) this.getEntityWorld();
		flightTicks++;

		Entity ownerEntity = this.getOwner();
		PlayerEntity owner = ownerEntity instanceof PlayerEntity p && p.isAlive() && !p.isRemoved() ? p : null;
		if (owner == null || flightTicks > MAX_LIFETIME) {
			dropAndDiscard();
			return;
		}

		if (!returning && (flightTicks >= outboundTicks || flightTicks >= MAX_OUTBOUND_TICKS)) {
			startReturn();
		}

		if (returning) {
			Vec3d target = owner.getEntityPos().add(0, owner.getHeight() * 0.6, 0);
			Vec3d to = target.subtract(this.getEntityPos());
			double dist = to.length();
			if (dist < Math.max(1.0, speed * 0.8) ) {
				catchDisc(owner);
				return;
			}
			this.setVelocity(to.multiply(speed / dist));
		}

		Vec3d start = this.getEntityPos();
		Vec3d vel = this.getVelocity();
		Vec3d end = start.add(vel);

		// Block collision (only while flying out; the way back homes onto the owner)
		BlockHitResult blockHit = null;
		if (!returning) {
			BlockHitResult hit = world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, this));
			if (hit.getType() == HitResult.Type.BLOCK) {
				blockHit = hit;
			}
		}
		Vec3d moveEnd = blockHit != null ? blockHit.getPos() : end;

		hitEntities(world, owner, start, moveEnd);

		if (blockHit != null) {
			BlockState state = world.getBlockState(blockHit.getBlockPos());
			if (state.getBlock() instanceof DecoratedPotBlock) {
				// Like other projectiles, discs break decorated pots and keep flying.
				state.onProjectileHit(world, state, blockHit, this);
				this.setPosition(end);
			} else {
				ricochet(world, blockHit);
			}
		} else {
			this.setPosition(end);
		}

		// Face along the flight; the renderer adds the spin.
		this.velocityDirty = true;
		if (flightTicks % 4 == 0) {
			world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.35f, 1.7f);
		}
	}

	private void startReturn() {
		returning = true;
		alreadyHit.clear(); // the disc can hit things again on the way back
	}

	private boolean isBroken(ItemStack stack) {
		return stack.isDamageable() && stack.getDamage() >= stack.getMaxDamage();
	}

	/** Each ricochet costs 0.5 durability. Returns true if the disc broke. */
	private boolean bounceDamage(ServerWorld world) {
		if (creative) {
			return false;
		}
		halfPoints++;
		if (halfPoints < 2) {
			return false;
		}
		halfPoints = 0;
		ItemStack stack = getDiscStack().copy();
		stack.setDamage(Math.min(stack.getMaxDamage(), stack.getDamage() + 1));
		this.dataTracker.set(STACK, stack);
		if (isBroken(stack)) {
			breakDisc(world);
			return true;
		}
		return false;
	}

	private void breakDisc(ServerWorld world) {
		world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_ITEM_BREAK.value(), SoundCategory.PLAYERS, 0.8f, 0.8f + world.random.nextFloat() * 0.4f);
		returned = true;
		this.discard();
	}

	/** Stack to hand back to the player, carrying over a pending half durability point. */
	private ItemStack stackToReturn() {
		ItemStack stack = getDiscStack().copy();
		NbtCompound nbt = new NbtCompound();
		NbtComponent existing = stack.get(DataComponentTypes.CUSTOM_DATA);
		if (existing != null) {
			nbt = existing.copyNbt();
		}
		if (halfPoints > 0) {
			nbt.putInt("HalfDurability", halfPoints);
			stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
		} else if (existing != null) {
			nbt.remove("HalfDurability");
			if (nbt.isEmpty()) {
				stack.remove(DataComponentTypes.CUSTOM_DATA);
			} else {
				stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));
			}
		}
		return stack;
	}

	private void ricochet(ServerWorld world, BlockHitResult hit) {
		if (bounceDamage(world)) {
			return;
		}
		Direction side = hit.getSide();
		Vec3d normal = new Vec3d(side.getOffsetX(), side.getOffsetY(), side.getOffsetZ());
		Vec3d vel = this.getVelocity();
		Vec3d reflected = vel.subtract(normal.multiply(2.0 * vel.dotProduct(normal))).normalize();
		speed = Math.min(MAX_SPEED, speed * RICOCHET_SPEED_FACTOR);
		outboundTicks += RICOCHET_EXTRA_TICKS;
		this.setPosition(hit.getPos().add(normal.multiply(0.1)));
		this.setVelocity(reflected.multiply(speed));
		alreadyHit.clear();
		world.playSound(null, getX(), getY(), getZ(), SoundEvents.ENTITY_ARROW_HIT, SoundCategory.PLAYERS, 0.8f, 1.5f);
		world.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_SHIELD_BLOCK.value(), SoundCategory.PLAYERS, 0.35f, 1.9f);
	}

	private void hitEntities(ServerWorld world, PlayerEntity owner, Vec3d from, Vec3d to) {
		Box sweep = new Box(from, to).expand(0.3);
		List<Entity> list = world.getOtherEntities(this, sweep, e -> e != owner && this.canHit(e) && !alreadyHit.contains(e.getUuid()));
		for (Entity target : list) {
			Box box = target.getBoundingBox().expand(0.25);
			if (box.contains(from) || box.raycast(from, to).isPresent()) {
				alreadyHit.add(target.getUuid());
				DamageSource source = world.getDamageSources().thrown(this, owner);
				if (target.damage(world, source, damage) && target instanceof LivingEntity living) {
					// extra push along the disc's flight direction
					Vec3d push = this.getVelocity().normalize().multiply(0.3);
					living.addVelocity(push.x, 0.1, push.z);
					living.velocityDirty = true;
				}
			}
		}
	}

	private void catchDisc(PlayerEntity player) {
		returned = true;
		ItemStack stack = stackToReturn();
		if (!creative && isBroken(stack)) {
			breakDisc((ServerWorld) this.getEntityWorld());
			return;
		}
		if (!creative && !stack.isEmpty()) {
			Hand hand = thrownFromOffhand ? Hand.OFF_HAND : Hand.MAIN_HAND;
			if (player.getStackInHand(hand).isEmpty()) {
				player.setStackInHand(hand, stack);
			} else if (!player.getInventory().insertStack(stack)) {
				player.dropItem(stack, false);
			}
		}
		this.getEntityWorld().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_ITEM_PICKUP,
			SoundCategory.PLAYERS, 0.4f, 1.6f);
		this.discard();
	}

	private void dropAndDiscard() {
		returned = true;
		ItemStack stack = stackToReturn();
		if (!creative && isBroken(stack)) {
			breakDisc((ServerWorld) this.getEntityWorld());
			return;
		}
		if (!creative && !stack.isEmpty()) {
			this.dropStack((ServerWorld) this.getEntityWorld(), stack);
		}
		this.discard();
	}

	@Override
	protected boolean canHit(Entity entity) {
		return entity != this.getOwner() && super.canHit(entity);
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.put("Disc", ItemStack.CODEC, getDiscStack());
		view.putFloat("Damage", damage);
		view.putBoolean("Offhand", thrownFromOffhand);
		view.putBoolean("Creative", creative);
		view.putBoolean("Returning", returning);
		view.putInt("Outbound", outboundTicks);
		view.putInt("Flight", flightTicks);
		view.putDouble("Speed", speed);
		view.putInt("Half", halfPoints);
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		view.read("Disc", ItemStack.CODEC).ifPresent(s -> this.dataTracker.set(STACK, s));
		damage = view.getFloat("Damage", 8.0f);
		thrownFromOffhand = view.getBoolean("Offhand", false);
		creative = view.getBoolean("Creative", false);
		returning = view.getBoolean("Returning", false);
		outboundTicks = view.getInt("Outbound", BASE_OUTBOUND_TICKS);
		flightTicks = view.getInt("Flight", 0);
		speed = view.getDouble("Speed", BASE_SPEED);
		halfPoints = view.getInt("Half", 0);
	}
}
