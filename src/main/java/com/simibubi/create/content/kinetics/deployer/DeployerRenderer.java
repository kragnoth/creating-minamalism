package com.simibubi.create.content.kinetics.deployer;

import static com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE;
import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity.Mode;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.lib.math.AngleHelper;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's DeployerRenderer: the rotating shaft, the pole and hand (pointing / punching / holding) moved
 * along the facing by {@link DeployerBlockEntity#getHandOffset}, and the held item. Filter slots are drawn by the
 * port's global {@code FilteringRenderer}.
 * <p>
 * 26.1.2 / port changes: extract -> render state -> submit; no Flywheel ({@code DeployerVisual}) and no
 * {@code SafeBlockEntityRenderer}; Catnip's {@code SuperByteBuffer} transforms are the same {@code PoseStack}
 * rotations (pole / hand partials as {@code BlockStateModelPart}s); the item is resolved with
 * {@link ItemModelResolver} and "is a 3D block model" (Create: {@code BakedModel.isGui3d}) is
 * {@code ItemStackRenderState.usesBlockLight}; the display-mode spin uses
 * {@link KineticBlockEntityRenderer#getRenderTime}. Contraption rendering is not ported.
 */
public class DeployerRenderer extends KineticBlockEntityRenderer<DeployerBlockEntity> {

	private final ItemModelResolver itemModelResolver;

	public DeployerRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
		this.itemModelResolver = context.itemModelResolver();
	}

	public static class DeployerRenderState extends KineticRenderState {
		public Direction facing = Direction.UP;
		public boolean axisAlongFirst;
		public Vec3 handOffset = Vec3.ZERO;
		public @Nullable BlockStateModelPart pole;
		public @Nullable BlockStateModelPart hand;

		public final ItemStackRenderState item = new ItemStackRenderState();
		public boolean hasItem;
		public boolean punching;
		public boolean displayMode;
		public boolean isBlockItem;
		public float spin;
	}

	@Override
	public KineticRenderState createRenderState() {
		return new DeployerRenderState();
	}

	@Override
	public AABB getRenderBoundingBox(DeployerBlockEntity be) {
		// Create: createRenderBoundingBox().inflate(3)
		return new AABB(be.getBlockPos()).inflate(3);
	}

	@Override
	protected BlockState getRenderedBlockState(DeployerBlockEntity be) {
		return AllBlocks.SHAFT.get()
			.defaultBlockState()
			.setValue(ShaftBlock.AXIS, getRotationAxisOf(be));
	}

	@Override
	protected void extractModel(DeployerBlockEntity be, KineticRenderState kineticState) {
		super.extractModel(be, kineticState);
		DeployerRenderState state = (DeployerRenderState) kineticState;
		BlockState blockState = be.getBlockState();

		state.facing = blockState.getValue(FACING);
		state.axisAlongFirst = blockState.getValue(AXIS_ALONG_FIRST_COORDINATE);
		state.handOffset = Vec3.atLowerCornerOf(state.facing.getUnitVec3i())
			.scale(be.getHandOffset(state.partialTicks));
		state.pole = AllPartialModels.DEPLOYER_POLE.get();
		state.hand = be.getHandPose()
			.get();

		state.hasItem = !be.heldItem.isEmpty();
		if (!state.hasItem) {
			state.item.clear();
			return;
		}
		state.punching = be.mode == Mode.PUNCH;
		state.displayMode = state.facing == Direction.UP && be.getSpeed() == 0 && !state.punching;
		ItemDisplayContext transform = state.displayMode ? ItemDisplayContext.GROUND
			: state.punching ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND : ItemDisplayContext.FIXED;
		itemModelResolver.updateForTopItem(state.item, be.heldItem, transform, be.getLevel(), null, 0);
		state.isBlockItem = be.heldItem.getItem() instanceof BlockItem && state.item.usesBlockLight();
		state.spin = getRenderTime(be.getLevel(), state.partialTicks);
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack ms, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, ms, collector, camera);
		DeployerRenderState state = (DeployerRenderState) kineticState;
		submitItem(state, ms, collector);
		submitComponents(state, ms, collector);
	}

	/** Create's renderItem. */
	private static void submitItem(DeployerRenderState state, PoseStack ms, SubmitNodeCollector collector) {
		if (!state.hasItem)
			return;

		Vec3 offset = state.handOffset.add(.5, .5, .5);
		ms.pushPose();
		ms.translate(offset.x, offset.y, offset.z);

		Direction facing = state.facing;
		float yRot = AngleHelper.horizontalAngle(facing) + 180;
		float xRot = facing == Direction.UP ? 90 : facing == Direction.DOWN ? 270 : 0;

		ms.mulPose(Axis.YP.rotationDegrees(yRot));
		if (!state.displayMode) {
			ms.mulPose(Axis.XP.rotationDegrees(xRot));
			ms.translate(0, 0, -11 / 16f);
		}

		if (state.punching)
			ms.translate(0, 1 / 8f, -1 / 16f);

		if (state.displayMode) {
			float scale = state.isBlockItem ? 1.25f : 1;
			ms.translate(0, state.isBlockItem ? 9 / 16f : 11 / 16f, 0);
			ms.scale(scale, scale, scale);
			ms.mulPose(Axis.YP.rotationDegrees(state.spin));
		} else {
			float scale = state.punching ? .75f : state.isBlockItem ? .75f - 1 / 64f : .5f;
			ms.scale(scale, scale, scale);
		}

		state.item.submit(ms, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		ms.popPose();
	}

	/** Create's renderComponents (pole and hand; the shaft is the kinetic block model). */
	private static void submitComponents(DeployerRenderState state, PoseStack ms, SubmitNodeCollector collector) {
		if (state.pole != null) {
			ms.pushPose();
			transform(ms, state, true);
			submitPart(ms, collector, state.pole, state.lightCoords);
			ms.popPose();
		}
		if (state.hand != null) {
			ms.pushPose();
			transform(ms, state, false);
			submitPart(ms, collector, state.hand, state.lightCoords);
			ms.popPose();
		}
	}

	/** Create's transform(SuperByteBuffer, ..): translate by the hand offset, then the centred Y / X / Z turns. */
	private static void transform(PoseStack ms, DeployerRenderState state, boolean axisDirectionMatters) {
		Direction facing = state.facing;
		float yRot = AngleHelper.horizontalAngle(facing);
		float xRot = facing == Direction.UP ? 270 : facing == Direction.DOWN ? 90 : 0;
		float zRot = axisDirectionMatters && (state.axisAlongFirst ^ facing.getAxis() == Direction.Axis.Z) ? 90 : 0;

		ms.translate(state.handOffset.x, state.handOffset.y, state.handOffset.z);
		ms.translate(.5f, .5f, .5f);
		ms.mulPose(Axis.YP.rotationDegrees(yRot));
		ms.mulPose(Axis.XP.rotationDegrees(xRot));
		ms.mulPose(Axis.ZP.rotationDegrees(zRot));
		ms.translate(-.5f, -.5f, -.5f);
	}

}
