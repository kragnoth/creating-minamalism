package com.simibubi.create.api.contraption.storage.item;

import com.mojang.serialization.MapCodec;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.api.registry.SimpleRegistry;
import com.simibubi.create.impl.contraption.storage.MountedItemStorageFallbackProvider;

import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public abstract class MountedItemStorageType<T extends MountedItemStorage> {
	public static final Codec<MountedItemStorageType<?>> CODEC = CreateBuiltInRegistries.MOUNTED_ITEM_STORAGE_TYPE.byNameCodec();
	public static final SimpleRegistry<Block, MountedItemStorageType<?>> REGISTRY = Util.make(() -> {
		SimpleRegistry<Block, MountedItemStorageType<?>> registry = SimpleRegistry.create();
		registry.registerProvider(MountedItemStorageFallbackProvider.INSTANCE);
		return registry;
	});

	public final MapCodec<? extends T> codec;
	protected MountedItemStorageType(MapCodec<? extends T> codec) {
		this.codec = codec;
	}

	public final boolean is(TagKey<MountedItemStorageType<?>> tag) {
		// Port: no intrusive holders on a NeoForge registry; same check through the registry's holder (as ContraptionType)
		return CreateBuiltInRegistries.MOUNTED_ITEM_STORAGE_TYPE.wrapAsHolder(this).is(tag);
	}

	@Nullable
	public abstract T mount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be);
}
