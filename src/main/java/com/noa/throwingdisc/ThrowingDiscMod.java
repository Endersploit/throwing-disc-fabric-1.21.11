package com.noa.throwingdisc;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ThrowingDiscMod implements ModInitializer {
	public static final String MOD_ID = "throwing_disc";

	public static final RegistryKey<EntityType<?>> DISC_ENTITY_KEY =
		RegistryKey.of(RegistryKeys.ENTITY_TYPE, id("throwing_disc"));

	public static final EntityType<ThrowingDiscEntity> DISC_ENTITY = Registry.register(
		Registries.ENTITY_TYPE, DISC_ENTITY_KEY,
		EntityType.Builder.<ThrowingDiscEntity>create(ThrowingDiscEntity::new, SpawnGroup.MISC)
			.dimensions(0.5f, 0.15f)
			.maxTrackingRange(8)
			.trackingTickInterval(1)
			.build(DISC_ENTITY_KEY));

	public static final Item WOODEN = registerDisc(DiscTier.WOODEN);
	public static final Item STONE = registerDisc(DiscTier.STONE);
	public static final Item COPPER = registerDisc(DiscTier.COPPER);
	public static final Item IRON = registerDisc(DiscTier.IRON);
	public static final Item GOLDEN = registerDisc(DiscTier.GOLDEN);
	public static final Item DIAMOND = registerDisc(DiscTier.DIAMOND);
	public static final Item NETHERITE = registerDisc(DiscTier.NETHERITE);

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	private static Item registerDisc(DiscTier tier) {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id(tier.itemName()));
		Item.Settings settings = new Item.Settings().registryKey(key).maxDamage(tier.durability()).repairable(repairItem(tier));
		if (tier == DiscTier.NETHERITE) {
			settings = settings.fireproof();
		}
		return Registry.register(Registries.ITEM, key, new ThrowingDiscItem(tier, settings));
	}

	private static Item repairItem(DiscTier tier) {
		return switch (tier) {
			case WOODEN -> Items.OAK_PLANKS;
			case STONE -> Items.COBBLESTONE;
			case COPPER -> Items.COPPER_INGOT;
			case IRON -> Items.IRON_INGOT;
			case GOLDEN -> Items.GOLD_INGOT;
			case DIAMOND -> Items.DIAMOND;
			case NETHERITE -> Items.NETHERITE_INGOT;
		};
	}

	@Override
	public void onInitialize() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
			entries.add(WOODEN);
			entries.add(STONE);
			entries.add(COPPER);
			entries.add(IRON);
			entries.add(GOLDEN);
			entries.add(DIAMOND);
			entries.add(NETHERITE);
		});
	}
}
