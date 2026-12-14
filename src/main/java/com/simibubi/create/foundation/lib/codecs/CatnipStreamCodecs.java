package com.simibubi.create.foundation.lib.codecs;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;

public interface CatnipStreamCodecs {
    StreamCodec<FriendlyByteBuf, Character> CHAR = new StreamCodec<>() {
        public Character decode(FriendlyByteBuf buffer) {
            return buffer.readChar();
        }

        public void encode(FriendlyByteBuf buffer, Character value) {
            buffer.writeChar(value);
        }
    };
    StreamCodec<RegistryFriendlyByteBuf, Holder<Fluid>> HOLDER_FLUID = ByteBufCodecs.holderRegistry(Registries.FLUID);
    StreamCodec<RegistryFriendlyByteBuf, Fluid> FLUID = ByteBufCodecs.registry(Registries.FLUID);
    StreamCodec<ByteBuf, Tag> COMPOUND_AS_TAG = ByteBufCodecs.COMPOUND_TAG.map(
        Function.identity(),
        tag -> (CompoundTag) tag
    );
    StreamCodec<FriendlyByteBuf, ListTag> COMPOUND_LIST_TAG = new StreamCodec<>() {
        @Override
        public ListTag decode(FriendlyByteBuf buffer) {
            return buffer.readCollection(size -> new ListTag(), COMPOUND_AS_TAG);
        }

        @Override
        public void encode(FriendlyByteBuf buffer, ListTag value) {
            buffer.writeCollection(value, COMPOUND_AS_TAG);
        }
    };
    StreamCodec<ByteBuf, BlockState> BLOCK_STATE = ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY);
    StreamCodec<ByteBuf, BlockPos> NULLABLE_BLOCK_POS = CatnipStreamCodecBuilders.nullable(BlockPos.STREAM_CODEC);
    StreamCodec<ByteBuf, Direction.Axis> AXIS = CatnipStreamCodecBuilders.ofEnum(Direction.Axis.class);
    // port: Catnip had these; Fly dropped them (Vec3 has its own STREAM_CODEC in 26.1). Kept so Create code ports by import.
    StreamCodec<ByteBuf, Vec3> VEC3 = Vec3.STREAM_CODEC;
    StreamCodec<ByteBuf, Vec3i> VEC3I = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, Vec3i::getX, ByteBufCodecs.VAR_INT, Vec3i::getY, ByteBufCodecs.VAR_INT, Vec3i::getZ, Vec3i::new);
    StreamCodec<ByteBuf, Rotation> ROTATION = CatnipStreamCodecBuilders.ofEnum(Rotation.class);
    StreamCodec<ByteBuf, Mirror> MIRROR = CatnipStreamCodecBuilders.ofEnum(Mirror.class);

    // optimization: 2 values, use bool instead of ofEnum
    StreamCodec<ByteBuf, InteractionHand> HAND = ByteBufCodecs.BOOL.map(
        value -> value ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND,
        hand -> hand == InteractionHand.MAIN_HAND
    );

    StreamCodec<FriendlyByteBuf, BlockHitResult> BLOCK_HIT_RESULT = StreamCodec.composite(
        ByteBufCodecs.BOOL,
        i -> i.getType() == HitResult.Type.MISS,
        Vec3.STREAM_CODEC,
        HitResult::getLocation,
        Direction.STREAM_CODEC,
        BlockHitResult::getDirection,
        BlockPos.STREAM_CODEC,
        BlockHitResult::getBlockPos,
        ByteBufCodecs.BOOL,
        BlockHitResult::isInside,
        (miss, location, direction, blockPos, isInside) -> miss ? BlockHitResult.miss(
            location,
            direction,
            blockPos
        ) : new BlockHitResult(location, direction, blockPos, isInside)
    );
}
