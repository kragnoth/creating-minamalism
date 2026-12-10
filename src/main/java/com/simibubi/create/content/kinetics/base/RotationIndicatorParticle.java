package com.simibubi.create.content.kinetics.base;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.infrastructure.config.CClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's RotationIndicatorParticle: glitter sprites circling the block's axis in its speed level colour.
 * <p>
 * 26.1.2 / port changes: built on {@link SimpleAnimatedParticle} (single quad, sprite set); the angle is driven by
 * the level's game time (Catnip's AnimationTickHolder is not available). Create creates the particle invisible when
 * the player has no goggles; here the provider just does not create it (client config {@code overlayWithoutGoggles}
 * shows them anyway).
 */
public class RotationIndicatorParticle extends SimpleAnimatedParticle {

	protected float radius;
	protected float radius1;
	protected float radius2;
	protected float speed;
	protected Axis axis;
	protected Vec3 origin;
	protected Vec3 offset;

	private RotationIndicatorParticle(ClientLevel world, double x, double y, double z, int color, float radius1,
		float radius2, float speed, Axis axis, int lifeSpan, SpriteSet sprite) {
		super(world, x, y, z, sprite, 0);
		this.xd = 0;
		this.yd = 0;
		this.zd = 0;
		this.origin = new Vec3(x, y, z);
		this.quadSize *= 0.75F;
		this.lifetime = lifeSpan + this.random.nextInt(32);
		this.setFadeColor(color);
		this.setColor(mixColors(color, 0xFFFFFF, .5f));
		this.setSpriteFromAge(sprite);
		this.radius1 = radius1;
		this.radius = radius1;
		this.radius2 = radius2;
		this.speed = speed;
		this.axis = axis;
		this.offset = axis.isHorizontal() ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
		move(0, 0, 0);
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
	}

	@Override
	public void tick() {
		super.tick();
		radius += (radius2 - radius) * .1f;
	}

	@Override
	public void move(double x, double y, double z) {
		float time = level.getGameTime() % 24000L;
		float angle = (float) ((time * speed) % 360) - (speed / 2 * age * (((float) age) / lifetime));
		if (speed < 0 && axis.isVertical())
			angle += 180;
		Vec3 position = rotate(this.offset.scale(radius), angle, axis).add(origin);
		this.x = position.x;
		this.y = position.y;
		this.z = position.z;
	}

	/** Catnip's VecHelper.rotate: rotates {@code vec} by {@code deg} degrees around {@code axis}. */
	static Vec3 rotate(Vec3 vec, double deg, Axis axis) {
		if (deg == 0)
			return vec;
		float angle = (float) (deg / 180f * Math.PI);
		double sin = Math.sin(angle);
		double cos = Math.cos(angle);
		double x = vec.x;
		double y = vec.y;
		double z = vec.z;
		return switch (axis) {
			case X -> new Vec3(x, y * cos - z * sin, z * cos + y * sin);
			case Y -> new Vec3(x * cos + z * sin, y, z * cos - x * sin);
			case Z -> new Vec3(x * cos - y * sin, y * cos + x * sin, z);
		};
	}

	static int mixColors(int color1, int color2, float w) {
		int r = (int) (((color1 >> 16) & 0xFF) * (1 - w) + ((color2 >> 16) & 0xFF) * w);
		int g = (int) (((color1 >> 8) & 0xFF) * (1 - w) + ((color2 >> 8) & 0xFF) * w);
		int b = (int) ((color1 & 0xFF) * (1 - w) + (color2 & 0xFF) * w);
		return r << 16 | g << 8 | b;
	}

	public static class Factory implements ParticleProvider<RotationIndicatorParticleData> {
		private final SpriteSet spriteSet;

		public Factory(SpriteSet animatedSprite) {
			this.spriteSet = animatedSprite;
		}

		@Override
		public @Nullable Particle createParticle(RotationIndicatorParticleData data, ClientLevel worldIn, double x, double y,
			double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
			Minecraft mc = Minecraft.getInstance();
			LocalPlayer player = mc.player;
			boolean visible = worldIn != mc.level || player != null && GogglesItem.isWearingGoggles(player)
				|| CClient.overlayWithoutGoggles();
			if (!visible)
				return null;
			return new RotationIndicatorParticle(worldIn, x, y, z, data.color, data.radius1, data.radius2, data.speed,
				data.getAxis(), data.lifeSpan, this.spriteSet);
		}
	}

}
