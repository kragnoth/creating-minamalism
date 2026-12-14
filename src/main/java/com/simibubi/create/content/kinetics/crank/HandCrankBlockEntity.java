package com.simibubi.create.content.kinetics.crank;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's HandCrankBlockEntity. Port changes: the cranking sound is played from {@link #tick} on the client
 * (the port's KineticBlockEntity has no tickAudio); {@code getRenderedHandle} moved into {@link HandCrankRenderer}
 * (26.1.2 render states).
 */
public class HandCrankBlockEntity extends GeneratingKineticBlockEntity {

	public int inUse;
	public boolean backwards;
	/**
	 * In degrees
	 */
	public float independentAngle;
	public float chasingAngularVelocity;

	public HandCrankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public void turn(boolean back) {
		boolean update = false;

		if (getGeneratedSpeed() == 0 || back != backwards)
			update = true;

		inUse = 10;
		this.backwards = back;
		if (update && !level.isClientSide())
			updateGeneratedRotation();
	}

	/**
	 * In degrees
	 */
	public float getIndependentAngle(float partialTicks) {
		return independentAngle + partialTicks * chasingAngularVelocity;
	}

	@Override
	public float getGeneratedSpeed() {
		Block block = getBlockState().getBlock();
		if (!(block instanceof HandCrankBlock crank))
			return 0;
		int speed = (inUse == 0 ? 0 : clockwise() ? -1 : 1) * crank.getRotationSpeed();
		return convertToDirection(speed, getBlockState().getValue(HandCrankBlock.FACING));
	}

	protected boolean clockwise() {
		return backwards;
	}

	@Override
	public void write(ValueOutput compound, boolean clientPacket) {
		compound.putInt("InUse", inUse);
		compound.putBoolean("Backwards", backwards);
		super.write(compound, clientPacket);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		inUse = compound.getIntOr("InUse", 0);
		backwards = compound.getBooleanOr("Backwards", false);
		super.read(compound, clientPacket);
	}

	@Override
	public void tick() {
		super.tick();

		float actualAngularSpeed = KineticBlockEntity.convertToAngular(getSpeed());
		chasingAngularVelocity += (actualAngularSpeed - chasingAngularVelocity) / 4f;
		independentAngle += chasingAngularVelocity;

		if (inUse > 0) {
			inUse--;

			if (inUse == 0 && !level.isClientSide()) {
				sequenceContext = null;
				updateGeneratedRotation();
			}
		}

		if (level.isClientSide())
			tickAudio();
	}

	/** Create: the renderer draws the rotating shaft under the handle (valve handles: no). */
	public boolean shouldRenderShaft() {
		return true;
	}

	@Override
	protected Block getStressConfigKey() {
		return getBlockState().is(AllBlocks.HAND_CRANK.get()) ? AllBlocks.HAND_CRANK.get()
			: AllBlocks.COPPER_VALVE_HANDLE.get();
	}

	/** Client only (from {@link #tick}). Create's playAt(volume, pitch) with the cranking entry's .075 / .5 factors. */
	private void tickAudio() {
		if (inUse > 0 && level.getGameTime() % 10 == 0) {
			if (!getBlockState().is(AllBlocks.HAND_CRANK.get()))
				return;
			level.playLocalSound(worldPosition, AllSoundEvents.CRANKING.get(), SoundSource.BLOCKS,
				inUse / 2.5f * .075f, (.65f + (10 - inUse) / 10f) * .5f, true);
		}
	}

}
