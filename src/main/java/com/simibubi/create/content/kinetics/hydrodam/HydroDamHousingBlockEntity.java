package com.simibubi.create.content.kinetics.hydrodam;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Block entity of the hydro dam housing master: the dam's generator.
 * <p>
 * Dams and housings chain side by side indefinitely. A <b>chain</b> is the unbroken row of dam and housing
 * masters with the same facing, along the width axis. Every dam in the chain that is passing water
 * ({@code flowing=true}) adds {@link #CAPACITY_KEY}'s capacity, and the chain's total is shared evenly by the
 * housings in it. Each housing turns at the small water wheel's speed (8 RPM) while its chain has at least one
 * flowing dam. Housings side by side are also shaft-connected, so a block of housings is one network.
 * <p>
 * Numbers (author's brief): speed = a small water wheel's; stress = 2x a large water wheel's base output.
 * A large wheel gives 128 SU/RPM x 4 RPM = 512 SU, so each flowing dam gives 1024 SU: 128 SU/RPM (config
 * {@code stressCapacity.hydro_dam}) x 8 RPM.
 */
public class HydroDamHousingBlockEntity extends GeneratingKineticBlockEntity {

	/** Small water wheel speed (Create: clamp(flowScore) * 8 / size, size 1). */
	public static final float SPEED = 8;
	/** Config key of the capacity each flowing dam adds (SU per RPM). */
	public static final String CAPACITY_KEY = "hydro_dam";
	/** Safety limit on how far the chain is followed in each direction. */
	public static final int MAX_CHAIN = 1024;

	private int flowingDams;
	private int housings = 1;

	public HydroDamHousingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		setLazyTickRate(20);
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		scanChain();
	}

	/** Counts flowing dams and housings in this housing's chain and updates the generator if they changed. */
	public void scanChain() {
		Level level = getLevel();
		if (level == null || level.isClientSide())
			return;
		BlockState state = getBlockState();
		if (!state.is(AllBlocks.HYDRO_DAM_HOUSING.get()))
			return;
		Direction facing = state.getValue(HydroDamHousingBlock.FACING);
		Direction across = facing.getClockWise();

		int dams = 0;
		int housingCount = 1;
		for (Direction dir : new Direction[] { across, across.getOpposite() }) {
			BlockPos pos = worldPosition;
			for (int i = 0; i < MAX_CHAIN; i++) {
				pos = pos.relative(dir);
				if (!level.isLoaded(pos))
					break;
				BlockState other = level.getBlockState(pos);
				if (HydroDamHousingBlock.masterFacing(other) != facing)
					break;
				if (other.is(AllBlocks.HYDRO_DAM_HOUSING.get()))
					housingCount++;
				else if (other.getValue(HydroDamBlock.FLOWING))
					dams++;
			}
		}

		if (dams == flowingDams && housingCount == housings)
			return;
		flowingDams = dams;
		housings = housingCount;
		updateGeneratedRotation();
		setChanged();
	}

	@Override
	public float getGeneratedSpeed() {
		return flowingDams > 0 ? SPEED : 0;
	}

	@Override
	public float calculateAddedStressCapacity() {
		float perDam = (float) AllConfigs.getStressCapacity(Create.asResource(CAPACITY_KEY));
		float capacity = housings <= 0 ? 0 : perDam * flowingDams / housings;
		this.lastCapacityProvided = capacity;
		return capacity;
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		flowingDams = compound.getIntOr("FlowingDams", 0);
		housings = compound.getIntOr("ChainHousings", 1);
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		super.write(compound, clientPacket);
		compound.putInt("FlowingDams", flowingDams);
		compound.putInt("ChainHousings", housings);
	}

}
