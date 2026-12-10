package com.simibubi.create.foundation.placement;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix3x2fStack;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.simibubi.create.infrastructure.config.CClient;
import com.simibubi.create.infrastructure.config.CClient.PlacementIndicatorSetting;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Client half of the placement helpers (stand-in for Catnip's PlacementHelpers client tick, ghost block outliner
 * and PlacementClient crosshair indicator, none of which exist for 26.1.2).
 * <p>
 * Every client tick, if the player (not sneaking) holds a block item a registered {@link IPlacementHelper} accepts
 * and looks at a block it accepts, the helper's offset becomes the target: its block state is drawn as a
 * translucent ghost ({@link SubmitCustomGeometryEvent}) and a small arrow by the crosshair points towards it (GUI
 * layer). Client config: {@code ghostPreviews}, {@code placementIndicator}.
 */
public class PlacementClient {

	private static final int FADE_TICKS = 5;

	private static @Nullable BlockPos target;
	private static @Nullable BlockState ghostState;
	private static List<BlockStateModelPart> ghostParts = List.of();
	private static int animationTicks;

	public static void tick() {
		BlockPos previous = target;
		BlockState previousState = ghostState;
		target = null;
		ghostState = null;

		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		Level level = mc.level;
		if (player == null || level == null || player.isShiftKeyDown() || !player.mayBuild()) {
			clear();
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult ray) || ray.getType() == HitResult.Type.MISS) {
			clear();
			return;
		}

		BlockPos pos = ray.getBlockPos();
		BlockState state = level.getBlockState(pos);

		hands:
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack heldItem = player.getItemInHand(hand);
			if (!(heldItem.getItem() instanceof BlockItem blockItem))
				continue;
			for (IPlacementHelper helper : PlacementHelpers.getAll()) {
				if (!helper.matchesItem(heldItem) || !helper.matchesState(state))
					continue;
				PlacementOffset offset = helper.getOffset(player, level, state, pos, ray);
				if (!offset.isSuccessful())
					continue;
				BlockPos offsetPos = offset.getBlockPos();
				BlockState placed = offset.getTransform()
					.apply(blockItem.getBlock()
						.defaultBlockState());
				if (!level.getBlockState(offsetPos)
					.canBeReplaced() || !placed.canSurvive(level, offsetPos))
					continue;
				target = offsetPos;
				ghostState = placed;
				break hands;
			}
		}

		if (target == null) {
			clear();
			return;
		}

		if (target.equals(previous) && ghostState == previousState) {
			animationTicks++;
			return;
		}

		animationTicks = 0;
		BlockStateModel model = mc.getModelManager()
			.getBlockStateModelSet()
			.get(ghostState);
		List<BlockStateModelPart> parts = new ArrayList<>();
		if (mc.level != null)
			model.collectParts(mc.level, target, ghostState, RandomSource.create(42L), parts);
		ghostParts = parts;
	}

	private static void clear() {
		target = null;
		ghostState = null;
		ghostParts = List.of();
		animationTicks = 0;
	}

	private static float fade(float partialTicks) {
		return Mth.clamp((animationTicks + partialTicks) / FADE_TICKS, 0, 1);
	}

	/** Draws the ghost of the block placement assist would place. */
	public static void submitGhost(SubmitCustomGeometryEvent event) {
		BlockPos pos = target;
		List<BlockStateModelPart> parts = ghostParts;
		if (pos == null || parts.isEmpty() || !CClient.ghostPreviews())
			return;

		float partialTicks = Minecraft.getInstance()
			.getDeltaTracker()
			.getGameTimeDeltaPartialTick(false);
		int alpha = Mth.floor(fade(partialTicks) * .5f * 255);
		if (alpha <= 4)
			return;

		QuadInstance instance = new QuadInstance();
		instance.setColor(ARGB.color(alpha, 0xFFFFFF));
		instance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);

		Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
		PoseStack poseStack = event.getPoseStack();
		poseStack.pushPose();
		poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
		event.getSubmitNodeCollector()
			.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS),
				(pose, buffer) -> {
					for (BlockStateModelPart part : parts) {
						for (Direction direction : Direction.values())
							for (BakedQuad quad : part.getQuads(direction))
								buffer.putBakedQuad(pose, quad, instance);
						for (BakedQuad quad : part.getQuads(null))
							buffer.putBakedQuad(pose, quad, instance);
					}
				});
		poseStack.popPose();
	}

	/** Catnip's placement indicator (TRIANGLE style): a small arrow by the crosshair pointing at the ghost. */
	public static void renderIndicator(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
		BlockPos pos = target;
		Minecraft mc = Minecraft.getInstance();
		if (pos == null || mc.options.hideGui || CClient.placementIndicator() == PlacementIndicatorSetting.NONE)
			return;

		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 toTarget = Vec3.atCenterOf(pos)
			.subtract(camera.position());
		Vector3fc left = camera.leftVector();
		Vector3fc up = camera.upVector();
		double screenX = -(toTarget.x * left.x() + toTarget.y * left.y() + toTarget.z * left.z());
		double screenY = -(toTarget.x * up.x() + toTarget.y * up.y() + toTarget.z * up.z());
		if (screenX * screenX + screenY * screenY < 1.0E-4)
			return;

		float fade = fade(deltaTracker.getGameTimeDeltaPartialTick(false));
		int color = ARGB.color(Mth.floor(fade * 0xC0), 0xFFFFFF);
		float distance = 7 + (1 - fade) * 6;

		Matrix3x2fStack pose = guiGraphics.pose();
		pose.pushMatrix();
		pose.translate(guiGraphics.guiWidth() / 2f, guiGraphics.guiHeight() / 2f);
		pose.rotate((float) Mth.atan2(screenY, screenX));
		pose.translate(distance, 0);
		// a 3 px deep triangle pointing along +x
		guiGraphics.fill(0, -2, 1, 3, color);
		guiGraphics.fill(1, -1, 2, 2, color);
		guiGraphics.fill(2, 0, 3, 1, color);
		pose.popMatrix();
	}

}
