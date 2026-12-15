package com.simibubi.create.content.contraptions.sync;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecs;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ClientMotionPacket(Vec3 motion, boolean onGround, float limbSwing) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, ClientMotionPacket> STREAM_CODEC = StreamCodec.composite(
			CatnipStreamCodecs.VEC3, ClientMotionPacket::motion,
			ByteBufCodecs.BOOL, ClientMotionPacket::onGround,
			ByteBufCodecs.FLOAT, ClientMotionPacket::limbSwing,
	        ClientMotionPacket::new
	);

	public static final Type<ClientMotionPacket> TYPE = new Type<>(Create.asResource("client_motion"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(ServerPlayer). */
	public static void handle(ClientMotionPacket packet, IPayloadContext context) {
		packet.handle((ServerPlayer) context.player());
	}

	public void handle(ServerPlayer sender) {
		if (sender == null)
			return;
		sender.setDeltaMovement(motion);
		sender.setOnGround(onGround);
		if (onGround) {
			sender.causeFallDamage(sender.fallDistance, 1, sender.damageSources().fall());
			sender.fallDistance = 0;
			sender.connection.resetFlyingTicks();
		}
		PacketDistributor.sendToPlayersTrackingEntity(sender,
				new LimbSwingUpdatePacket(sender.getId(), sender.position(), limbSwing));
	}
}
