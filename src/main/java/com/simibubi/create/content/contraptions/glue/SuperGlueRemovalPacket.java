package com.simibubi.create.content.contraptions.glue;

import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.Create;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SuperGlueRemovalPacket(int entityId, BlockPos soundSource) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, SuperGlueRemovalPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, SuperGlueRemovalPacket::entityId,
			BlockPos.STREAM_CODEC, SuperGlueRemovalPacket::soundSource,
			SuperGlueRemovalPacket::new
	);

	public void handle(ServerPlayer player) {
		Entity entity = player.level().getEntity(entityId);
		if (!(entity instanceof SuperGlueEntity superGlue))
			return;
		double range = 32;
		if (player.distanceToSqr(superGlue.position()) > range * range)
			return;
		player.level().playSound(null, soundSource, AllSoundEvents.SLIME_ADDED.get(), SoundSource.BLOCKS, 0.5F, 0.5F);
		superGlue.spawnParticles();
		entity.discard();
	}

	public static final Type<SuperGlueRemovalPacket> TYPE = new Type<>(Create.asResource("glue_removed"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(ServerPlayer). */
	public static void handle(SuperGlueRemovalPacket packet, IPayloadContext context) {
		packet.handle((ServerPlayer) context.player());
	}
}
