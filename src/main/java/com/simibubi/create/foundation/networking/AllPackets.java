package com.simibubi.create.foundation.networking;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Stand-in for Create's AllPackets (Catnip's networking layer is not available for 26.1.2): registers the port's
 * payloads with NeoForge. Handlers run on the main thread (NeoForge default).
 */
public class AllPackets {

	public static final String NETWORK_VERSION = "1";

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar(NETWORK_VERSION);
		registrar.playToServer(ValueSettingsPacket.TYPE, ValueSettingsPacket.STREAM_CODEC, ValueSettingsPacket::handle);
	}

}
