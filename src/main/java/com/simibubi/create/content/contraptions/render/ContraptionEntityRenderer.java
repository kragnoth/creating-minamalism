package com.simibubi.create.content.contraptions.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.apache.commons.lang3.tuple.MutablePair;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.actor.AllMovementRenders;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderState;
/**
 * Port of Create's ContraptionEntityRenderer (C1a), without Flywheel.
 * <p>
 * Each moved block is drawn from its block state model (the same {@link BlockModelRenderState} the port's kinetic
 * renderers use), placed at its local position under the entity's {@code applyLocalTransforms} (the bearing's
 * rotation), lit from the world at the block's current global position. The per-block model states are built once per
 * structure and cached in the {@link ClientContraption}; a block change ({@code ContraptionBlockChangedPacket}) marks
 * the cache dirty.
 * <p>
 * The moving parts of actors (saw blade, drill head) are drawn after the blocks, through {@link AllMovementRenders}
 * (R1a). Not drawn yet (Create draws them through Flywheel visuals / the virtual render world): block entities on
 * the contraption (chests, signs, the moving parts of other kinetic blocks and actors), and faces between
 * neighbouring moved blocks are not culled.
 */
public class ContraptionEntityRenderer<C extends AbstractContraptionEntity>
	extends EntityRenderer<C, ContraptionEntityRenderer.State> {

	private final BlockModelResolver blockModelResolver;

	public ContraptionEntityRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.blockModelResolver = context.getBlockModelResolver();
	}

	/** One moved block: its resolved model, local position, and light for this frame. */
	public static class BlockEntry {
		public final BlockPos localPos;
		public final BlockModelRenderState model = new BlockModelRenderState();
		public int light;

		BlockEntry(BlockPos localPos) {
			this.localPos = localPos;
		}
	}

	public static class State extends EntityRenderState {
		public @Nullable List<BlockEntry> blocks;
		public @Nullable List<MovementRenderState> actors; // R1a: moving parts of saws, drills, ...
		public final Matrix4f localTransform = new Matrix4f();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public boolean shouldRender(C entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
		if (entity.getContraption() == null)
			return false;
		if (!entity.isAliveOrStale())
			return false;
		if (!entity.isReadyForRender())
			return false;
		return super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ);
	}

	@Override
	protected AABB getBoundingBoxForCulling(C entity) {
		return entity.getBoundingBox()
			.inflate(1);
	}

	@Override
	public void extractRenderState(C entity, State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.blocks = null;
		state.actors = null;
		Contraption contraption = entity.getContraption();
		if (contraption == null)
			return;

		ClientContraption client = contraption.getOrCreateClientContraptionLazy();
		List<BlockEntry> blocks = getOrBuild(client, contraption);
		if (blocks.isEmpty())
			return;

		PoseStack local = new PoseStack();
		entity.applyLocalTransforms(local, partialTicks);
		state.localTransform.set(local.last()
			.pose());

		Level level = entity.level();
		BlockPos.MutableBlockPos global = new BlockPos.MutableBlockPos();
		for (BlockEntry entry : blocks) {
			Vec3 at = entity.toGlobalVector(Vec3.atCenterOf(entry.localPos), partialTicks);
			global.set(at.x, at.y, at.z);
			entry.light = level.hasChunkAt(global) ? LevelRenderer.getLightCoords(level, global) : 0;
		}
		state.blocks = blocks;
		state.actors = extractActors(entity, contraption, local.last(), state.localTransform, partialTicks);
	}

	/**
	 * R1a: asks the {@link AllMovementRenders} behaviour of each actor (saw, drill, ...) for what it draws this frame.
	 * Light is read at the actor's current global position, as for the blocks.
	 */
	private @Nullable List<MovementRenderState> extractActors(C entity, Contraption contraption,
		PoseStack.Pose transform, Matrix4f worldMatrix, float partialTicks) {
		List<MovementRenderState> actors = null;
		Level level = entity.level();
		BlockPos.MutableBlockPos global = new BlockPos.MutableBlockPos();
		for (MutablePair<StructureBlockInfo, MovementContext> actor : contraption.getActors()) {
			MovementContext context = actor.getRight();
			if (context == null)
				continue;
			if (context.world == null)
				context.world = level;
			MovementRenderBehaviour render = AllMovementRenders.get(context.state);
			if (render == null)
				continue;
			Vec3 at = entity.toGlobalVector(Vec3.atCenterOf(context.localPos), partialTicks);
			global.set(at.x, at.y, at.z);
			int light = level.hasChunkAt(global) ? LevelRenderer.getLightCoords(level, global) : 0;
			MovementRenderState renderState = render.getRenderState(context, transform, worldMatrix, light);
			if (renderState == null)
				continue;
			if (actors == null)
				actors = new ArrayList<>();
			actors.add(renderState);
		}
		return actors;
	}

	@SuppressWarnings("unchecked")
	private List<BlockEntry> getOrBuild(ClientContraption client, Contraption contraption) {
		Object cache = client.renderCache;
		if (cache instanceof List<?> list && !client.structureDirty)
			return (List<BlockEntry>) list;

		List<BlockEntry> built = new ArrayList<>();
		for (Map.Entry<BlockPos, StructureBlockInfo> e : contraption.getBlocks()
			.entrySet()) {
			BlockState blockState = e.getValue()
				.state();
			if (blockState.getRenderShape() != RenderShape.MODEL)
				continue;
			BlockEntry entry = new BlockEntry(e.getKey());
			blockModelResolver.update(entry.model, blockState, KineticBlockEntityRenderer.DISPLAY_CONTEXT);
			built.add(entry);
		}
		client.renderCache = built;
		client.structureDirty = false;
		return built;
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		List<BlockEntry> blocks = state.blocks;
		if (blocks == null)
			return;
		poseStack.pushPose();
		poseStack.mulPose(state.localTransform);
		for (BlockEntry entry : blocks) {
			BlockPos pos = entry.localPos;
			poseStack.pushPose();
			poseStack.translate(pos.getX(), pos.getY(), pos.getZ());
			entry.model.submit(poseStack, collector, entry.light, OverlayTexture.NO_OVERLAY, 0);
			poseStack.popPose();
		}
		poseStack.popPose();
		if (state.actors != null)
			for (MovementRenderState actor : state.actors)
				actor.submit(poseStack, collector); // R1a
		super.submit(state, poseStack, collector, camera);
	}

}
