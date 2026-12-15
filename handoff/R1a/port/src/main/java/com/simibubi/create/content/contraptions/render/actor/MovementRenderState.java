package com.simibubi.create.content.contraptions.render.actor;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;

/**
 * What one actor (saw, drill, ...) on a contraption draws this frame. Built by
 * {@link MovementRenderBehaviour#getRenderState} in the entity's extract phase and submitted after the contraption's
 * blocks. Client only.
 * <p>
 * Port note: the port's cached {@code SuperByteBuffer}s are shared and reset by every submit, so an implementation
 * holds plain data (partial, facing, angle, light) and builds its buffers inside {@link #submit}; it must not keep a
 * buffer between extract and submit.
 */
public interface MovementRenderState {

	/**
	 * Folds {@code pose} (the contraption's local transform) into the top of {@code matrices}, then moves to the
	 * actor's block {@code pos}. For implementations that draw with raw pose stack calls instead of a
	 * {@code SuperByteBuffer}.
	 */
	default void transform(PoseStack matrices, PoseStack.Pose pose, BlockPos pos) {
		PoseStack.Pose entry = matrices.last();
		entry.pose()
			.mul(pose.pose());
		entry.normal()
			.mul(pose.normal());
		entry.translate(pos.getX(), pos.getY(), pos.getZ());
	}

	/** Draws the actor. {@code matrices} is the entity's pose; the contraption's local transform is not applied yet. */
	void submit(PoseStack matrices, SubmitNodeCollector collector);

}
