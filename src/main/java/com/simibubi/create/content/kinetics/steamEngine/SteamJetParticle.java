package com.simibubi.create.content.kinetics.steamEngine;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.math.Axis;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's SteamJetParticle: four quads turned around the jet's direction, a short animated puff.
 * <p>
 * 26.1.2 / port changes: drawn through {@link QuadParticleRenderState} ({@code extract} instead of {@code render});
 * each of Create's four quads is one {@code extractRotatedQuad} at Create's quad centre (rotated {@code (0, 1, 0)}
 * times the size), with an extra half turn about the quad's Y so vertex order and UVs match Create's. Opaque particle
 * layer (Create: {@code PARTICLE_SHEET_OPAQUE}); no light outside loaded chunks, as Create.
 */
public class SteamJetParticle extends SimpleAnimatedParticle {

	private float yaw, pitch;

	protected SteamJetParticle(ClientLevel world, SteamJetParticleData data, double x, double y, double z, double dx,
		double dy, double dz, SpriteSet sprite) {
		super(world, x, y, z, sprite, world.getRandom().nextFloat() * .5f);
		xd = 0;
		yd = 0;
		zd = 0;
		gravity = 0;
		quadSize = .375f;
		setLifetime(21);
		setPos(x, y, z);
		roll = oRoll = world.getRandom().nextFloat() * Mth.PI;
		yaw = (float) Mth.atan2(dx, dz) - Mth.PI;
		pitch = (float) Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) - Mth.PI / 2;
		this.setSpriteFromAge(sprite);
	}

	@Override
	public SingleQuadParticle.Layer getLayer() {
		return SingleQuadParticle.Layer.OPAQUE;
	}

	@Override
	public void extract(QuadParticleRenderState state, Camera camera, float partialTicks) {
		Vec3 vec3 = camera.position();
		float f = (float) (Mth.lerp(partialTicks, xo, x) - vec3.x);
		float f1 = (float) (Mth.lerp(partialTicks, yo, y) - vec3.y);
		float f2 = (float) (Mth.lerp(partialTicks, zo, z) - vec3.z);
		float f3 = Mth.lerp(partialTicks, this.oRoll, this.roll);
		float f4 = this.getQuadSize(partialTicks);

		for (int i = 0; i < 4; i++) {
			Quaternionf quaternion = Axis.YP.rotation(yaw);
			quaternion.mul(Axis.XP.rotation(pitch));
			quaternion.mul(Axis.YP.rotation(f3 + Mth.PI / 2 * i + roll));

			// Create offsets each corner by (0, 1, 0) before rotating: the quad's centre
			Vector3f centre = new Vector3f(0, 1, 0).rotate(quaternion)
				.mul(f4)
				.add(f, f1, f2);
			// Create's corners run (-1,-1), (-1,1), (1,1), (1,-1) with u1..u0: vanilla's order mirrored in x
			quaternion.mul(Axis.YP.rotation(Mth.PI));
			extractRotatedQuad(state, quaternion, centre.x(), centre.y(), centre.z(), partialTicks);
		}
	}

	@Override
	protected int getLightCoords(float partialTick) {
		BlockPos blockpos = BlockPos.containing(this.x, this.y, this.z);
		return this.level.hasChunkAt(blockpos) ? LevelRenderer.getLightCoords(level, blockpos) : 0;
	}

	public static class Factory implements ParticleProvider<SteamJetParticleData> {
		private final SpriteSet spriteSet;

		public Factory(SpriteSet animatedSprite) {
			this.spriteSet = animatedSprite;
		}

		@Override
		public Particle createParticle(SteamJetParticleData data, ClientLevel worldIn, double x, double y, double z,
			double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			return new SteamJetParticle(worldIn, data, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
		}
	}

}
