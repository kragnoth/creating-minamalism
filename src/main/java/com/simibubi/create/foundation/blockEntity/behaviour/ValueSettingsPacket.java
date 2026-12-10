package com.simibubi.create.foundation.blockEntity.behaviour;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of Create's ValueSettingsPacket (+ the checks of its BlockEntityConfigurationPacket parent) as a NeoForge
 * payload: the client's chosen value (or a short click, with hand + hit) for the value settings behaviour with
 * {@code behaviourIndex} as its {@code netId()}. Registered in {@code AllPackets}.
 */
public record ValueSettingsPacket(BlockPos pos, int row, int value, @Nullable InteractionHand interactHand,
	@Nullable BlockHitResult hitResult, Direction side, boolean ctrlDown, int behaviourIndex)
	implements CustomPacketPayload {

	public static final Type<ValueSettingsPacket> TYPE = new Type<>(Create.asResource("value_settings"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ValueSettingsPacket> STREAM_CODEC =
		StreamCodec.of(ValueSettingsPacket::encode, ValueSettingsPacket::decode);

	private static void encode(FriendlyByteBuf buf, ValueSettingsPacket p) {
		buf.writeBlockPos(p.pos);
		buf.writeVarInt(p.row);
		buf.writeVarInt(p.value);
		buf.writeBoolean(p.interactHand != null);
		if (p.interactHand != null)
			buf.writeEnum(p.interactHand);
		buf.writeBoolean(p.hitResult != null);
		if (p.hitResult != null)
			buf.writeBlockHitResult(p.hitResult);
		buf.writeEnum(p.side);
		buf.writeBoolean(p.ctrlDown);
		buf.writeVarInt(p.behaviourIndex);
	}

	private static ValueSettingsPacket decode(FriendlyByteBuf buf) {
		BlockPos pos = buf.readBlockPos();
		int row = buf.readVarInt();
		int value = buf.readVarInt();
		InteractionHand hand = buf.readBoolean() ? buf.readEnum(InteractionHand.class) : null;
		BlockHitResult hit = buf.readBoolean() ? buf.readBlockHitResult() : null;
		Direction side = buf.readEnum(Direction.class);
		boolean ctrl = buf.readBoolean();
		int index = buf.readVarInt();
		return new ValueSettingsPacket(pos, row, value, hand, hit, side, ctrl, index);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** Server side (main thread). Create: BlockEntityConfigurationPacket.handle + applySettings. */
	public static void handle(ValueSettingsPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (player.isSpectator() || !player.mayBuild())
			return;
		Level world = player.level();
		if (!world.isLoaded(packet.pos))
			return;
		if (!player.isWithinBlockInteractionRange(packet.pos, 20))
			return;
		BlockEntity blockEntity = world.getBlockEntity(packet.pos);
		if (!(blockEntity instanceof SmartBlockEntity be))
			return;

		packet.applySettings(player, be);
		be.sendData();
		be.setChanged();
	}

	private void applySettings(ServerPlayer player, SmartBlockEntity be) {
		for (BlockEntityBehaviour behaviour : be.getAllBehaviours()) {
			if (!(behaviour instanceof ValueSettingsBehaviour valueSettingsBehaviour))
				continue;
			if (!valueSettingsBehaviour.acceptsValueSettings())
				continue;
			if (behaviourIndex != valueSettingsBehaviour.netId())
				continue;
			if (interactHand != null) {
				if (hitResult != null)
					valueSettingsBehaviour.onShortInteract(player, interactHand, side, hitResult);
				return;
			}
			valueSettingsBehaviour.setValueSettings(player, new ValueSettings(row, value), ctrlDown);
			return;
		}
	}
}
