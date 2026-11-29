package com.noa.throwingdisc;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class ThrowingDiscItem extends Item {
	private final DiscTier tier;

	public ThrowingDiscItem(DiscTier tier, Settings settings) {
		super(settings);
		this.tier = tier;
	}

	public DiscTier getTier() {
		return tier;
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		ItemStack held = user.getStackInHand(hand);
		if (world instanceof ServerWorld serverWorld) {
			ItemStack thrown = held.copyWithCount(1);
			if (!user.getAbilities().creativeMode) {
				// every throw costs 1 durability (the disc breaks when it is caught/bounces at 0)
				thrown.setDamage(Math.min(thrown.getMaxDamage(), thrown.getDamage() + 1));
			}
			ThrowingDiscEntity disc = new ThrowingDiscEntity(serverWorld, user, thrown, hand, tier.damage(),
				user.getAbilities().creativeMode);
			Vec3d look = user.getRotationVec(1.0f);
			disc.setPosition(user.getEyePos().add(look.multiply(0.4)).subtract(0, 0.15, 0));
			disc.launch(look);
			serverWorld.spawnEntity(disc);
			serverWorld.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ITEM_TRIDENT_THROW.value(),
				SoundCategory.PLAYERS, 0.8f, 1.4f);
			if (!user.getAbilities().creativeMode) {
				held.decrement(1);
			}
		}
		user.swingHand(hand, true);
		user.incrementStat(net.minecraft.stat.Stats.USED.getOrCreateStat(this));
		return ActionResult.SUCCESS;
	}
}
