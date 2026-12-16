package com.simibubi.create.content.redstone.link;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/**
 * The redstone link's block entity renderer: its two frequency items (Create registered SmartBlockEntityRenderer,
 * which called LinkRenderer.renderOnBlockEntity).
 */
public class RedstoneLinkRenderer implements BlockEntityRenderer<RedstoneLinkBlockEntity, RedstoneLinkRenderer.State> {

	private final ItemModelResolver itemModelResolver;

	public RedstoneLinkRenderer(BlockEntityRendererProvider.Context context) {
		itemModelResolver = context.itemModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		public final LinkRenderer.Slots slots = new LinkRenderer.Slots();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(RedstoneLinkBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.slots.extract(be, itemModelResolver, cameraPosition);
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		state.slots.submit(ms, collector, state.lightCoords);
	}

}
