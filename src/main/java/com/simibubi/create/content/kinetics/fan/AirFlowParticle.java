package com.simibubi.create.content.kinetics.fan;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's AirFlowParticle: wind streaks following a fan's air current, recoloured by the processing type of
 * the segment they are in ({@link FanProcessingType#morphAirFlow}). 26.1.2: built on {@link SimpleAnimatedParticle}
 * (translucent single quad), sprites from {@code assets/create/particles/air_flow.json}.
 */
public class AirFlowParticle extends SimpleAnimatedParticle {

	private final @Nullable IAirCurrentSource source;
	private final Access access = new Access();

	protected AirFlowParticle(ClientLevel world, @Nullable IAirCurrentSource source, double x, double y, double z,
		SpriteSet sprite) {
		super(world, x, y, z, sprite, world.getRandom()
			.nextFloat() * .5f);
		this.source = source;
		this.quadSize *= 0.75F;
		this.lifetime = 40;
		hasPhysics = false;
		selectSprite(7);
		Vec3 offset = new Vec3(random.nextFloat() - .5f, random.nextFloat() - .5f, random.nextFloat() - .5f).normalize()
			.scale(random.nextFloat() * .25f);
		this.setPos(x + offset.x, y + offset.y, z + offset.z);
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		setColor(0xEEEEEE);
		setAlpha(.25f);
	}

	@Override
	public void tick() {
		if (source == null || source.isSourceRemoved()) {
			remove();
			return;
		}
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		if (this.age++ >= this.lifetime) {
			remove();
			return;
		}

		AirCurrent airCurrent = source.getAirCurrent();
		if (airCurrent == null || airCurrent.direction == null || !airCurrent.bounds.inflate(.25f)
			.contains(x, y, z)) {
			remove();
			return;
		}

		Vec3 directionVec = Vec3.atLowerCornerOf(airCurrent.direction.getUnitVec3i());
		Vec3 motion = directionVec.scale(1 / 8f);
		if (!airCurrent.pushing)
			motion = motion.scale(-1);

		double distance = new Vec3(x, y, z).subtract(Vec3.atCenterOf(source.getAirCurrentPos()))
			.multiply(directionVec)
			.length() - .5f;
		if (distance > airCurrent.maxDistance + 1 || distance < -.25f) {
			remove();
			return;
		}
		motion = motion.scale(airCurrent.maxDistance - (distance - 1f))
			.scale(.5f);

		FanProcessingType type = airCurrent.getTypeAt((float) distance);
		if (type == null) {
			setColor(0xEEEEEE);
			setAlpha(.25f);
			selectSprite((int) Mth.clamp((distance / airCurrent.maxDistance) * 8 + random.nextInt(4), 0, 7));
		} else {
			type.morphAirFlow(access, random);
			selectSprite(random.nextInt(3));
		}

		xd = motion.x;
		yd = motion.y;
		zd = motion.z;

		if (this.onGround) {
			this.xd *= 0.7;
			this.zd *= 0.7;
		}
		this.move(this.xd, this.yd, this.zd);
	}

	/** Create: lit by the world, not full bright like other SimpleAnimatedParticles. */
	@Override
	public int getLightCoords(float partialTick) {
		BlockPos blockpos = BlockPos.containing(this.x, this.y, this.z);
		return this.level.hasChunkAt(blockpos) ? LevelRenderer.getLightCoords(level, blockpos) : 0;
	}

	private void selectSprite(int index) {
		setSprite(sprites.get(index, 8));
	}

	public static class Factory implements ParticleProvider<AirFlowParticleData> {
		private final SpriteSet spriteSet;

		public Factory(SpriteSet animatedSprite) {
			this.spriteSet = animatedSprite;
		}

		@Override
		public Particle createParticle(AirFlowParticleData data, ClientLevel worldIn, double x, double y, double z,
			double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			BlockEntity be = worldIn.getBlockEntity(new BlockPos(data.posX, data.posY, data.posZ));
			IAirCurrentSource source = be instanceof IAirCurrentSource s ? s : null;
			return new AirFlowParticle(worldIn, source, x, y, z, this.spriteSet);
		}
	}

	private class Access implements FanProcessingType.AirFlowParticleAccess {
		@Override
		public void setColor(int color) {
			AirFlowParticle.this.setColor(color);
		}

		@Override
		public void setAlpha(float alpha) {
			AirFlowParticle.this.setAlpha(alpha);
		}

		@Override
		public void spawnExtraParticle(ParticleOptions options, float speedMultiplier) {
			level.addParticle(options, x, y, z, xd * speedMultiplier, yd * speedMultiplier, zd * speedMultiplier);
		}
	}

}
