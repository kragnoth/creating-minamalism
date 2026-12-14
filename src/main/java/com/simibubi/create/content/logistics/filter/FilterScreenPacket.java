package com.simibubi.create.content.logistics.filter;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute;
import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecBuilders;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record FilterScreenPacket(Option option, @Nullable CompoundTag data) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, FilterScreenPacket> STREAM_CODEC = StreamCodec.composite(
			Option.STREAM_CODEC, FilterScreenPacket::option,
			CatnipStreamCodecBuilders.nullable(ByteBufCodecs.COMPOUND_TAG), FilterScreenPacket::data,
			FilterScreenPacket::new
	);

	public FilterScreenPacket(Option option) {
		this(option, null);
	}

	public static final Type<FilterScreenPacket> TYPE = new Type<>(Create.asResource("configure_filter"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(ServerPlayer). */
	public static void handle(FilterScreenPacket packet, IPayloadContext context) {
		packet.handle((ServerPlayer) context.player());
	}

	public void handle(ServerPlayer player) {
		CompoundTag tag = this.data == null ? new CompoundTag() : this.data;

		if (player.containerMenu instanceof FilterMenu c) {
			if (this.option == Option.WHITELIST)
				c.blacklist = false;
			if (this.option == Option.BLACKLIST)
				c.blacklist = true;
			if (this.option == Option.RESPECT_DATA)
				c.respectNBT = true;
			if (this.option == Option.IGNORE_DATA)
				c.respectNBT = false;
			if (this.option == Option.UPDATE_FILTER_ITEM)
				c.ghostInventory.setStackInSlot(
					tag.getIntOr("Slot", 0),
					ItemStack.OPTIONAL_CODEC.parse(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("Item"))
						.result().orElse(ItemStack.EMPTY)
				);
		}

		if (player.containerMenu instanceof AttributeFilterMenu c) {
			if (option == Option.WHITELIST)
				c.whitelistMode = AttributeFilterWhitelistMode.WHITELIST_DISJ;
			if (option == Option.WHITELIST2)
				c.whitelistMode = AttributeFilterWhitelistMode.WHITELIST_CONJ;
			if (option == Option.BLACKLIST)
				c.whitelistMode = AttributeFilterWhitelistMode.BLACKLIST;
			if (option == Option.ADD_TAG)
				c.appendSelectedAttribute(ItemAttribute.loadStatic(data, player.registryAccess()), false);
			if (option == Option.ADD_INVERTED_TAG)
				c.appendSelectedAttribute(ItemAttribute.loadStatic(data, player.registryAccess()), true);
		}

	}

	public enum Option {
		WHITELIST, WHITELIST2, BLACKLIST, RESPECT_DATA, IGNORE_DATA, UPDATE_FILTER_ITEM, ADD_TAG, ADD_INVERTED_TAG, UPDATE_ADDRESS; // UPDATE_ADDRESS kept so ordinals match Create (package filter not ported)

		public static final StreamCodec<ByteBuf, Option> STREAM_CODEC = CatnipStreamCodecBuilders.ofEnum(Option.class);
	}
}
