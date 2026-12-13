package com.simibubi.create;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.kinetics.base.RotationIndicatorParticleData;
import com.simibubi.create.content.kinetics.fan.AirFlowParticleData;
import com.simibubi.create.content.kinetics.steamEngine.SteamJetParticleData;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Port of Create's AllParticleTypes (the ones the ported blocks use, same ids). Client providers are registered in
 * {@code CreateClient} through {@code RegisterParticleProvidersEvent}.
 */
public class AllParticleTypes {

	public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
		DeferredRegister.create(Registries.PARTICLE_TYPE, Create.ID);

	public static final DeferredHolder<ParticleType<?>, ParticleType<RotationIndicatorParticleData>> ROTATION_INDICATOR =
		register("rotation_indicator", RotationIndicatorParticleData.CODEC, RotationIndicatorParticleData.STREAM_CODEC);

	public static final DeferredHolder<ParticleType<?>, ParticleType<AirFlowParticleData>> AIR_FLOW =
		register("air_flow", AirFlowParticleData.CODEC, AirFlowParticleData.STREAM_CODEC);

	public static final DeferredHolder<ParticleType<?>, ParticleType<SteamJetParticleData>> STEAM_JET =
		register("steam_jet", SteamJetParticleData.CODEC, SteamJetParticleData.STREAM_CODEC);

	private static <T extends ParticleOptions> DeferredHolder<ParticleType<?>, ParticleType<T>> register(String name,
		MapCodec<T> codec, StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
		return PARTICLE_TYPES.register(name, () -> new ParticleType<T>(false) {
			@Override
			public MapCodec<T> codec() {
				return codec;
			}

			@Override
			public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
				return streamCodec;
			}
		});
	}

	public static void register(IEventBus modEventBus) {
		PARTICLE_TYPES.register(modEventBus);
	}

}
