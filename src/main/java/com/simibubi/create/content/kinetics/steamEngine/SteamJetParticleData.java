package com.simibubi.create.content.kinetics.steamEngine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllParticleTypes;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Port of Create's SteamJetParticleData. 26.1.2 / port changes: a plain {@link ParticleOptions} (no Create
 * {@code ICustomParticleDataWithSprite}); the type is registered in {@link AllParticleTypes} with these codecs and
 * the sprite provider ({@link SteamJetParticle.Factory}) in {@code CreateClient}.
 */
public class SteamJetParticleData implements ParticleOptions {

	public static final MapCodec<SteamJetParticleData> CODEC = RecordCodecBuilder.mapCodec(i -> i
		.group(Codec.FLOAT.fieldOf("speed")
			.forGetter(p -> p.speed))
		.apply(i, SteamJetParticleData::new));

	public static final StreamCodec<ByteBuf, SteamJetParticleData> STREAM_CODEC = ByteBufCodecs.FLOAT.map(
		SteamJetParticleData::new, p -> p.speed);

	float speed;

	public SteamJetParticleData(float speed) {
		this.speed = speed;
	}

	public SteamJetParticleData() {
		this(0);
	}

	@Override
	public ParticleType<?> getType() {
		return AllParticleTypes.STEAM_JET.get();
	}

}
