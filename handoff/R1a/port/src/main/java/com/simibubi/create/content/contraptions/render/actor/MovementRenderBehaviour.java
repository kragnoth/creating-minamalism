package com.simibubi.create.content.contraptions.render.actor;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;

/**
 * Client-side drawing of an actor's moving part on a contraption (the saw's blade, the drill's head). Registered per
 * block in {@link AllMovementRenders}; Create's {@code MovementBehaviour} API is left unchanged (Create-Fly stores
 * this on the behaviour, the port keeps it in a registry of its own).
 * <p>
 * Create-Fly's camera / font / virtual render world parameters are dropped: there is no Flywheel here and the light
 * comes in as a plain value.
 */
public interface MovementRenderBehaviour {

	/**
	 * @param context     the actor's movement context ({@code state}, {@code localPos}, {@code rotation},
	 *                    {@code relativeMotion}, {@code contraption}, {@code getAnimationSpeed()})
	 * @param transform   the contraption's local transform (what Create-Fly calls {@code transform}); apply it with
	 *                    {@code buffer.transform(transform).translate(context.localPos)}
	 * @param worldMatrix the same transform as a matrix, for {@code SuperByteBuffer.useLevelLight}'s light transform
	 *                    (the entity's own pose already carries its world position)
	 * @param light       packed world light at the actor's block, as the contraption's blocks use
	 * @return what to submit after the blocks, or null for nothing
	 */
	@Nullable
	MovementRenderState getRenderState(MovementContext context, PoseStack.Pose transform, Matrix4f worldMatrix,
		int light);

}
