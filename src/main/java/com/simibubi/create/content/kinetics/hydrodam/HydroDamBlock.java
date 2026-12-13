package com.simibubi.create.content.kinetics.hydrodam;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.model.TiledBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hydro dam spillway segment (NOT in Create; see the README's planned additions). This is the
 * master block (bottom, upstream cell) of a 2 deep x 3 high x 1 wide multiblock; the other five
 * cells are {@link HydroDamStructuralBlock}s. {@code facing} points DOWNSTREAM.
 * <p>
 * Phase 5: water pass-through. The master polls (scheduled tick, every {@link #CHECK_INTERVAL}
 * ticks): if there is water in the block touching the intake (the upstream face of the top cell),
 * it puts a water source block in front of the outlet (downstream face of the bottom cell), which
 * then flows away like any water. When the intake runs dry the source is taken away again, and
 * the water recedes. The interior is not real, nothing is consumed from the reservoir.
 * Not done yet: rotation / stress, animated water in the recesses.
 * <p>
 * Placement: the cell the player aims at becomes the <b>front</b> (the downstream bottom cell, where the water
 * leaves), and the segment extends back towards the player, so the intake (top, upstream) faces the player and
 * the outlet (bottom, downstream) faces away. {@link HydroDamBlockItem} moves the master (this block) one
 * block upstream of the aimed cell to do that; see {@link #masterForFront}.
 * <p>
 * Wrench: right-click mirrors the segment front to back along its 2-block depth axis ({@link HydroDamFlip});
 * sneak + right-click picks it up.
 */
public class HydroDamBlock extends Block implements TiledBlock, IWrenchable {

	public static final MapCodec<HydroDamBlock> CODEC = simpleCodec(HydroDamBlock::new);

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** True while this dam is keeping a water source at its outlet. */
	public static final BooleanProperty FLOWING = BooleanProperty.create("flowing");

	/** Ticks between checks of the intake. */
	public static final int CHECK_INTERVAL = 10;

	public HydroDamBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
			.setValue(FLOWING, false));
	}

	@Override
	protected MapCodec<? extends HydroDamBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(FACING, FLOWING);
		super.createBlockStateDefinition(builder);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return HydroDamProfile.shape(state.getValue(FACING), HydroDamPart.D0H0);
	}

	/** Where the master (upstream bottom cell) goes so that the front (downstream bottom cell) is at {@code front}. */
	public static BlockPos masterForFront(BlockPos front, Direction facing) {
		return front.relative(facing.getOpposite());
	}

	/** Wrench: mirror front to back (the whole segment keeps its six cells; the master moves one block). */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return HydroDamFlip.flip(context.getLevel(), context.getClickedPos(), state);
	}

	/** The block that touches the intake: upstream of the top cell. */
	public static BlockPos intakePos(BlockPos master, Direction facing) {
		return master.above(2)
			.relative(facing.getOpposite());
	}

	/** The block in front of the outlet: downstream of the bottom cell of the downstream column. */
	public static BlockPos outletPos(BlockPos master, Direction facing) {
		return master.relative(facing, 2);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		// The water leaves in the direction the player looks, so the intake faces the player.
		// getClickedPos() is the master here: HydroDamBlockItem already moved it one block back from the aimed cell.
		Direction facing = context.getHorizontalDirection();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			BlockPos target = pos.offset(part.offset(facing));
			if (level.isOutsideBuildHeight(target) || !level.getBlockState(target)
				.canBeReplaced())
				return null;
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level.isClientSide() || oldState.is(this))
			return;
		Direction facing = state.getValue(FACING);
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			level.setBlock(pos.offset(part.offset(facing)), AllBlocks.HYDRO_DAM_STRUCTURE.get()
				.defaultBlockState()
				.setValue(HydroDamStructuralBlock.FACING, facing)
				.setValue(HydroDamStructuralBlock.PART, part), 3);
		}
		level.scheduleTick(pos, this, CHECK_INTERVAL);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Direction facing = state.getValue(FACING);
		BlockPos intake = intakePos(pos, facing);
		BlockPos outlet = outletPos(pos, facing);
		// Never force chunks to load just to look at the water.
		if (level.isLoaded(intake) && level.isLoaded(outlet)) {
			boolean water = level.getFluidState(intake)
				.is(FluidTags.WATER);
			boolean flowing = state.getValue(FLOWING);
			BlockState outState = level.getBlockState(outlet);
			boolean outIsSource = outState.getFluidState()
				.isSource() && outState.is(Blocks.WATER);

			if (water) {
				if (!outIsSource && outState.canBeReplaced())
					level.setBlock(outlet, Blocks.WATER.defaultBlockState(), 3);
				if (!flowing)
					level.setBlock(pos, state.setValue(FLOWING, true), 3);
			} else if (flowing) {
				// Only take back a source we put there; anything else at the outlet is left alone.
				if (outIsSource)
					level.setBlock(outlet, Blocks.AIR.defaultBlockState(), 3);
				level.setBlock(pos, state.setValue(FLOWING, false), 3);
			}
		}
		level.scheduleTick(pos, this, CHECK_INTERVAL);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		spawnSpray(level, pos, state, random);
	}

	/**
	 * Client: spray and mist where the water leaves the outlet arch, while the dam is passing water. Called from the
	 * random display ticks of all six cells (the structure blocks pass their master), so the spray keeps going.
	 */
	public static void spawnSpray(Level level, BlockPos master, BlockState state, RandomSource random) {
		if (!state.is(AllBlocks.HYDRO_DAM.get()) || !state.getValue(FLOWING))
			return;
		Direction facing = state.getValue(FACING);
		Direction across = facing.getClockWise();
		// the outlet's opening: the downstream face of the bottom downstream cell, 12 px wide, 9-11 px high
		Vec3 mouth = Vec3.atBottomCenterOf(master.relative(facing, 1))
			.add(facing.getStepX() * 0.55, 0, facing.getStepZ() * 0.55);
		for (int i = 0; i < 10; i++) {
			double a = (random.nextDouble() - 0.5) * 0.75;
			double out = 0.05 + random.nextDouble() * 0.2;
			level.addParticle(ParticleTypes.SPLASH, mouth.x + across.getStepX() * a,
				mouth.y + 0.05 + random.nextDouble() * 0.45, mouth.z + across.getStepZ() * a, facing.getStepX() * out,
				0.08 + random.nextDouble() * 0.15, facing.getStepZ() * out);
		}
		for (int i = 0; i < 2; i++) {
			double a = (random.nextDouble() - 0.5) * 0.7;
			level.addParticle(ParticleTypes.CLOUD, mouth.x + across.getStepX() * a + facing.getStepX() * 0.3,
				mouth.y + 0.2 + random.nextDouble() * 0.3, mouth.z + across.getStepZ() * a + facing.getStepZ() * 0.3,
				facing.getStepX() * 0.03, 0.02, facing.getStepZ() * 0.03);
		}
	}

	/** Safety net: dams from before this phase, or with a lost tick, pick the schedule up again. */
	@Override
	protected boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (!level.getBlockTicks()
			.hasScheduledTick(pos, this))
			level.scheduleTick(pos, this, CHECK_INTERVAL);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
		boolean movedByPiston) {
		Direction facing = state.getValue(FACING);
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			BlockPos target = pos.offset(part.offset(facing));
			BlockState targetState = level.getBlockState(target);
			if (targetState.is(AllBlocks.HYDRO_DAM_STRUCTURE.get())
				&& targetState.getValue(HydroDamStructuralBlock.FACING) == facing
				&& targetState.getValue(HydroDamStructuralBlock.PART) == part)
				level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
		}
		// A dam that was passing water takes its outlet source with it.
		if (state.getValue(FLOWING)) {
			BlockPos outlet = outletPos(pos, facing);
			BlockState outState = level.getBlockState(outlet);
			if (outState.is(Blocks.WATER) && outState.getFluidState()
				.isSource())
				level.setBlock(outlet, Blocks.AIR.defaultBlockState(), 3);
		}
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rot) {
		// Rotating a placed multiblock would orphan its structure blocks.
		return state;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state;
	}

}
