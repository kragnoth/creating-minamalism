package com.simibubi.create.content.equipment.armor;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.Create;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port addition (not in Create): the "toggle diving boots" key. Releases or re-engages the weights on the worn
 * diving boots ({@link AllDataComponents#DIVING_BOOTS_RELEASED}); released boots don't sink the wearer, so they can
 * swim without taking them off. Boots without the component behave exactly as in Create.
 */
public record ToggleDivingBootsPacket() implements CustomPacketPayload {
	public static final ToggleDivingBootsPacket INSTANCE = new ToggleDivingBootsPacket();
	public static final StreamCodec<ByteBuf, ToggleDivingBootsPacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);
	public static final Type<ToggleDivingBootsPacket> TYPE = new Type<>(Create.asResource("toggle_diving_boots"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(ToggleDivingBootsPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		ItemStack boots = DivingBootsItem.getWornItem(player);
		if (boots.isEmpty())
			return;

		boolean released = !DivingBootsItem.isReleased(boots);
		if (released)
			boots.set(AllDataComponents.DIVING_BOOTS_RELEASED, true);
		else
			boots.remove(AllDataComponents.DIVING_BOOTS_RELEASED);

		player.sendOverlayMessage(Component.translatable(released ? "create.diving_boots.released"
			: "create.diving_boots.engaged").withStyle(released ? ChatFormatting.AQUA : ChatFormatting.GOLD));
		player.level().playSound(null, player.blockPosition(),
			released ? SoundEvents.ARMOR_UNEQUIP_WOLF : SoundEvents.ARMOR_EQUIP_IRON.value(),
			SoundSource.PLAYERS, .6f, released ? 1.2f : .8f);
	}
}
