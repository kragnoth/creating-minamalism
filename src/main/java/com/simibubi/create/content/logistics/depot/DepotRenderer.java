package com.simibubi.create.content.logistics.depot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;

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
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's DepotRenderer on the 26.1.2 render-state pipeline: the held and incoming
 * {@link TransportedItemStack}s slide in from the side they were inserted from (interpolated belt position / side
 * offset) at their own angle; processing outputs sit in a ring around the centre at seeded random angles. Upright
 * items ({@code create:upright_on_belt}, fluid containers) face the camera.
 * <p>
 * 26.1.2: Create's "is gui3d" check uses {@link ItemStackRenderState#usesBlockLight()}; Flywheel's nudge is a tiny
 * y offset per entry.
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
		state.main.clear();
		state.outputs.clear();
		DepotBehaviour depotBehaviour = be.getDepotBehaviour();
		if (depotBehaviour == null)
			return;

		Vec3 itemPosition = Vec3.atCenterOf(be.getBlockPos());
		Vec3 diff = itemPosition.subtract(cameraPosition);
		state.cameraYRot = (float) (Mth.atan2(diff.x, diff.z) + Math.PI);
		int seed = (int) be.getBlockPos()
			.asLong();

		List<TransportedItemStack> mains = new ArrayList<>(depotBehaviour.incoming);
		if (depotBehaviour.heldItem != null)
			mains.add(depotBehaviour.heldItem);

		for (TransportedItemStack tis : mains) {
			if (tis.stack.isEmpty())
				continue;
			Entry entry = new Entry();
			float offset = Mth.lerp(partialTicks, tis.prevBeltPosition, tis.beltPosition);
			float sideOffset = Mth.lerp(partialTicks, tis.prevSideOffset, tis.sideOffset);
			if (tis.insertedFrom.getAxis()
				.isHorizontal()) {
				Vec3 offsetVec = Vec3.atLowerCornerOf(tis.insertedFrom.getOpposite()
						.getUnitVec3i())
					.scale(.5f - offset);
				boolean alongX = tis.insertedFrom.getClockWise()
					.getAxis() == Direction.Axis.X;
				if (!alongX)
					sideOffset *= -1;
				entry.x = (float) offsetVec.x + (alongX ? sideOffset : 0);
				entry.z = (float) offsetVec.z + (alongX ? 0 : sideOffset);
			}
			fill(be, entry, tis.stack, tis.angle, seed++);
			state.main.add(entry);
		}

		DepotBehaviour.OutputBuffer buffer = depotBehaviour.processingOutputBuffer;
		for (int i = 0; i < buffer.getSlots(); i++) {
			ItemStack stack = buffer.getStackInSlot(i);
			if (stack.isEmpty())
				continue;
			Entry entry = new Entry();
			entry.slot = i;
			Random r = new Random(i + 1);
			int angle = (int) (360 * r.nextFloat());
			fill(be, entry, stack, entry.upright ? angle + 90 : angle, seed++);
			if (entry.upright)
				entry.angle = angle + 90;
			state.outputs.add(entry);
		}
	}

	private void fill(DepotBlockEntity be, Entry entry, ItemStack stack, int angle, int seed) {
		itemModelResolver.updateForTopItem(entry.item, stack, ItemDisplayContext.FIXED, be.getLevel(), null, seed);
		entry.count = stack.getCount();
		entry.angle = angle;
		entry.upright = BeltHelper.isItemUpright(stack);
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		ms.pushPose();
		ms.translate(.5f, 15 / 16f, .5f);

		// Render main items
		for (Entry entry : state.main) {
			ms.pushPose();
			ms.translate(entry.x, 0, entry.z);
			renderItem(ms, collector, state.lightCoords, entry, new Random(0), state.cameraYRot);
			ms.popPose();
		}

		// Render output items
		for (Entry entry : state.outputs) {
			int i = entry.slot;
			ms.pushPose();
			ms.translate(0, i / 512f, 0); // Flywheel nudge: keeps overlapping outputs from z-fighting
			ms.mulPose(Axis.YP.rotationDegrees(360 / 8f * i));
			ms.translate(.35f, 0, 0);
			if (entry.upright)
				ms.mulPose(Axis.YP.rotationDegrees(-(360 / 8f * i)));
			renderItem(ms, collector, state.lightCoords, entry, new Random(i + 1), state.cameraYRot);
			ms.popPose();
		}

		ms.popPose();
	}

	/** Create's DepotRenderer.renderItem. */
	private static void renderItem(PoseStack ms, SubmitNodeCollector collector, int light, Entry entry, Random r,
		float cameraYRot) {
		ItemStackRenderState item = entry.item;
		int count = Mth.log2(Math.max(entry.count, 1)) / 2;
		boolean blockItem = item.usesBlockLight();
		boolean renderUpright = entry.upright;

		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(entry.angle));

		if (renderUpright) {
			ms.mulPose(Axis.YP.rotation(cameraYRot));
			ms.translate(0, 3 / 32d, -1 / 16f);
		}

		for (int i = 0; i <= count; i++) {
			ms.pushPose();
			if (blockItem)
				ms.translate(r.nextFloat() * .0625f * i, 0, r.nextFloat() * .0625f * i);

			ms.scale(.5f, .5f, .5f);

			if (!blockItem && !renderUpright) {
				ms.translate(0, -3 / 16f, 0);
				ms.mulPose(Axis.XP.rotationDegrees(90));
			}
			item.submit(ms, collector, light, OverlayTexture.NO_OVERLAY, 0);
			ms.popPose();

			if (!renderUpright) {
				if (!blockItem)
					ms.mulPose(Axis.YP.rotationDegrees(10));
				ms.translate(0, blockItem ? 1 / 64d : 1 / 16d, 0);
			} else
				ms.translate(0, 0, -1 / 16f);
		}

		ms.popPose();
	}

	public static class Entry {
		public final ItemStackRenderState item = new ItemStackRenderState();
		public int count;
		public int angle;
		public boolean upright;
		public float x;
		public float z;
		public int slot;
	}

	public static class State extends BlockEntityRenderState {
		public final List<Entry> main = new ArrayList<>();
		public final List<Entry> outputs = new ArrayList<>();
		public float cameraYRot;
	}

}
