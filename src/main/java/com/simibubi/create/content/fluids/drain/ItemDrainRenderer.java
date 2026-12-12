package com.simibubi.create.content.fluids.drain;

import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.lib.render.FluidRenderer;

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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's ItemDrainRenderer on the 26.1.2 render-state pipeline: the tank's fluid, the item rolling across
 * the top (tumbling as it moves, upright items facing the camera), and the stream of fluid pouring out of it while
 * it is emptied.
 * <p>
 * 26.1.2: Create's "is gui3d" check uses {@link ItemStackRenderState#usesBlockLight()}; Flywheel's nudge is left out
 * (the item sits on its own above the grate).
 */
public class ItemDrainRenderer implements BlockEntityRenderer<ItemDrainBlockEntity, ItemDrainRenderer.State> {

	private final ItemModelResolver itemModelResolver;

	public ItemDrainRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class State extends BlockEntityRenderState {
		public FluidStack fluid = FluidStack.EMPTY;
		public float level;

		public FluidStack streamFluid = FluidStack.EMPTY;
		public int processingTicks;
		public float processingPT;

		public boolean hasItem;
		public final ItemStackRenderState item = new ItemStackRenderState();
		public int count;
		public boolean upright;
		public Direction insertedFrom = Direction.UP;
		public float offset;
		public float sideOffset;
		public float yRot;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ItemDrainBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);

		state.fluid = FluidStack.EMPTY;
		state.level = 0;
		SmartFluidTankBehaviour tank = be.getTank();
		if (tank != null) {
			TankSegment primaryTank = tank.getPrimaryTank();
			state.fluid = primaryTank.getRenderedFluid()
				.copy();
			state.level = primaryTank.getFluidLevel()
				.getValue(partialTicks);
		}

		state.processingTicks = be.getProcessingTicks();
		state.processingPT = be.getProcessingTicks() - partialTicks;
		state.streamFluid = FluidStack.EMPTY;
		state.hasItem = false;

		TransportedItemStack transported = be.getHeldItem();
		if (transported == null || transported.stack.isEmpty())
			return;

		ItemStack heldItemStack = transported.stack;
		FluidStack fromItem = GenericItemEmptying.emptyItem(be.getLevel(), heldItemStack, true)
			.getFirst();
		state.streamFluid = fromItem.isEmpty() ? state.fluid : fromItem;

		Direction insertedFrom = transported.insertedFrom;
		if (!insertedFrom.getAxis()
			.isHorizontal())
			return;

		state.hasItem = true;
		state.insertedFrom = insertedFrom;
		state.offset = Mth.lerp(partialTicks, transported.prevBeltPosition, transported.beltPosition);
		state.sideOffset = Mth.lerp(partialTicks, transported.prevSideOffset, transported.sideOffset);
		state.count = heldItemStack.getCount();
		state.upright = BeltHelper.isItemUpright(heldItemStack);
		itemModelResolver.updateForTopItem(state.item, heldItemStack, ItemDisplayContext.FIXED, be.getLevel(), null,
			0);

		if (state.upright) {
			Vec3 itemPosition = VecHelper.getCenterOf(be.getBlockPos());
			Vec3 offsetVec = Vec3.atLowerCornerOf(insertedFrom.getOpposite()
					.getUnitVec3i())
				.scale(.5f - state.offset);
			float verticalAngle = insertedFrom.getAxisDirection()
				.getStep() * state.offset * 360;
			Vec3 diff = itemPosition.add(offsetVec)
				.subtract(cameraPosition);
			if (insertedFrom.getAxis() != Direction.Axis.X)
				diff = VecHelper.rotate(diff, verticalAngle, Direction.Axis.X);
			if (insertedFrom.getAxis() != Direction.Axis.Z)
				diff = VecHelper.rotate(diff, -verticalAngle, Direction.Axis.Z);
			state.yRot = (float) Mth.atan2(diff.z, -diff.x);
		}
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		submitFluid(state, ms, collector);
		if (state.hasItem)
			submitItem(state, ms, collector);
	}

	private static void submitItem(State state, PoseStack ms, SubmitNodeCollector collector) {
		int light = state.lightCoords;
		Direction insertedFrom = state.insertedFrom;

		ms.pushPose();
		ms.translate(.5f, 15 / 16f, .5f);
		float offset = state.offset;
		float sideOffset = state.sideOffset;

		Vec3 offsetVec = Vec3.atLowerCornerOf(insertedFrom.getOpposite()
				.getUnitVec3i())
			.scale(.5f - offset);
		ms.translate(offsetVec.x, offsetVec.y, offsetVec.z);
		boolean alongX = insertedFrom.getClockWise()
			.getAxis() == Direction.Axis.X;
		if (!alongX)
			sideOffset *= -1;
		ms.translate(alongX ? sideOffset : 0, 0, alongX ? 0 : sideOffset);

		ItemStackRenderState item = state.item;
		Random r = new Random(0);
		int count = Mth.log2(Math.max(state.count, 1)) / 2;
		boolean renderUpright = state.upright;
		boolean blockItem = item.usesBlockLight();

		if (renderUpright)
			ms.translate(0, 3 / 32d, 0);

		int positive = insertedFrom.getAxisDirection()
			.getStep();
		float verticalAngle = positive * offset * 360;
		if (insertedFrom.getAxis() != Direction.Axis.X)
			ms.mulPose(Axis.XP.rotationDegrees(verticalAngle));
		if (insertedFrom.getAxis() != Direction.Axis.Z)
			ms.mulPose(Axis.ZP.rotationDegrees(-verticalAngle));

		if (renderUpright) {
			ms.mulPose(Axis.YP.rotation((float) (state.yRot - Math.PI / 2)));
			ms.translate(0, 0, -1 / 16f);
		}

		for (int i = 0; i <= count; i++) {
			ms.pushPose();
			if (blockItem)
				ms.translate(r.nextFloat() * .0625f * i, 0, r.nextFloat() * .0625f * i);
			ms.scale(.5f, .5f, .5f);
			if (!blockItem && !renderUpright)
				ms.mulPose(Axis.XP.rotationDegrees(90));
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

	private static void submitFluid(State state, PoseStack ms, SubmitNodeCollector collector) {
		int light = state.lightCoords;
		FluidStack fluidStack = state.fluid;
		float level = state.level;

		if (!fluidStack.isEmpty() && level != 0) {
			float yMin = 5f / 16f;
			float min = 2f / 16f;
			float max = min + (12 / 16f);
			float yOffset = (7 / 16f) * level;
			ms.pushPose();
			ms.translate(0, yOffset, 0);
			FluidRenderer.renderFluidBox(fluidStack, min, yMin - yOffset, min, max, yMin, max, ms, collector, light,
				false, false);
			ms.popPose();
		}

		FluidStack stream = state.streamFluid;
		if (stream.isEmpty())
			return;

		float processingPT = state.processingPT;
		float processingProgress = 1 - (processingPT - 5) / 10;
		processingProgress = Mth.clamp(processingProgress, 0, 1);

		if (state.processingTicks != -1) {
			float radius = (float) (Math.pow(((2 * processingProgress) - 1), 2) - 1);
			AABB bb = new AABB(0.5, 1.0, 0.5, 0.5, 0.25, 0.5).inflate(radius / 32f);
			FluidRenderer.renderFluidBox(stream, (float) bb.minX, (float) bb.minY, (float) bb.minZ, (float) bb.maxX,
				(float) bb.maxY, (float) bb.maxZ, ms, collector, light, true, false);
		}
	}

}
