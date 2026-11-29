package com.noa.throwingdisc.client;

import com.noa.throwingdisc.ThrowingDiscMod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ThrowingDiscClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ThrowingDiscMod.DISC_ENTITY, ThrowingDiscRenderer::new);
	}
}
