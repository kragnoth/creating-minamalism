package com.simibubi.create.foundation.block;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Slimmed-down port of Create's IBE helper: ties a block to its block entity type and
 * hooks up the server-side ticker for {@link SmartBlockEntity}s.
 */
public interface IBE<T extends BlockEntity> extends EntityBlock {

	Class<T> getBlockEntityClass();

	BlockEntityType<? extends T> getBlockEntityType();

	@Override
	default @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return getBlockEntityType().create(pos, state);
	}

	@Override
	default <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		if (level.isClientSide())
			return null;
		if (!SmartBlockEntity.class.isAssignableFrom(getBlockEntityClass()))
			return null;
		return (l, p, s, be) -> {
			if (be instanceof SmartBlockEntity sbe)
				sbe.tick();
		};
	}

	default @Nullable T getBlockEntity(BlockGetter level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		Class<T> cls = getBlockEntityClass();
		return cls.isInstance(be) ? cls.cast(be) : null;
	}

}
