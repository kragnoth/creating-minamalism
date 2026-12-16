package com.simibubi.create.content.redstone.link;

import java.util.List;


import com.mojang.datafixers.util.Pair;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's RedstoneLinkBlockEntity. 26.1.2 / port: {@code blockUpdated} is
 * {@code updateNeighborsAt(pos, block, null)}; the factory panel support behaviour waits for P5.
 */
public class RedstoneLinkBlockEntity extends SmartBlockEntity {

	private boolean receivedSignalChanged;
	private int receivedSignal;
	private int transmittedSignal;
	private LinkBehaviour link;
	private boolean transmitter;


	public RedstoneLinkBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		// Port: Create also adds a FactoryPanelSupportBehaviour here (factory gauges, P5)
	}

	@Override
	public void addBehavioursDeferred(List<BlockEntityBehaviour> behaviours) {
		createLink();
		behaviours.add(link);
	}

	protected void createLink() {
		Pair<ValueBoxTransform, ValueBoxTransform> slots =
			ValueBoxTransform.Dual.makeSlots(RedstoneLinkFrequencySlot::new);
		link = transmitter ? LinkBehaviour.transmitter(this, slots, this::getSignal)
			: LinkBehaviour.receiver(this, slots, this::setSignal);
	}

	public int getSignal() {
		return transmittedSignal;
	}

	public void setSignal(int power) {
		if (receivedSignal != power)
			receivedSignalChanged = true;
		receivedSignal = power;
	}

	public void transmit(int strength) {
		transmittedSignal = strength;
		if (link != null)
			link.notifySignalChange();
	}

	@Override
	public void write(ValueOutput compound, boolean clientPacket) {
		compound.putBoolean("Transmitter", transmitter);
		compound.putInt("Receive", getReceivedSignal());
		compound.putBoolean("ReceivedChanged", receivedSignalChanged);
		compound.putInt("Transmit", transmittedSignal);
		super.write(compound, clientPacket);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		transmitter = compound.getBooleanOr("Transmitter", false);
		super.read(compound, clientPacket);

		receivedSignal = compound.getIntOr("Receive", 0);
		receivedSignalChanged = compound.getBooleanOr("ReceivedChanged", false);
		if (level == null || level.isClientSide() || !link.newPosition)
			transmittedSignal = compound.getIntOr("Transmit", 0);
	}

	@Override
	public void tick() {
		super.tick();

		if (isTransmitterBlock() != transmitter) {
			transmitter = isTransmitterBlock();
			LinkBehaviour prevlink = link;
			removeBehaviour(LinkBehaviour.TYPE);
			createLink();
			link.copyItemsFrom(prevlink);
			attachBehaviourLate(link);
		}

		if (transmitter)
			return;
		if (level.isClientSide())
			return;

		BlockState blockState = getBlockState();
		if (!blockState.is(AllBlocks.REDSTONE_LINK.get()))
			return;

		if ((getReceivedSignal() > 0) != blockState.getValue(RedstoneLinkBlock.POWERED)) {
			receivedSignalChanged = true;
			level.setBlockAndUpdate(worldPosition, blockState.cycle(RedstoneLinkBlock.POWERED));
		}

		if (receivedSignalChanged) {
			updateSelfAndAttached(blockState);
		}
	}

	@Override
	public void remove() {
		super.remove();

		updateSelfAndAttached(getBlockState());
	}

	public void updateSelfAndAttached(BlockState blockState) {
		Direction attachedFace = blockState.getValue(RedstoneLinkBlock.FACING)
			.getOpposite();
		BlockPos attachedPos = worldPosition.relative(attachedFace);
		level.updateNeighborsAt(worldPosition, level.getBlockState(worldPosition)
			.getBlock(), null);
		level.updateNeighborsAt(attachedPos, level.getBlockState(attachedPos)
			.getBlock(), null);
		receivedSignalChanged = false;
	}

	protected Boolean isTransmitterBlock() {
		return !getBlockState().getValue(RedstoneLinkBlock.RECEIVER);
	}

	public int getReceivedSignal() {
		return receivedSignal;
	}

}
