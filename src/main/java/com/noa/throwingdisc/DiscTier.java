package com.noa.throwingdisc;

public enum DiscTier {
	// Each disc has the same damage and durability as the sword of the same material.
	WOODEN("wooden", 4.0f, 59),
	STONE("stone", 5.0f, 131),
	COPPER("copper", 5.0f, 190),
	IRON("iron", 6.0f, 250),
	GOLDEN("golden", 4.0f, 32),
	DIAMOND("diamond", 7.0f, 1561),
	NETHERITE("netherite", 8.0f, 2031);

	private final String name;
	private final float damage;
	private final int durability;

	DiscTier(String name, float damage, int durability) {
		this.durability = durability;
		this.name = name;
		this.damage = damage;
	}

	public String itemName() {
		return name + "_throwing_disc";
	}

	public int durability() {
		return durability;
	}

	public float damage() {
		return damage;
	}
}
