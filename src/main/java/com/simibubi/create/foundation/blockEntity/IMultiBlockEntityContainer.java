package com.simibubi.create.foundation.blockEntity;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.fluid.SmartFluidTank;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's IMultiBlockEntityContainer: a block entity that joins others of its type into one multiblock
 * (fluid tank, later item vault) through {@link com.simibubi.create.api.connectivity.ConnectivityHandler}.
 * <p>
 * 26.1.2: {@link Fluid#getTank} returns the port's transfer-API {@link SmartFluidTank} instead of NeoForge's removed
 * {@code IFluidTank}.
 */
public interface IMultiBlockEntityContainer {

	BlockPos getController();

	<T extends BlockEntity & IMultiBlockEntityContainer> @Nullable T getControllerBE();

	boolean isController();

	void setController(BlockPos pos);

	void removeController(boolean keepContents);

	@Nullable BlockPos getLastKnownPos();

	void preventConnectivityUpdate();

	void notifyMultiUpdated();

	// only used for FluidTank windows at present
	default void setExtraData(@Nullable Object data) {}

	default @Nullable Object getExtraData() {
		return null;
	}

	default Object modifyExtraData(Object data) {
		return data;
	}

	Direction.Axis getMainConnectionAxis();

	default Direction.Axis getMainAxisOf(BlockEntity be) {
		BlockState state = be.getBlockState();
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS))
			return state.getValue(BlockStateProperties.HORIZONTAL_AXIS);
		if (state.hasProperty(BlockStateProperties.FACING))
			return state.getValue(BlockStateProperties.FACING)
				.getAxis();
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			return state.getValue(BlockStateProperties.HORIZONTAL_FACING)
				.getAxis();
		return Direction.Axis.Y;
	}

	int getMaxLength(Direction.Axis longAxis, int width);

	int getMaxWidth();

	int getHeight();

	void setHeight(int height);

	int getWidth();

	void setWidth(int width);

	interface Inventory extends IMultiBlockEntityContainer {
		default boolean hasInventory() {
			return false;
		}
	}

	interface Fluid extends IMultiBlockEntityContainer {
		default boolean hasTank() {
			return false;
		}

		default int getTankSize(int tank) {
			return 0;
		}

		default void setTankSize(int tank, int blocks) {}

		default @Nullable SmartFluidTank getTank(int tank) {
			return null;
		}

		default FluidStack getFluid(int tank) {
			return FluidStack.EMPTY;
		}
	}
}
