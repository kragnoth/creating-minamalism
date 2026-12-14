package com.simibubi.create.content.kinetics.base;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's KineticBlockEntityRenderer onto the 26.1.2 render-state pipeline.
 * <p>
 * Create renders rotating parts through Flywheel instances (with this class as the
 * fallback, using Catnip's SuperByteBuffer cache). Neither exists here, so this renderer
 * is the only path: {@link #extractRenderState} resolves the block model and angle on the
 * main thread, {@link #submit} applies the rotation and submits the model parts.
 */
public class KineticBlockEntityRenderer<T extends KineticBlockEntity> implements BlockEntityRenderer<T, KineticRenderState> {

	public static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();

	protected final BlockModelResolver blockModelResolver;

	public KineticBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		this.blockModelResolver = context.blockModelResolver();
	}

	/** Large cogs and gearbox shafts reach past the block, so cull with a box one block bigger. */
	@Override
	public AABB getRenderBoundingBox(T blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(1);
	}

	@Override
	public KineticRenderState createRenderState() {
		return new KineticRenderState();
	}

	@Override
	public void extractRenderState(T be, KineticRenderState state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.partialTicks = partialTicks;
		state.axis = getRotationAxisOf(be);
		state.angle = getAngleForBe(be, be.getBlockPos(), state.axis, partialTicks);
		extractModel(be, state);
	}

	/** Fills the model to rotate. Default: the block's own block state model. */
	protected void extractModel(T be, KineticRenderState state) {
		state.partial = null;
		state.orientedPart = null;
		state.secondaryPart = null;
		state.staticPart = null;
		state.renderBlockModel = true;
		blockModelResolver.update(state.model, getRenderedBlockState(be), DISPLAY_CONTEXT);
	}

	protected BlockState getRenderedBlockState(T be) {
		return be.getBlockState();
	}

	@Override
	public void submit(KineticRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		poseStack.pushPose();
		rotateCentered(poseStack, state.axis, state.angle);
		if (state.renderBlockModel)
			state.model.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		if (state.partial != null)
			submitPartial(poseStack, collector, state.partial, state.partialFacing, state.lightCoords);
		if (state.orientedPart != null)
			submitPart(poseStack, collector, state.orientedPart, state.lightCoords);
		poseStack.popPose();

		if (state.secondaryPart != null) {
			poseStack.pushPose();
			rotateCentered(poseStack, state.axis, state.secondaryAngle);
			submitPart(poseStack, collector, state.secondaryPart, state.lightCoords);
			poseStack.popPose();
		}

		if (state.staticPart != null) {
			poseStack.pushPose();
			poseStack.translate(0, -state.staticPartDrop, 0);
			submitPart(poseStack, collector, state.staticPart, state.lightCoords);
			poseStack.popPose();
		}
	}

	// Helpers

	/** Rotates the pose by {@code angle} radians around the block-centred positive {@code axis}. */
	public static void rotateCentered(PoseStack poseStack, Direction.Axis axis, float angle) {
		poseStack.translate(.5f, .5f, .5f);
		poseStack.mulPose(switch (axis) {
			case X -> Axis.XP.rotation(angle);
			case Y -> Axis.YP.rotation(angle);
			case Z -> Axis.ZP.rotation(angle);
		});
		poseStack.translate(-.5f, -.5f, -.5f);
	}

	/** Submits an already-oriented model part as-is. */
	public static void submitPart(PoseStack poseStack, SubmitNodeCollector collector, BlockStateModelPart part,
		int light) {
		collector.submitBlockModel(poseStack, Sheets.cutoutBlockSheet(), List.of(part), BlockModelRenderState.EMPTY_TINTS,
			light, OverlayTexture.NO_OVERLAY, 0);
	}

	/**
	 * Submits a partial model that is authored pointing SOUTH (like Create's shaft_half),
	 * turned to point towards {@code facing}. Equivalent of Catnip's
	 * {@code CachedBuffers.partialFacing}.
	 */
	public static void submitPartial(PoseStack poseStack, SubmitNodeCollector collector, BlockStateModelPart part,
		Direction facing, int light) {
		poseStack.pushPose();
		poseStack.translate(.5f, .5f, .5f);
		switch (facing) {
			case SOUTH -> {}
			case NORTH -> poseStack.mulPose(Axis.YP.rotationDegrees(180));
			case EAST -> poseStack.mulPose(Axis.YP.rotationDegrees(90));
			case WEST -> poseStack.mulPose(Axis.YP.rotationDegrees(-90));
			case UP -> poseStack.mulPose(Axis.XP.rotationDegrees(-90));
			case DOWN -> poseStack.mulPose(Axis.XP.rotationDegrees(90));
		}
		poseStack.translate(-.5f, -.5f, -.5f);
		submitPart(poseStack, collector, part, light);
		poseStack.popPose();
	}

	public static float getRenderTime(Level level, float partialTicks) {
		// Create uses AnimationTickHolder (a client tick counter). Wrapping at 24000 keeps
		// float precision; 24000 ticks * 0.3 deg/tick per RPM is a whole number of turns
		// for whole (and half) RPM values, so the wrap is seamless.
		return (level.getGameTime() % 24000L) + partialTicks;
	}

	/** Returns the rotation angle in radians. Same formula as Create. */
	public static float getAngleForBe(KineticBlockEntity be, final BlockPos pos, Direction.Axis axis,
		float partialTicks) {
		float time = getRenderTime(be.getLevel(), partialTicks);
		float offset = getRotationOffsetForPosition(be, pos, axis);
		return ((time * be.getSpeed() * 3f / 10 + offset) % 360) / 180 * (float) Math.PI;
	}

	public static float getRotationOffsetForPosition(KineticBlockEntity be, final BlockPos pos,
		final Direction.Axis axis) {
		return rotationOffset(be.getBlockState(), axis, pos) + be.getRotationAngleOffset(axis);
	}

	/** From Create's KineticBlockEntityVisual: offsets alternate blocks so cog teeth mesh. */
	public static float rotationOffset(BlockState state, Direction.Axis axis, Vec3i pos) {
		if (shouldOffset(axis, pos)) {
			return 22.5f;
		} else {
			return ICogWheel.isLargeCog(state) ? 11.25f : 0;
		}
	}

	public static boolean shouldOffset(Direction.Axis axis, Vec3i pos) {
		// Sum the components of the other 2 axes.
		int x = (axis == Direction.Axis.X) ? 0 : pos.getX();
		int y = (axis == Direction.Axis.Y) ? 0 : pos.getY();
		int z = (axis == Direction.Axis.Z) ? 0 : pos.getZ();
		return ((x + y + z) % 2) == 0;
	}

	public static Direction.Axis getRotationAxisOf(KineticBlockEntity be) {
		BlockState state = be.getBlockState();
		return state.getBlock() instanceof IRotate rotate ? rotate.getRotationAxis(state) : Direction.Axis.Y;
	}


	// Create's static helpers, kept for renderers converted by `modkit port` (26.1.2 shapes: they submit instead of
	// writing to a VertexConsumer, and the angle needs the frame's partial tick). No kinetic-debugger / overstress
	// colouring (not ported).

	public static BlockState shaft(Direction.Axis axis) {
		return AllBlocks.SHAFT.get()
			.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, axis);
	}

	public static SuperByteBuffer kineticRotationTransform(SuperByteBuffer buffer, KineticBlockEntity be,
		Direction.Axis axis, float angle, int light) {
		return buffer.light(light)
			.rotateCentered(angle, Direction.get(Direction.AxisDirection.POSITIVE, axis));
	}

	public static SuperByteBuffer standardKineticRotationTransform(SuperByteBuffer buffer, KineticBlockEntity be,
		int light, float partialTicks) {
		Direction.Axis axis = getRotationAxisOf(be);
		return kineticRotationTransform(buffer, be, axis, getAngleForBe(be, be.getBlockPos(), axis, partialTicks),
			light);
	}

	public static void renderRotatingBuffer(KineticBlockEntity be, SuperByteBuffer buffer, PoseStack poseStack,
		SubmitNodeCollector collector, int light, float partialTicks) {
		standardKineticRotationTransform(buffer, be, light, partialTicks).submit(poseStack, collector);
	}

}
