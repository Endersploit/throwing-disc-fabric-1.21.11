package com.noa.throwingdisc.client;

import com.noa.throwingdisc.ThrowingDiscEntity;

import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.state.FlyingItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.math.RotationAxis;

/** Renders the disc as its actual item model, lying flat and spinning like a frisbee. */
public class ThrowingDiscRenderer extends EntityRenderer<ThrowingDiscEntity, ThrowingDiscRenderer.State> {
	private static final float SPIN_DEGREES_PER_TICK = 60.0f;
	private static final float SCALE = 0.75f;

	private final ItemModelManager itemModelManager;

	public ThrowingDiscRenderer(EntityRendererFactory.Context ctx) {
		super(ctx);
		this.itemModelManager = ctx.getItemModelManager();
		this.shadowRadius = 0.1f;
	}

	public static class State extends FlyingItemEntityRenderState {
		public float spin;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void updateRenderState(ThrowingDiscEntity entity, State state, float tickProgress) {
		super.updateRenderState(entity, state, tickProgress);
		state.spin = (entity.age + tickProgress) * SPIN_DEGREES_PER_TICK;
		this.itemModelManager.updateForNonLivingEntity(state.itemRenderState, entity.getDiscStack(), ItemDisplayContext.FIXED, entity);
	}

	@Override
	public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
		matrices.push();
		matrices.translate(0.0f, 0.1f, 0.0f);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.spin));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
		matrices.scale(SCALE, SCALE, SCALE);
		state.itemRenderState.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
		matrices.pop();
		super.render(state, matrices, queue, camera);
	}
}
