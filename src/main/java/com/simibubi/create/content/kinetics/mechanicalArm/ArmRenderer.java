package com.simibubi.create.content.kinetics.mechanicalArm;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;

/**
 * Port of Create's ArmRenderer: the rotating cog plus base, lower and upper body, claw (with or without goggles), the
 * two claw grips and the held item, each moved by the arm's animated angles (or the dancing animation).
 * <p>
 * 26.1.2 / port changes: extract -> render state -> submit; no Flywheel ({@code ArmVisual}), so there is a single
 * path (Create's non-Flywheel one); Catnip's {@code TransformStack} calls are the same {@code PoseStack} rotations and
 * translations in the same order (the arm partials are modelled around the origin, hence the centring); the item is
 * resolved with {@link ItemModelResolver}, "is a 3D block model" (Create: {@code BakedModel.isGui3d}) is
 * {@code ItemStackRenderState.usesBlockLight}. Not ported: the rainbow tint of the dancing arm (the port has no
 * per-part colour; the dance movement itself is kept).
 */
public class ArmRenderer extends KineticBlockEntityRenderer<ArmBlockEntity> {

	private final ItemModelResolver itemModelResolver;

	public ArmRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class ArmRenderState extends KineticRenderState {
		public float baseAngle, lowerArmAngle, upperArmAngle, headAngle;
		public boolean inverted;
		public boolean goggles;

		public @Nullable BlockStateModelPart base, lowerBody, upperBody, claw, upperClawGrip, lowerClawGrip;

		public final ItemStackRenderState item = new ItemStackRenderState();
		public boolean hasItem;
		public boolean isBlockItem;
	}

	@Override
	public KineticRenderState createRenderState() {
		return new ArmRenderState();
	}

	@Override
	public AABB getRenderBoundingBox(ArmBlockEntity be) {
		// Create: createRenderBoundingBox().inflate(3), and shouldRenderOffScreen
		return new AABB(be.getBlockPos()).inflate(3);
	}

	@Override
	protected void extractModel(ArmBlockEntity be, KineticRenderState kineticState) {
		// Create: getRotatedModel = ARM_COG, turning with the arm's kinetic rotation
		super.extractModel(be, kineticState);
		ArmRenderState state = (ArmRenderState) kineticState;
		state.renderBlockModel = false;
		state.orientedPart = AllPartialModels.ARM_COG.get();

		float pt = state.partialTicks;
		state.inverted = be.getBlockState()
			.getValue(ArmBlock.CEILING);
		state.goggles = be.goggles;

		boolean rave = be.phase == Phase.DANCING && be.getSpeed() != 0;
		if (rave) {
			float renderTick = getRenderTime(be.getLevel(), pt) + (be.hashCode() % 64);
			state.baseAngle = (renderTick * 10) % 360;
			state.lowerArmAngle = Mth.lerp((Mth.sin(renderTick / 4) + 1) / 2, -45, 15);
			state.upperArmAngle = Mth.lerp((Mth.sin(renderTick / 8) + 1) / 4, -45, 95);
			state.headAngle = -state.lowerArmAngle;
		} else {
			state.baseAngle = be.baseAngle.getValue(pt);
			state.lowerArmAngle = be.lowerArmAngle.getValue(pt) - 135;
			state.upperArmAngle = be.upperArmAngle.getValue(pt) - 90;
			state.headAngle = be.headAngle.getValue(pt);
		}

		state.base = AllPartialModels.ARM_BASE.get();
		state.lowerBody = AllPartialModels.ARM_LOWER_BODY.get();
		state.upperBody = AllPartialModels.ARM_UPPER_BODY.get();
		state.claw = (state.goggles ? AllPartialModels.ARM_CLAW_BASE_GOGGLES : AllPartialModels.ARM_CLAW_BASE).get();
		state.upperClawGrip = AllPartialModels.ARM_CLAW_GRIP_UPPER.get();
		state.lowerClawGrip = AllPartialModels.ARM_CLAW_GRIP_LOWER.get();

		state.hasItem = !be.heldItem.isEmpty();
		if (state.hasItem) {
			itemModelResolver.updateForTopItem(state.item, be.heldItem, ItemDisplayContext.FIXED, be.getLevel(), null,
				0);
			state.isBlockItem = be.heldItem.getItem() instanceof BlockItem && state.item.usesBlockLight();
		} else {
			state.item.clear();
			state.isBlockItem = false;
		}
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack ms, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, ms, collector, camera);
		ArmRenderState state = (ArmRenderState) kineticState;
		int light = state.lightCoords;
		boolean invertedClaw = state.inverted && state.goggles;

		ms.pushPose();
		ms.translate(.5f, .5f, .5f);
		if (state.inverted)
			ms.mulPose(Axis.XP.rotationDegrees(180));

		transformBase(ms, state.baseAngle);
		submitIfPresent(ms, collector, state.base, light);

		transformLowerArm(ms, state.lowerArmAngle);
		submitIfPresent(ms, collector, state.lowerBody, light);

		transformUpperArm(ms, state.upperArmAngle);
		submitIfPresent(ms, collector, state.upperBody, light);

		transformHead(ms, state.headAngle);

		if (invertedClaw)
			ms.mulPose(Axis.ZP.rotationDegrees(180));
		submitIfPresent(ms, collector, state.claw, light);
		if (invertedClaw)
			ms.mulPose(Axis.ZP.rotationDegrees(180));

		for (int flip : Iterate.positiveAndNegative) {
			ms.pushPose();
			transformClawHalf(ms, state.hasItem, state.isBlockItem, flip);
			submitIfPresent(ms, collector, flip > 0 ? state.lowerClawGrip : state.upperClawGrip, light);
			ms.popPose();
		}

		if (state.hasItem) {
			ms.pushPose();
			float itemScale = state.isBlockItem ? .5f : .625f;
			ms.mulPose(Axis.XP.rotationDegrees(90));
			ms.translate(0, state.isBlockItem ? -9 / 16f : -10 / 16f, 0);
			ms.scale(itemScale, itemScale, itemScale);
			state.item.submit(ms, collector, light, OverlayTexture.NO_OVERLAY, 0);
			ms.popPose();
		}

		ms.popPose();
	}

	private static void submitIfPresent(PoseStack ms, SubmitNodeCollector collector, @Nullable BlockStateModelPart part,
		int light) {
		if (part != null)
			submitPart(ms, collector, part, light);
	}

	public static void transformClawHalf(PoseStack ms, boolean hasItem, boolean isBlockItem, int flip) {
		ms.translate(0, -flip * (hasItem ? isBlockItem ? 3 / 16f : 5 / 64f : 1 / 16f), -6 / 16d);
	}

	public static void transformHead(PoseStack ms, float headAngle) {
		ms.translate(0, 0, -15 / 16d);
		ms.mulPose(Axis.XP.rotationDegrees(headAngle - 45f));
	}

	public static void transformUpperArm(PoseStack ms, float upperArmAngle) {
		ms.translate(0, 0, -14 / 16d);
		ms.mulPose(Axis.XP.rotationDegrees(upperArmAngle - 90));
	}

	public static void transformLowerArm(PoseStack ms, float lowerArmAngle) {
		ms.translate(0, 2 / 16d, 0);
		ms.mulPose(Axis.XP.rotationDegrees(lowerArmAngle + 135));
	}

	public static void transformBase(PoseStack ms, float baseAngle) {
		ms.translate(0, 4 / 16d, 0);
		ms.mulPose(Axis.YP.rotationDegrees(baseAngle));
	}

}
