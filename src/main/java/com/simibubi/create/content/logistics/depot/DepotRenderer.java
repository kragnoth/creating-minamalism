package com.simibubi.create.content.logistics.depot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's DepotRenderer onto the 26.1.2 extract/submit pipeline: the main stack
 * in the middle, output buffer items in a ring around it, each slot at its own random angle.
 * Bigger stacks render as a pile (flat items fanned 10 degrees per layer, block items
 * jittered sideways), so the pile visibly grows as crafts land. Flat items lie down,
 * block items stand. Not ported: the slide-in animation and
 * camera-facing "upright" items.
 */
public class DepotRenderer implements BlockEntityRenderer<DepotBlockEntity, DepotRenderer.State> {

	private final ItemModelResolver itemModelResolver;

	public DepotRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(DepotBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		int seed = (int) be.getBlockPos()
			.asLong();
		state.main = extract(be, be.getHeldItem(), seed);
		state.mainCount = be.getHeldItem()
			.getCount();
		state.outputs.clear();
		state.outputCounts.clear();
		List<ItemStack> outputs = be.getOutputs();
		for (int i = 0; i < outputs.size(); i++) {
			state.outputs.add(extract(be, outputs.get(i), seed + i + 1));
			state.outputCounts.add(outputs.get(i)
				.getCount());
		}
	}

	private ItemStackRenderState extract(DepotBlockEntity be, ItemStack stack, int seed) {
		ItemStackRenderState itemState = new ItemStackRenderState();
		itemModelResolver.updateForTopItem(itemState, stack, ItemDisplayContext.FIXED, be.getLevel(), null, seed);
		return itemState;
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		ms.pushPose();
		ms.translate(.5f, 13 / 16f, .5f);

		if (!state.main.isEmpty())
			submitItem(ms, collector, state.main, state.mainCount, 0, new Random(0), state.lightCoords);

		for (int i = 0; i < state.outputs.size(); i++) {
			ItemStackRenderState output = state.outputs.get(i);
			if (output.isEmpty())
				continue;
			ms.pushPose();
			ms.translate(0, i / 512f, 0); // Create's nudge: keeps overlapping outputs from z-fighting
			ms.mulPose(Axis.YP.rotationDegrees(360 / 8f * i));
			ms.translate(.35f, 0, 0);
			Random r = new Random(i + 1);
			int angle = (int) (360 * r.nextFloat());
			submitItem(ms, collector, output, state.outputCounts.get(i), angle, r, state.lightCoords);
			ms.popPose();
		}

		ms.popPose();
	}

	private static void submitItem(PoseStack ms, SubmitNodeCollector collector, ItemStackRenderState item, int stackSize,
		int angle, Random r, int light) {
		boolean blockItem = item.usesBlockLight();
		int count = Mth.log2(Math.max(stackSize, 1)) / 2;

		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(angle));
		for (int i = 0; i <= count; i++) {
			ms.pushPose();
			if (blockItem) {
				ms.translate(r.nextFloat() * .0625f * i, 1 / 8f, r.nextFloat() * .0625f * i);
				ms.scale(.5f, .5f, .5f);
			} else {
				ms.translate(0, 1 / 64f, 0);
				ms.mulPose(Axis.XP.rotationDegrees(90));
				ms.scale(.5f, .5f, .5f);
			}
			item.submit(ms, collector, light, OverlayTexture.NO_OVERLAY, 0);
			ms.popPose();
			ms.translate(0, blockItem ? 1 / 64f : 1 / 32f, 0);
			if (!blockItem)
				ms.mulPose(Axis.YP.rotationDegrees(10));
		}
		ms.popPose();
	}

	public static class State extends BlockEntityRenderState {
		public ItemStackRenderState main = new ItemStackRenderState();
		public int mainCount;
		public final List<ItemStackRenderState> outputs = new ArrayList<>();
		public final List<Integer> outputCounts = new ArrayList<>();
	}

}
