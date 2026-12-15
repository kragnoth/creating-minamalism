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

/**
 * Port of Create's ContraptionEntityRenderer (C1a), without Flywheel.
 * <p>
 * Each moved block is drawn from its block state model (the same {@link BlockModelRenderState} the port's kinetic
 * renderers use), placed at its local position under the entity's {@code applyLocalTransforms} (the bearing's
 * rotation), lit from the world at the block's current global position. The per-block model states are built once per
 * structure and cached in the {@link ClientContraption}; a block change ({@code ContraptionBlockChangedPacket}) marks
 * the cache dirty.
 * <p>
 * Not drawn yet (Create draws them through Flywheel visuals / the virtual render world): block entities on the
 * contraption (chests, signs, the moving parts of kinetic blocks and actors such as a saw's blade), and faces between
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
		super.submit(state, poseStack, collector, camera);
	}

}
