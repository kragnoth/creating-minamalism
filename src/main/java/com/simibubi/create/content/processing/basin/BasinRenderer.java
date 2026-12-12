package com.simibubi.create.content.processing.basin;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.lib.data.IntAttached;
import com.simibubi.create.foundation.lib.math.AngleHelper;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Port of Create's BasinRenderer: the fluids as side-by-side boxes filling the basin (height eased by the total
 * amount), the item stacks floating in a ring that spins while the mixer stirs and bobs when there is fluid, and
 * items spouted to the side tumbling out (or into a basin next to it).
 * <p>
 * The recipe filter's item is drawn on every horizontal side by {@link FilteringRenderer.Slots} (Create:
 * {@code FilteringRenderer.renderOnBlockEntity}).
 * <p>
 * 26.1.2 / port changes: extract -> {@link BasinRenderState} -> submit; fluids through the port's
 * {@link FluidRenderer}; items via {@link ItemModelResolver} in the GROUND context, as Create; the bob uses the
 * kinetic render time (game time). Visualized output fluids only feed particles in Create, not ported yet.
 */
public class BasinRenderer implements BlockEntityRenderer<BasinBlockEntity, BasinRenderer.BasinRenderState> {

	private final ItemModelResolver itemModelResolver;

	public BasinRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class FluidBox {
		public FluidStack fluid = FluidStack.EMPTY;
		public float xMin, xMax;
	}

	public static class OutputItem {
		public final ItemStackRenderState item = new ItemStackRenderState();
		public float progress;
	}

	public static class BasinRenderState extends BlockEntityRenderState {
		public boolean valid;
		public final List<FluidBox> fluids = new ArrayList<>();
		public float fluidTop;
		public float ingredientRotation;
		public float renderTime;
		public long seed;
		public final List<ItemStackRenderState> items = new ArrayList<>();
		public final List<Integer> itemCounts = new ArrayList<>();
		public final List<OutputItem> outputs = new ArrayList<>();
		public @Nullable Direction facing;
		public final FilteringRenderer.Slots filter = new FilteringRenderer.Slots();
	}

	@Override
	public BasinRenderState createRenderState() {
		return new BasinRenderState();
	}

	@Override
	public void extractRenderState(BasinBlockEntity basin, BasinRenderState state, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(basin, state, partialTicks, cameraPosition, breakProgress);
		BlockState blockState = basin.getBlockState();
		state.valid = blockState.getBlock() instanceof BasinBlock;
		state.fluids.clear();
		state.items.clear();
		state.itemCounts.clear();
		state.outputs.clear();
		state.filter.clear();
		if (!state.valid)
			return;

		state.filter.extract(basin, itemModelResolver, cameraPosition);

		extractFluids(basin, state, partialTicks);
		state.ingredientRotation = basin.ingredientRotation.getValue(partialTicks);
		state.renderTime = KineticBlockEntityRenderer.getRenderTime(basin.getLevel(), partialTicks);
		state.seed = basin.getBlockPos()
			.hashCode();

		ResourceHandler<ItemResource> inv = basin.itemCapability;
		if (inv != null) {
			for (int slot = 0; slot < inv.size(); slot++) {
				ItemResource resource = inv.getResource(slot);
				int amount = inv.getAmountAsInt(slot);
				if (resource.isEmpty() || amount <= 0)
					continue;
				ItemStackRenderState item = new ItemStackRenderState();
				itemModelResolver.updateForTopItem(item, resource.toStack(amount), ItemDisplayContext.GROUND,
					basin.getLevel(), null, slot);
				state.items.add(item);
				state.itemCounts.add(amount);
			}
		}

		Direction direction = blockState.getValue(BasinBlock.FACING);
		state.facing = direction == Direction.DOWN ? null : direction;
		if (state.facing == null)
			return;
		boolean outToBasin = basin.getLevel()
			.getBlockState(basin.getBlockPos()
				.relative(direction))
			.getBlock() instanceof BasinBlock;

		synchronized (basin.visualizedOutputItems) {
			for (IntAttached<ItemStack> intAttached : basin.visualizedOutputItems) {
				float progress = 1 - (intAttached.getFirst() - partialTicks) / BasinBlockEntity.OUTPUT_ANIMATION_TIME;
				if (!outToBasin && progress > .35f)
					continue;
				OutputItem output = new OutputItem();
				output.progress = progress;
				itemModelResolver.updateForTopItem(output.item, intAttached.getValue(), ItemDisplayContext.GROUND,
					basin.getLevel(), null, 0);
				state.outputs.add(output);
			}
		}
	}

	/** Create's renderFluids: one box per tank segment, widths by share of the total, height eased. */
	private static void extractFluids(BasinBlockEntity basin, BasinRenderState state, float partialTicks) {
		state.fluidTop = 0;
		float totalUnits = basin.getTotalFluidUnits(partialTicks);
		if (totalUnits < 1)
			return;

		float fluidLevel = Mth.clamp(totalUnits / 2000, 0, 1);
		fluidLevel = 1 - ((1 - fluidLevel) * (1 - fluidLevel));
		state.fluidTop = 2 / 16f + 12 / 16f * fluidLevel;

		float xMin = 2 / 16f;
		float xMax = 2 / 16f;
		for (SmartFluidTankBehaviour behaviour : new SmartFluidTankBehaviour[] {
			basin.getBehaviour(SmartFluidTankBehaviour.INPUT), basin.getBehaviour(SmartFluidTankBehaviour.OUTPUT) }) {
			if (behaviour == null)
				continue;
			for (TankSegment tankSegment : behaviour.getTanks()) {
				FluidStack renderedFluid = tankSegment.getRenderedFluid();
				if (renderedFluid.isEmpty())
					continue;
				float units = tankSegment.getTotalUnits(partialTicks);
				if (units < 1)
					continue;
				float partial = Mth.clamp(units / totalUnits, 0, 1);
				xMax += partial * 12 / 16f;
				FluidBox box = new FluidBox();
				box.fluid = renderedFluid;
				box.xMin = xMin;
				box.xMax = xMax;
				state.fluids.add(box);
				xMin = xMax;
			}
		}
	}

	@Override
	public void submit(BasinRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.valid)
			return;
		int light = state.lightCoords;

		state.filter.submit(ms, collector, light);

		for (FluidBox box : state.fluids)
			FluidRenderer.renderFluidBox(box.fluid, box.xMin, 2 / 16f, 2 / 16f, box.xMax, state.fluidTop, 14 / 16f, ms,
				collector, light, false, false);

		float fluidLevel = state.fluidTop;
		float level = Mth.clamp(fluidLevel - .3f, .125f, .6f);

		ms.pushPose();
		ms.translate(.5, .2f, .5);
		ms.mulPose(Axis.YP.rotationDegrees(state.ingredientRotation));

		RandomSource r = RandomSource.create(state.seed);
		Vec3 baseVector = new Vec3(.125, level, 0);
		int itemCount = state.items.size();
		if (itemCount == 1)
			baseVector = new Vec3(0, level, 0);

		float anglePartition = 360f / Math.max(itemCount, 1);
		for (int index = 0; index < state.items.size(); index++) {
			ItemStackRenderState item = state.items.get(index);
			int count = state.itemCounts.get(index);
			ms.pushPose();

			if (fluidLevel > 0)
				ms.translate(0, (Mth.sin(state.renderTime / 12f + anglePartition * itemCount) + 1.5f) * 1 / 32f, 0);

			Vec3 itemPosition = VecHelper.rotate(baseVector, anglePartition * itemCount, Direction.Axis.Y);
			ms.translate(itemPosition.x, itemPosition.y, itemPosition.z);
			ms.mulPose(Axis.YP.rotationDegrees(anglePartition * itemCount + 35));
			ms.mulPose(Axis.XP.rotationDegrees(65));

			for (int i = 0; i <= count / 8; i++) {
				ms.pushPose();
				Vec3 vec = VecHelper.offsetRandomly(Vec3.ZERO, r, 1 / 16f);
				ms.translate(vec.x, vec.y, vec.z);
				item.submit(ms, collector, light, OverlayTexture.NO_OVERLAY, 0);
				ms.popPose();
			}
			ms.popPose();

			itemCount--;
		}
		ms.popPose();

		Direction direction = state.facing;
		if (direction == null)
			return;
		Vec3 directionVec = Vec3.atLowerCornerOf(direction.getUnitVec3i());
		Vec3 outVec = VecHelper.getCenterOf(BlockPos.ZERO)
			.add(directionVec.scale(.55)
				.subtract(0, 1 / 2f, 0));

		for (OutputItem output : state.outputs) {
			float progress = output.progress;
			ms.pushPose();
			ms.translate(outVec.x, outVec.y, outVec.z);
			ms.translate(0, Math.max(-.55f, -(progress * progress * 2)), 0);
			Vec3 push = directionVec.scale(progress * .5f);
			ms.translate(push.x, push.y, push.z);
			ms.mulPose(Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(direction)));
			ms.mulPose(Axis.XP.rotationDegrees(progress * 180));
			output.item.submit(ms, collector, light, OverlayTexture.NO_OVERLAY, 0);
			ms.popPose();
		}
	}

	@Override
	public int getViewDistance() {
		return 16;
	}

}
