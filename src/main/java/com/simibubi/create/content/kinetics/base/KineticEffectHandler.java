package com.simibubi.create.content.kinetics.base;

import com.simibubi.create.content.kinetics.base.IRotate.SpeedLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's KineticEffectHandler: the rotation indicator particles (sent by the server when a kinetic block
 * is placed or a generator's speed level changes; drawn only for players wearing goggles).
 * <p>
 * The overstressed smoke / recovery cloud half of Create's handler lives in
 * {@link KineticBlockEntity#spawnOverStressedEffect()} (spawned from the client update packet, phase A).
 */
public class KineticEffectHandler {

	int particleSpawnCountdown;
	KineticBlockEntity kte;

	public KineticEffectHandler(KineticBlockEntity kte) {
		this.kte = kte;
	}

	/** Server tick: spawns queued indicators after a 2 tick delay (as in Create, so the new speed is known). */
	public void tick() {
		Level world = kte.getLevel();
		if (world == null || world.isClientSide())
			return;
		if (particleSpawnCountdown > 0)
			if (--particleSpawnCountdown == 0)
				spawnRotationIndicators();
	}

	public void queueRotationIndicators() {
		particleSpawnCountdown = 2;
	}

	public void spawnRotationIndicators() {
		float speed = kte.getSpeed();
		if (speed == 0)
			return;

		BlockState state = kte.getBlockState();
		Block block = state.getBlock();
		if (!(block instanceof KineticBlock kb))
			return;

		float radius1 = kb.getParticleInitialRadius();
		float radius2 = kb.getParticleTargetRadius();

		Axis axis = kb.getRotationAxis(state);
		BlockPos pos = kte.getBlockPos();
		Level world = kte.getLevel();
		if (axis == null)
			return;
		if (world == null)
			return;

		Vec3 vec = Vec3.atCenterOf(pos);
		SpeedLevel speedLevel = SpeedLevel.of(speed);
		int color = speedLevel.getColor();
		int particleSpeed = speedLevel.getParticleSpeed();
		particleSpeed *= (int) Math.signum(speed);

		if (world instanceof ServerLevel serverLevel) {
			RotationIndicatorParticleData particleData =
				new RotationIndicatorParticleData(color, particleSpeed, radius1, radius2, 10, axis);
			serverLevel.sendParticles(particleData, vec.x, vec.y, vec.z, 20, 0, 0, 0, 1);
		}
	}

}
