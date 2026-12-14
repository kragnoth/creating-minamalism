package com.simibubi.create.content.kinetics.transmission.sequencer;

import java.util.Vector;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.networking.BlockEntityConfigurationPacket;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Port of Create's ConfigureSequencedGearshiftPacket (client -> server, sent when the screen closes). Port changes:
 * a NeoForge payload registered in {@code AllPackets} with {@link BlockEntityConfigurationPacket#handle}; no
 * ComputerCraft check (not ported).
 */
public class ConfigureSequencedGearshiftPacket extends BlockEntityConfigurationPacket<SequencedGearshiftBlockEntity> {

	public static final Type<ConfigureSequencedGearshiftPacket> TYPE =
		new Type<>(Create.asResource("configure_sequencer"));

	public static final StreamCodec<ByteBuf, ConfigureSequencedGearshiftPacket> STREAM_CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, packet -> packet.pos,
		Instruction.STREAM_CODEC.apply(ByteBufCodecs.collection(Vector::new)), packet -> packet.instructions,
		ConfigureSequencedGearshiftPacket::new);

	private final Vector<Instruction> instructions;

	public ConfigureSequencedGearshiftPacket(BlockPos pos, Vector<Instruction> instructions) {
		super(pos);
		this.instructions = instructions;
	}

	@Override
	protected void applySettings(ServerPlayer player, SequencedGearshiftBlockEntity be) {
		be.run(-1);
		be.instructions = this.instructions;
		be.sendData();
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

}
