package com.simibubi.create.content.contraptions.sync;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecs;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record LimbSwingUpdatePacket(int entityId, Vec3 position, float limbSwing) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, LimbSwingUpdatePacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, LimbSwingUpdatePacket::entityId,
			CatnipStreamCodecs.VEC3, LimbSwingUpdatePacket::position,
			ByteBufCodecs.FLOAT, LimbSwingUpdatePacket::limbSwing,
	        LimbSwingUpdatePacket::new
	);

	public void handle(LocalPlayer player) {
		Entity entity = player.level().getEntity(entityId);
		if (entity == null)
			return;
		CompoundTag data = entity.getPersistentData();
		data.putInt("LastOverrideLimbSwingUpdate", 0);
		data.putFloat("OverrideLimbSwing", limbSwing);
		// 26.1.2: lerpTo(x, y, z, yRot, xRot, steps) -> moveOrInterpolateTo (as Create-Fly)
		entity.moveOrInterpolateTo(position, entity.getYRot(), entity.getXRot());
	}

	public static final Type<LimbSwingUpdatePacket> TYPE = new Type<>(Create.asResource("limbswing_update"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(LocalPlayer). */
	public static void handle(LimbSwingUpdatePacket packet, IPayloadContext context) {
		packet.handle((LocalPlayer) context.player());
	}
}
