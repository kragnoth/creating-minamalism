package com.simibubi.create.foundation.networking;

import com.simibubi.create.content.contraptions.ContraptionBlockChangedPacket;
import com.simibubi.create.content.contraptions.ContraptionDisassemblyPacket;
import com.simibubi.create.content.contraptions.ContraptionStallPacket;
import com.simibubi.create.content.contraptions.glue.GlueEffectPacket;
import com.simibubi.create.content.contraptions.glue.SuperGlueRemovalPacket;
import com.simibubi.create.content.contraptions.glue.SuperGlueSelectionPacket;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmPlacementPacket;
import com.simibubi.create.content.kinetics.transmission.sequencer.ConfigureSequencedGearshiftPacket;
import com.simibubi.create.content.logistics.filter.FilterScreenPacket;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket;
import com.simibubi.create.foundation.gui.menu.ClearMenuPacket;
import com.simibubi.create.foundation.gui.menu.GhostItemSubmitPacket;
import com.simibubi.create.foundation.utility.ServerSpeedProvider;

import net.minecraft.network.protocol.Packet;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.simibubi.create.content.contraptions.MountedStorageSyncPacket;
import com.simibubi.create.content.contraptions.sync.ContraptionInteractionPacket;
import com.simibubi.create.content.contraptions.sync.ClientMotionPacket;
import com.simibubi.create.content.contraptions.sync.LimbSwingUpdatePacket;
import com.simibubi.create.content.equipment.armor.ToggleDivingBootsPacket;
/**
 * Stand-in for Create's AllPackets (Catnip's networking layer is not available for 26.1.2): registers the port's
 * payloads with NeoForge. Handlers run on the main thread (NeoForge default).
 * <p>
 * Subclasses of {@link BlockEntityConfigurationPacket} (client to server) and {@link BlockEntityDataPacket} (server
 * to client) go at the end of {@link #register} with the bases' generic handlers:
 * {@code registrar.playToServer(Foo.TYPE, Foo.STREAM_CODEC, BlockEntityConfigurationPacket::handle)} /
 * {@code registrar.playToClient(Bar.TYPE, Bar.STREAM_CODEC, BlockEntityDataPacket::handle)}.
 */
public class AllPackets {

	public static final String NETWORK_VERSION = "1";

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar(NETWORK_VERSION);
		registrar.playToServer(ValueSettingsPacket.TYPE, ValueSettingsPacket.STREAM_CODEC, ValueSettingsPacket::handle);
		registrar.playToServer(ArmPlacementPacket.TYPE, ArmPlacementPacket.STREAM_CODEC, ArmPlacementPacket::handle);
		registrar.playToClient(ArmPlacementPacket.ClientBoundRequest.TYPE,
			ArmPlacementPacket.ClientBoundRequest.STREAM_CODEC, ArmPlacementPacket.ClientBoundRequest::handle);
		registrar.playToServer(ConfigureSequencedGearshiftPacket.TYPE, ConfigureSequencedGearshiftPacket.STREAM_CODEC,
			BlockEntityConfigurationPacket::handle); // M4
		registrar.playToClient(ServerSpeedProvider.Packet.TYPE, ServerSpeedProvider.Packet.STREAM_CODEC,
			ServerSpeedProvider.Packet::handle); // C0
		registrar.playToServer(FilterScreenPacket.TYPE, FilterScreenPacket.STREAM_CODEC, FilterScreenPacket::handle);
		registrar.playToServer(ToggleDivingBootsPacket.TYPE, ToggleDivingBootsPacket.STREAM_CODEC,
			ToggleDivingBootsPacket::handle); // E1
		registrar.playToServer(GhostItemSubmitPacket.TYPE, GhostItemSubmitPacket.STREAM_CODEC,
			GhostItemSubmitPacket::handle);
		registrar.playToServer(ClearMenuPacket.TYPE, ClearMenuPacket.STREAM_CODEC, ClearMenuPacket::handle);
		registrar.playToServer(SuperGlueSelectionPacket.TYPE, SuperGlueSelectionPacket.STREAM_CODEC,
			SuperGlueSelectionPacket::handle);
		registrar.playToServer(SuperGlueRemovalPacket.TYPE, SuperGlueRemovalPacket.STREAM_CODEC,
			SuperGlueRemovalPacket::handle);
		registrar.playToClient(GlueEffectPacket.TYPE, GlueEffectPacket.STREAM_CODEC, GlueEffectPacket::handle);
		// C1a: contraptions
		registrar.playToClient(ContraptionStallPacket.TYPE, ContraptionStallPacket.STREAM_CODEC,
			ContraptionStallPacket::handle);
		registrar.playToClient(MountedStorageSyncPacket.TYPE, MountedStorageSyncPacket.STREAM_CODEC,
			MountedStorageSyncPacket::handle); // C1s2
		registrar.playToServer(ContraptionInteractionPacket.TYPE, ContraptionInteractionPacket.STREAM_CODEC,
			ContraptionInteractionPacket::handle); // C1s3
		registrar.playToServer(ClientMotionPacket.TYPE, ClientMotionPacket.STREAM_CODEC,
			ClientMotionPacket::handle); // C1c
		registrar.playToClient(LimbSwingUpdatePacket.TYPE, LimbSwingUpdatePacket.STREAM_CODEC,
			LimbSwingUpdatePacket::handle); // C1c
		registrar.playToClient(ContraptionDisassemblyPacket.TYPE, ContraptionDisassemblyPacket.STREAM_CODEC,
			ContraptionDisassemblyPacket::handle);
		registrar.playToClient(ContraptionBlockChangedPacket.TYPE, ContraptionBlockChangedPacket.STREAM_CODEC,
			ContraptionBlockChangedPacket::handle);
	}

}
