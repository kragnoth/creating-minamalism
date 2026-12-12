package com.simibubi.create.content.fluids;

import com.simibubi.create.foundation.fluid.FluidHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's FluidFX (client particles for fluids).
 * <p>
 * Port change: Create's own fluid particle types ({@code FLUID_PARTICLE}, {@code FLUID_DRIP}) are not ported; the
 * fluid's block particle stands in for both (water and lava still drip with vanilla's dripping particles).
 */
public class FluidFX {

	static RandomSource r = RandomSource.create();

	public static void splash(Level level, BlockPos pos, FluidStack fluidStack) {
		if (fluidStack.isEmpty())
			return;
		ParticleOptions particle = getFluidParticle(fluidStack);
		Vec3 center = VecHelper.getCenterOf(pos);
		for (int i = 0; i < 20; i++) {
			Vec3 v = VecHelper.offsetRandomly(Vec3.ZERO, r, .25f);
			Vec3 p = center.add(v);
			level.addParticle(particle, p.x, p.y, p.z, v.x, v.y, v.z);
		}
	}

	/** Create: a FluidParticleData of the fluid. Here the fluid's block particle (a splash for fluids without a block). */
	public static ParticleOptions getFluidParticle(FluidStack fluid) {
		FluidState state = fluid.getFluid()
			.defaultFluidState();
		if (state.isEmpty())
			return ParticleTypes.SPLASH;
		return new BlockParticleOption(ParticleTypes.BLOCK, state.createLegacyBlock());
	}

	public static ParticleOptions getDrippingParticle(FluidStack fluid) {
		if (FluidHelper.isWater(fluid.getFluid()))
			return ParticleTypes.DRIPPING_WATER;
		if (FluidHelper.isLava(fluid.getFluid()))
			return ParticleTypes.DRIPPING_LAVA;
		return getFluidParticle(fluid);
	}

	public static void spawnRimParticles(Level world, BlockPos pos, Direction side, int amount, ParticleOptions particle,
		float rimRadius) {
		Vec3 directionVec = Vec3.atLowerCornerOf(side.getUnitVec3i());
		for (int i = 0; i < amount; i++) {
			Vec3 vec = VecHelper.offsetRandomly(Vec3.ZERO, r, 1)
				.normalize();
			vec = VecHelper.clampComponentWise(vec, rimRadius)
				.multiply(VecHelper.axisAlingedPlaneOf(directionVec))
				.add(directionVec.scale(.45 + r.nextFloat() / 16f));
			Vec3 m = vec.scale(.05f);
			vec = vec.add(VecHelper.getCenterOf(pos));

			world.addAlwaysVisibleParticle(particle, vec.x, vec.y - 1 / 16f, vec.z, m.x, m.y, m.z);
		}
	}

	public static void spawnPouringLiquid(Level world, BlockPos pos, int amount, ParticleOptions particle,
		float rimRadius, Vec3 directionVec, boolean inbound) {
		for (int i = 0; i < amount; i++) {
			Vec3 vec = VecHelper.offsetRandomly(Vec3.ZERO, r, rimRadius * .75f);
			vec = vec.multiply(VecHelper.axisAlingedPlaneOf(directionVec))
				.add(directionVec.scale(.5 + r.nextFloat() / 4f));
			Vec3 m = vec.scale(1 / 4f);
			Vec3 centerOf = VecHelper.getCenterOf(pos);
			vec = vec.add(centerOf);
			if (inbound) {
				vec = vec.add(m);
				m = centerOf.add(directionVec.scale(.5))
					.subtract(vec)
					.scale(1 / 16f);
			}
			world.addAlwaysVisibleParticle(particle, vec.x, vec.y - 1 / 16f, vec.z, m.x, m.y, m.z);
		}
	}

}
