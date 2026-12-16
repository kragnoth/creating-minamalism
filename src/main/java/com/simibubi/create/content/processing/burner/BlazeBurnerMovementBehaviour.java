package com.simibubi.create.content.processing.burner;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.lib.animation.LerpedFloat;
import com.simibubi.create.foundation.lib.animation.LerpedFloat.Chaser;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BlazeBurnerMovementBehaviour: smoke particles and the head turning to face the camera on a moving
 * burner. Drawing is {@link BlazeBurnerMovementRenderBehaviour} (registered in {@code AllMovementRenders}).
 * <p>
 * Port changes: the train conductor hat ({@code Conductor} data, carriage orientation, {@code hasSchedule}) is left out
 * until trains (T-jobs) exist, so the head always turns toward the camera.
 */
public class BlazeBurnerMovementBehaviour implements MovementBehaviour {

	@Override
	public ItemStack canBeDisabledVia(MovementContext context) {
		return null;
	}

	@Override
	public void tick(MovementContext context) {
		if (!context.world.isClientSide())
			return;
		if (!shouldRender(context))
			return;

		RandomSource r = context.world.getRandom();
		Vec3 c = context.position;
		Vec3 v = c.add(VecHelper.offsetRandomly(Vec3.ZERO, r, .125f)
			.multiply(1, 0, 1));
		if (r.nextInt(3) == 0 && context.motion.length() < 1 / 64f)
			context.world.addParticle(ParticleTypes.LARGE_SMOKE, v.x, v.y, v.z, 0, 0, 0);

		LerpedFloat headAngle = getHeadAngle(context);
		headAngle.chase(
			headAngle.getValue() + AngleHelper.getShortestAngleDiff(headAngle.getValue(), getTargetAngle(context)), .5f,
			Chaser.exp(5));
		headAngle.tickChaser();
	}

	public void invalidate(MovementContext context) {
		context.data.remove("Conductor");
	}

	private boolean shouldRender(MovementContext context) {
		return context.state.getOptionalValue(BlazeBurnerBlock.HEAT_LEVEL)
			.orElse(HeatLevel.NONE) != HeatLevel.NONE;
	}

	/** Shared with the render behaviour: the lerped head angle kept in {@code context.temporaryData}. */
	static LerpedFloat getHeadAngle(MovementContext context) {
		if (!(context.temporaryData instanceof LerpedFloat))
			context.temporaryData = LerpedFloat.angular()
				.startWithValue(getTargetAngle(context));
		return (LerpedFloat) context.temporaryData;
	}

	private static float getTargetAngle(MovementContext context) {
		Entity player = Minecraft.getInstance().getCameraEntity();
		if (player != null && !player.isInvisible() && context.position != null) {
			Vec3 applyRotation = context.contraption.entity.reverseRotation(player.position()
				.subtract(context.position), 1);
			double dx = applyRotation.x;
			double dz = applyRotation.z;
			return AngleHelper.deg(-Mth.atan2(dz, dx)) - 90;
		}
		return 0;
	}

	@Override
	public boolean disableBlockEntityRendering() {
		return true;
	}

}
