package com.simibubi.create.content.kinetics.belt;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SpriteShiftEntry;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BeltRenderer (its non-Flywheel path): each segment draws its top and bottom belt partials with
 * the scrolling belt texture (plain or dyed, via {@link SuperByteBuffer#shiftUVScrolling}), and pulley segments
 * draw the rotating pulley. Same transforms and scroll maths as Create.
 * <p>
 * 26.1.2 / port changes: extract -> {@link BeltRenderState} -> submit; scroll and pulley angle use the port's
 * kinetic render time (game time) so they stay in step with the shafts. The controller also draws the items on the
 * whole belt (Create's renderItems): no item shadows and no distance culling yet; "gui3d" is
 * {@link ItemStackRenderState#usesBlockLight()} as in the depot renderer.
 */
public class BeltRenderer implements BlockEntityRenderer<BeltBlockEntity, BeltRenderer.BeltRenderState> {

	private final ItemModelResolver itemModelResolver;

	public BeltRenderer(BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	/** The controller draws every item on the belt, so its culling box covers the whole chain. */
	@Override
	public AABB getRenderBoundingBox(BeltBlockEntity be) {
		AABB box = new AABB(be.getBlockPos());
		return be.isController() ? box.inflate(be.beltLength + 1) : box;
	}

	/** One item on the belt, positioned relative to the belt start. */
	public static class ItemEntry {
		public final ItemStackRenderState item = new ItemStackRenderState();
		public float x, y, z;
		public float slopeAngle;
		public boolean onSlope;
		public boolean upright;
		public float uprightYRot;
		public int angle;
		public int count;
		public int light;
		/** World-space item position, for frustum culling. */
		public double worldX, worldY, worldZ;
	}

	public static class BeltRenderState extends BlockEntityRenderState {
		public boolean valid;
		public BlockState belt;
		public float speed;
		public float renderTime;
		public @Nullable DyeColor color;
		public boolean hasPulley;
		public Direction.Axis axis = Direction.Axis.Y;
		public float pulleyAngle;
		public boolean covered;
		public final List<ItemEntry> items = new ArrayList<>();
		public float itemStartX, itemStartY, itemStartZ;
		public boolean slopeAlongX;
	}

	@Override
	public BeltRenderState createRenderState() {
		return new BeltRenderState();
	}

	@Override
	public void extractRenderState(BeltBlockEntity be, BeltRenderState state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		BlockState blockState = be.getBlockState();
		state.valid = blockState.getBlock() instanceof BeltBlock;
		if (!state.valid)
			return;
		state.belt = blockState;
		state.speed = be.getSpeed();
		state.renderTime = KineticBlockEntityRenderer.getRenderTime(be.getLevel(), partialTicks);
		state.color = be.color.orElse(null);
		state.hasPulley = be.hasPulley();
		state.covered = blockState.getValue(BeltBlock.CASING) && be.covered;
		state.axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
		state.pulleyAngle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), state.axis, partialTicks);
		extractItems(be, state, partialTicks, cameraPosition);
	}

	/** Create's renderItems / renderItem, split: positions, light and models are worked out here. */
	private void extractItems(BeltBlockEntity be, BeltRenderState state, float partialTicks, Vec3 cameraPosition) {
		state.items.clear();
		if (!be.isController() || be.beltLength == 0)
			return;
		BeltInventory inventory = be.getInventory();
		if (inventory == null)
			return;

		Direction beltFacing = be.getBeltFacing();
		Vec3i directionVec = beltFacing.getUnitVec3i();
		Vec3 beltStartOffset = Vec3.atLowerCornerOf(directionVec)
			.scale(-.5)
			.add(.5, 15 / 16f, .5);
		state.itemStartX = (float) beltStartOffset.x;
		state.itemStartY = (float) beltStartOffset.y;
		state.itemStartZ = (float) beltStartOffset.z;
		BeltSlope slope = be.getBlockState()
			.getValue(BeltBlock.SLOPE);
		int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
		state.slopeAlongX = beltFacing.getAxis() == Direction.Axis.X;

		List<TransportedItemStack> all = new ArrayList<>(inventory.getTransportedItems());
		if (inventory.getLazyClientItem() != null)
			all.add(inventory.getLazyClientItem());

		BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
		for (TransportedItemStack transported : all) {
			if (transported.stack.isEmpty())
				continue;
			float offset = Mth.lerp(partialTicks, transported.prevBeltPosition, transported.beltPosition);
			float sideOffset = Mth.lerp(partialTicks, transported.prevSideOffset, transported.sideOffset);
			if (be.getSpeed() == 0) {
				offset = transported.beltPosition;
				sideOffset = transported.sideOffset;
			}

			float verticalMovement = offset < .5 ? 0 : verticality * (Math.min(offset, be.beltLength - .5f) - .5f);
			Vec3 offsetVec = Vec3.atLowerCornerOf(directionVec)
				.scale(offset)
				.add(0, verticalMovement, 0);

			boolean alongX = beltFacing.getClockWise()
				.getAxis() == Direction.Axis.X;
			if (!alongX)
				sideOffset *= -1;

			ItemEntry entry = new ItemEntry();
			entry.x = (float) offsetVec.x + (alongX ? sideOffset : 0);
			entry.y = (float) offsetVec.y;
			entry.z = (float) offsetVec.z + (alongX ? 0 : sideOffset);
			entry.onSlope = slope != BeltSlope.HORIZONTAL && Mth.clamp(offset, .5f, be.beltLength - .5f) == offset;
			boolean tiltForward = (slope == BeltSlope.DOWNWARD
				^ beltFacing.getAxisDirection() == AxisDirection.POSITIVE) == (beltFacing.getAxis() == Direction.Axis.Z);
			entry.slopeAngle = entry.onSlope ? tiltForward ? -45 : 45 : 0;

			// Light from the segment the item is over. Port fix: Create moves up / down a full step for every segment,
			// so an item leaving the end of a slope sampled the block below (or above) the next belt and went dark;
			// the height is clamped to the belt, as BeltHelper.getPositionForOffset does.
			int segment = (int) Math.floor(offset);
			int rise = Mth.clamp(segment, 0, be.beltLength - 1) * verticality;
			mutablePos.set(be.getBlockPos())
				.move(directionVec.getX() * segment, rise, directionVec.getZ() * segment);
			entry.light = LevelRenderer.getLightCoords(be.getLevel(), mutablePos);

			entry.upright = BeltHelper.isItemUpright(transported.stack);
			if (entry.upright) {
				Vec3 diff = BeltHelper.getVectorForOffset(be, offset)
					.subtract(cameraPosition);
				entry.uprightYRot = (float) (Mth.atan2(diff.x, diff.z) + Math.PI);
			}
			entry.angle = transported.angle;
			Vec3 itemPos = beltStartOffset.add(Vec3.atLowerCornerOf(be.getBlockPos()))
				.add(offsetVec);
			entry.worldX = itemPos.x;
			entry.worldY = itemPos.y;
			entry.worldZ = itemPos.z;
			entry.count = itemPos.distanceTo(cameraPosition) < 16
				? Mth.log2(Math.max(transported.stack.getCount(), 1)) / 2
				: 0;
			itemModelResolver.updateForTopItem(entry.item, transported.stack, ItemDisplayContext.FIXED, be.getLevel(),
				null, transported.angle);
			state.items.add(entry);
		}
	}

	private static void submitItems(BeltRenderState state, PoseStack ms, SubmitNodeCollector collector,
		Frustum frustum) {
		if (state.items.isEmpty())
			return;
		ms.pushPose();
		ms.translate(state.itemStartX, state.itemStartY, state.itemStartZ);
		for (ItemEntry entry : state.items) {
			if (shouldCullItem(entry, frustum))
				continue;
			submitItem(entry, state.slopeAlongX, ms, collector);
		}
		ms.popPose();
	}

	/**
	 * Create's SafeBlockEntityRenderer.shouldCullItem: skip items whose half-block box is outside the view frustum (the
	 * controller draws the whole belt, so its own culling box is large). 26.1.2: the frustum comes from the camera
	 * render state.
	 */
	private static boolean shouldCullItem(ItemEntry entry, Frustum frustum) {
		return !frustum.isVisible(new AABB(entry.worldX - .25, entry.worldY - .25, entry.worldZ - .25,
			entry.worldX + .25, entry.worldY + .25, entry.worldZ + .25));
	}

	/** Create's BeltRenderer.renderItem (without the shadow). */
	private static void submitItem(ItemEntry entry, boolean slopeAlongX, PoseStack ms, SubmitNodeCollector collector) {
		ms.pushPose();
		ms.translate(0, entry.angle / 512f / 64f, 0); // Flywheel nudge: keeps overlapping items from z-fighting
		ms.translate(entry.x, entry.y, entry.z);

		boolean blockItem = entry.item.usesBlockLight();
		boolean renderUpright = entry.upright;
		Random r = new Random(entry.angle);

		// Create tilts only the shadow for upright items on slopes; either way the item rises by 1/8
		if (!renderUpright)
			ms.mulPose((slopeAlongX ? Axis.ZP : Axis.XP).rotationDegrees(entry.slopeAngle));
		if (entry.onSlope)
			ms.translate(0, 1 / 8f, 0);

		if (renderUpright) {
			ms.mulPose(Axis.YP.rotation(entry.uprightYRot));
			ms.translate(0, 3 / 32d, 1 / 16f);
		}

		for (int i = 0; i <= entry.count; i++) {
			ms.pushPose();
			ms.mulPose(Axis.YP.rotationDegrees(entry.angle));
			if (!blockItem && !renderUpright) {
				ms.translate(0, -.09375, 0);
				ms.mulPose(Axis.XP.rotationDegrees(90));
			}
			if (blockItem)
				ms.translate(r.nextFloat() * .0625f * i, 0, r.nextFloat() * .0625f * i);
			ms.scale(.5f, .5f, .5f);
			entry.item.submit(ms, collector, entry.light, OverlayTexture.NO_OVERLAY, 0);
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

	@Override
	public void submit(BeltRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.valid)
			return;
		submitItems(state, ms, collector, camera.cullFrustum);

		BlockState blockState = state.belt;
		BeltSlope beltSlope = blockState.getValue(BeltBlock.SLOPE);
		BeltPart part = blockState.getValue(BeltBlock.PART);
		Direction facing = blockState.getValue(BeltBlock.HORIZONTAL_FACING);
		AxisDirection axisDirection = facing.getAxisDirection();
		int light = state.lightCoords;

		boolean downward = beltSlope == BeltSlope.DOWNWARD;
		boolean upward = beltSlope == BeltSlope.UPWARD;
		boolean diagonal = downward || upward;
		boolean start = part == BeltPart.START;
		boolean end = part == BeltPart.END;
		boolean sideways = beltSlope == BeltSlope.SIDEWAYS;
		boolean alongX = facing.getAxis() == Direction.Axis.X;

		PoseStack localTransforms = new PoseStack();
		localTransforms.translate(.5f, .5f, .5f);
		localTransforms.mulPose(Axis.YP.rotationDegrees(
			AngleHelper.horizontalAngle(facing) + (upward ? 180 : 0) + (sideways ? 270 : 0)));
		localTransforms.mulPose(Axis.ZP.rotationDegrees(sideways ? 90 : 0));
		localTransforms.mulPose(Axis.XP.rotationDegrees(
			!diagonal && beltSlope != BeltSlope.HORIZONTAL ? 90 : 0));
		localTransforms.translate(-.5f, -.5f, -.5f);

		if (downward || beltSlope == BeltSlope.VERTICAL && axisDirection == AxisDirection.POSITIVE) {
			boolean b = start;
			start = end;
			end = b;
		}

		for (boolean bottom : Iterate.trueAndFalse) {
			Partial beltPartial = getBeltPartial(diagonal, start, end, bottom);
			SuperByteBuffer beltBuffer = CachedBuffers.partial(beltPartial, blockState)
				.light(light);

			SpriteShiftEntry spriteShift = getSpriteShiftEntry(state.color, diagonal, bottom);

			// UV shift
			float speed = state.speed;
			if (speed != 0 || state.color != null) {
				float time = state.renderTime * axisDirection.getStep();
				if (diagonal && (downward ^ alongX) || !sideways && !diagonal && alongX
					|| sideways && axisDirection == AxisDirection.NEGATIVE)
					speed = -speed;

				float scrollMult = diagonal ? 3f / 8f : 0.5f;
				float spriteSize = spriteShift.getTarget()
					.getV1()
					- spriteShift.getTarget()
						.getV0();

				double scroll = speed * time / (31.5 * 16) + (bottom ? 0.5 : 0.0);
				scroll = scroll - Math.floor(scroll);
				scroll = scroll * spriteSize * scrollMult;

				beltBuffer.shiftUVScrolling(spriteShift, (float) scroll);
			}

			beltBuffer.transform(localTransforms)
				.submit(ms, collector);

			// Diagonal belts do not have a separate bottom model
			if (diagonal)
				break;
		}

		// Create draws the cover in BeltModel; here the casing is a block-state model and the cover is drawn here
		if (state.covered) {
			boolean coverAlongX = facing.getAxis() == Direction.Axis.X;
			CachedBuffers.partial(coverAlongX ? AllPartialModels.ANDESITE_BELT_COVER_X
				: AllPartialModels.ANDESITE_BELT_COVER_Z, blockState)
				.light(light)
				.submit(ms, collector);
		}

		if (state.hasPulley) {
			Direction dir = sideways ? Direction.UP : facing.getClockWise();
			SuperByteBuffer pulley = CachedBuffers.partial(AllPartialModels.BELT_PULLEY, blockState)
				.rotateCentered(state.pulleyAngle, state.axis)
				.center();
			if (dir.getAxis() == Direction.Axis.X)
				pulley.rotateYDegrees(90);
			if (dir.getAxis() == Direction.Axis.Y)
				pulley.rotateXDegrees(90);
			pulley.rotateXDegrees(90)
				.uncenter()
				.light(light)
				.submit(ms, collector);
		}
	}

	public static SpriteShiftEntry getSpriteShiftEntry(@Nullable DyeColor color, boolean diagonal, boolean bottom) {
		if (color != null) {
			return (diagonal ? AllSpriteShifts.DYED_DIAGONAL_BELTS
				: bottom ? AllSpriteShifts.DYED_OFFSET_BELTS : AllSpriteShifts.DYED_BELTS).get(color);
		} else
			return diagonal ? AllSpriteShifts.BELT_DIAGONAL
				: bottom ? AllSpriteShifts.BELT_OFFSET : AllSpriteShifts.BELT;
	}

	public static Partial getBeltPartial(boolean diagonal, boolean start, boolean end, boolean bottom) {
		if (diagonal) {
			if (start)
				return AllPartialModels.BELT_DIAGONAL_START;
			if (end)
				return AllPartialModels.BELT_DIAGONAL_END;
			return AllPartialModels.BELT_DIAGONAL_MIDDLE;
		} else if (bottom) {
			if (start)
				return AllPartialModels.BELT_START_BOTTOM;
			if (end)
				return AllPartialModels.BELT_END_BOTTOM;
			return AllPartialModels.BELT_MIDDLE_BOTTOM;
		} else {
			if (start)
				return AllPartialModels.BELT_START;
			if (end)
				return AllPartialModels.BELT_END;
			return AllPartialModels.BELT_MIDDLE;
		}
	}

}
