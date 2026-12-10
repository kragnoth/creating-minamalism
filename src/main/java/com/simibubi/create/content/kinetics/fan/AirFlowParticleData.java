package com.simibubi.create.content.kinetics.fan;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllParticleTypes;

import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Port of Create's AirFlowParticleData: the position of the air current source the particle follows. */
public class AirFlowParticleData implements ParticleOptions {

	public static final MapCodec<AirFlowParticleData> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.INT.fieldOf("x")
				.forGetter(p -> p.posX),
			Codec.INT.fieldOf("y")
				.forGetter(p -> p.posY),
			Codec.INT.fieldOf("z")
				.forGetter(p -> p.posZ))
		.apply(i, AirFlowParticleData::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, AirFlowParticleData> STREAM_CODEC =
		StreamCodec.composite(ByteBufCodecs.INT, p -> p.posX, ByteBufCodecs.INT, p -> p.posY, ByteBufCodecs.INT,
			p -> p.posZ, AirFlowParticleData::new);

	final int posX;
	final int posY;
	final int posZ;

	public AirFlowParticleData(Vec3i pos) {
		this(pos.getX(), pos.getY(), pos.getZ());
	}

	public AirFlowParticleData(int posX, int posY, int posZ) {
		this.posX = posX;
		this.posY = posY;
		this.posZ = posZ;
	}

	public AirFlowParticleData() {
		this(0, 0, 0);
	}

	@Override
	public ParticleType<?> getType() {
		return AllParticleTypes.AIR_FLOW.get();
	}

	public int getPosX() {
		return posX;
	}

	public int getPosY() {
		return posY;
	}

	public int getPosZ() {
		return posZ;
	}

}
