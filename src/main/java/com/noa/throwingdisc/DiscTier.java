package com.noa.throwingdisc;

public enum DiscTier {
	// Trailer/wiki: projectile damage ranges from 7 to 9 HP across the tiers.
	COPPER("copper", 7.0f),
	IRON("iron", 8.0f),
	GOLDEN("golden", 7.0f),
	DIAMOND("diamond", 8.5f),
	NETHERITE("netherite", 9.0f);

	private final String name;
	private final float damage;

	DiscTier(String name, float damage) {
		this.name = name;
		this.damage = damage;
	}

	public String itemName() {
		return name + "_throwing_disc";
	}

	public float damage() {
		return damage;
	}
}
