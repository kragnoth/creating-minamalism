package com.simibubi.create.content.kinetics.motor;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's CreativeMotorBlockEntity. The KineticScrollValueBehaviour is replaced
 * by a plain saved int until the value-box/behaviour system is ported; ComputerCraft
 * support is dropped.
 */
public class CreativeMotorBlockEntity extends GeneratingKineticBlockEntity {

	public static final int DEFAULT_SPEED = 16;
	public static final int MAX_SPEED = 256;

	/** Speed presets cycled by right-clicking. */
	private static final int[] SPEED_STEPS = { 1, 2, 4, 8, 16, 32, 64, 128, 256 };

	protected int generatedSpeed = DEFAULT_SPEED;

	public CreativeMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void initialize() {
		super.initialize();
		if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
			updateGeneratedRotation();
	}

	@Override
	public float getGeneratedSpeed() {
		if (!(getBlockState().getBlock() instanceof CreativeMotorBlock))
			return 0;
		return convertToDirection(generatedSpeed, getBlockState().getValue(CreativeMotorBlock.FACING));
	}

	/**
	 * Steps the motor through {@link #SPEED_STEPS}; going below the smallest step flips
	 * the direction. Returns the new configured speed.
	 */
	public int cycleSpeed(boolean down) {
		int magnitude = Math.abs(generatedSpeed);
		int sign = generatedSpeed < 0 ? -1 : 1;
		int index = 0;
		for (int i = 0; i < SPEED_STEPS.length; i++)
			if (SPEED_STEPS[i] <= magnitude)
				index = i;

		if (down) {
			if (index == 0)
				sign = -sign;
			else
				index--;
		} else {
			index = Math.min(index + 1, SPEED_STEPS.length - 1);
		}

		generatedSpeed = Mth.clamp(sign * SPEED_STEPS[index], -MAX_SPEED, MAX_SPEED);
		updateGeneratedRotation();
		return generatedSpeed;
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		compound.putInt("ScrollValue", generatedSpeed);
		super.write(compound, clientPacket);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		generatedSpeed = compound.getIntOr("ScrollValue", DEFAULT_SPEED);
		super.read(compound, clientPacket);
	}

}
