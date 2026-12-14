package com.simibubi.create.content.kinetics.mechanicalArm;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import com.simibubi.create.Create;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of Create's ArmPlacementPacket (client to server: the interaction points chosen while placing an arm) and its
 * nested ClientBoundRequest (server to client: "send your selection for the arm at pos"). 26.1.2 / port changes:
 * NeoForge payloads registered in {@code AllPackets}; the point list is a {@code List<CompoundTag>}. The server also
 * ignores a packet from a player far from the arm or who cannot build (Create trusts the client).
 */
public record ArmPlacementPacket(List<CompoundTag> tag, BlockPos pos) implements CustomPacketPayload {

	public static final Type<ArmPlacementPacket> TYPE = new Type<>(Create.asResource("place_arm"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ArmPlacementPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.COMPOUND_TAG.apply(ByteBufCodecs.list()), ArmPlacementPacket::tag,
		BlockPos.STREAM_CODEC, ArmPlacementPacket::pos,
		ArmPlacementPacket::new);

	public ArmPlacementPacket(Collection<ArmInteractionPoint> points, BlockPos pos) {
		this(serialize(points, pos), pos);
	}

	private static List<CompoundTag> serialize(Collection<ArmInteractionPoint> points, BlockPos pos) {
		List<CompoundTag> tags = new ArrayList<>();
		for (ArmInteractionPoint point : points)
			tags.add(point.serialize(pos));
		return tags;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Server side (main thread). */
	public static void handle(ArmPlacementPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (player.isSpectator() || !player.mayBuild())
			return;
		Level world = player.level();
		BlockPos pos = packet.pos;
		if (!world.isLoaded(pos) || player.distanceToSqr(pos.getCenter()) > 64 * 64)
			return;
		BlockEntity blockEntity = world.getBlockEntity(pos);
		if (!(blockEntity instanceof ArmBlockEntity arm))
			return;

		arm.interactionPointTag = new ArrayList<>(packet.tag);
	}

	public record ClientBoundRequest(BlockPos pos) implements CustomPacketPayload {
		public static final Type<ClientBoundRequest> TYPE = new Type<>(Create.asResource("place_arm_request"));

		public static final StreamCodec<RegistryFriendlyByteBuf, ClientBoundRequest> STREAM_CODEC =
			BlockPos.STREAM_CODEC.map(ClientBoundRequest::new, ClientBoundRequest::pos)
				.cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}

		/** Client side (main thread). */
		public static void handle(ClientBoundRequest packet, IPayloadContext context) {
			ArmInteractionPointHandler.flushSettings(packet.pos);
		}
	}

}
