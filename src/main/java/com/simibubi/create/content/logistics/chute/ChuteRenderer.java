package com.simibubi.create.content.logistics.chute;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.logistics.chute.ChuteBlock.Shape;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's ChuteRenderer on the 26.1.2 render-state pipeline: the item tumbling down a windowed chute, or
 * hanging below a chute that pulls it up from a belt / the ground.
 */
public class ChuteRenderer implements BlockEntityRenderer<ChuteBlockEntity, ChuteRenderer.State> {

	private final ItemModelResolver itemModelResolver;

	public ChuteRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		public boolean hasItem;
		public final ItemStackRenderState item = new ItemStackRenderState();
		public float itemPosition;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ChuteBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.hasItem = false;
		if (be.item.isEmpty())
			return;
		BlockState blockState = be.getBlockState();
		if (!(blockState.getBlock() instanceof ChuteBlock) || blockState.getValue(ChuteBlock.FACING) != Direction.DOWN)
			return;
		state.itemPosition = be.itemPosition.getValue(partialTicks);
		if (blockState.getValue(ChuteBlock.SHAPE) != Shape.WINDOW
			&& (be.bottomPullDistance == 0 || state.itemPosition > .5f))
			return;
		state.hasItem = true;
		itemModelResolver.updateForTopItem(state.item, be.item, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.hasItem)
			return;
		ms.pushPose();
		ms.translate(.5f, .5f, .5f);
		float itemScale = .5f;
		float itemPosition = state.itemPosition;
		ms.translate(0, -.5 + itemPosition, 0);
		ms.scale(itemScale, itemScale, itemScale);
		ms.mulPose(Axis.XP.rotationDegrees(itemPosition * 180));
		ms.mulPose(Axis.YP.rotationDegrees(itemPosition * 180));
		state.item.submit(ms, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		ms.popPose();
	}

	@Override
	public AABB getRenderBoundingBox(ChuteBlockEntity be) {
		return new AABB(be.getBlockPos()).expandTowards(0, -3, 0);
	}

}
