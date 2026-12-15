package com.simibubi.create.content.contraptions.sync;

import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;

import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecBuilders;
import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ContraptionInteractionPacket(InteractionHand hand, int target, BlockPos localPos, Direction face) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, ContraptionInteractionPacket> STREAM_CODEC = StreamCodec.composite(
			CatnipStreamCodecBuilders.nullable(CatnipStreamCodecs.HAND), ContraptionInteractionPacket::hand,
			ByteBufCodecs.INT, ContraptionInteractionPacket::target,
			BlockPos.STREAM_CODEC, ContraptionInteractionPacket::localPos,
			Direction.STREAM_CODEC, ContraptionInteractionPacket::face,
			ContraptionInteractionPacket::new
	);

	public ContraptionInteractionPacket(AbstractContraptionEntity target, InteractionHand hand, BlockPos localPos, Direction side) {
		this(hand, target.getId(), localPos, side);
	}

	public static final Type<ContraptionInteractionPacket> TYPE = new Type<>(Create.asResource("contraption_interact"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(ServerPlayer). */
	public static void handle(ContraptionInteractionPacket packet, IPayloadContext context) {
		packet.handle((ServerPlayer) context.player());
	}

	public void handle(ServerPlayer sender) {
		if (sender == null)
			return;
		Entity entityByID = sender.level().getEntity(target);
		if (!(entityByID instanceof AbstractContraptionEntity contraptionEntity))
			return;
		AABB bb = contraptionEntity.getBoundingBox();
		double boundsExtra = Math.max(bb.getXsize(), bb.getYsize());
		double d = sender.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) + 10 + boundsExtra;
		if (!sender.hasLineOfSight(entityByID))
			d -= 3;
		d *= d;
		if (sender.distanceToSqr(entityByID) > d)
			return;
		if (contraptionEntity.handlePlayerInteraction(sender, localPos, face, hand))
			sender.swing(hand, true);
	}
}
