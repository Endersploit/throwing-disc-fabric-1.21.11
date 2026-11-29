package com.noa.throwingdisc;

public enum DiscTier {
	// Each disc does the same damage as the sword of the same material.
	WOODEN("wooden", 4.0f),
	STONE("stone", 5.0f),
	COPPER("copper", 5.0f),
	IRON("iron", 6.0f),
	GOLDEN("golden", 4.0f),
	DIAMOND("diamond", 7.0f),
	NETHERITE("netherite", 8.0f);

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
