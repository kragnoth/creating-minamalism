package com.simibubi.create.content.kinetics.hydrodam;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.model.TiledBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The five non-master cells of a {@link HydroDamHousingBlock}, drawn by their own block models.
 * Breaking any cell breaks the whole housing.
 */
public class HydroDamHousingStructuralBlock extends Block implements TiledBlock, IWrenchable, IProxyHoveringInformation {

	public static final MapCodec<HydroDamHousingStructuralBlock> CODEC = simpleCodec(HydroDamHousingStructuralBlock::new);

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<HydroDamPart> PART =
		EnumProperty.create("part", HydroDamPart.class, p -> p != HydroDamPart.D0H0);

	public HydroDamHousingStructuralBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)
			.setValue(PART, HydroDamPart.D0H1));
	}

	@Override
	protected MapCodec<? extends HydroDamHousingStructuralBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(FACING, PART);
		super.createBlockStateDefinition(builder);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.block();
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
		boolean includeData, Player player) {
		return new ItemStack(AllItems.HYDRO_DAM_HOUSING.get());
	}

	/** Not Create: wrenching any cell mirrors the whole housing through its master (see {@link HydroDamFlip}). */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		BlockPos clickedPos = context.getClickedPos();
		Level level = context.getLevel();
		if (!masterValid(level, clickedPos, state))
			return InteractionResult.PASS;
		BlockPos masterPos = getMaster(clickedPos, state);
		return HydroDamFlip.flip(level, masterPos, level.getBlockState(masterPos));
	}

	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		BlockPos clickedPos = context.getClickedPos();
		Level level = context.getLevel();

		if (masterValid(level, clickedPos, state)) {
			BlockPos masterPos = getMaster(clickedPos, state);
			context = HydroDamFlip.contextOnMaster(context, masterPos);
			state = level.getBlockState(masterPos);
			if (state.getBlock() instanceof IWrenchable master)
				return master.onSneakWrenched(state, context);
		}

		return IWrenchable.super.onSneakWrenched(state, context);
	}

	/** Like Create's water wheel parts: the goggle overlay shows the housing's information. */
	@Override
	public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
		return masterValid(level, pos, state) ? getMaster(pos, state) : pos;
	}

	public static BlockPos getMaster(BlockPos pos, BlockState state) {
		BlockPos offset = state.getValue(PART)
			.offset(state.getValue(FACING));
		return pos.offset(-offset.getX(), -offset.getY(), -offset.getZ());
	}

	private static boolean masterValid(BlockGetter level, BlockPos pos, BlockState state) {
		BlockState master = level.getBlockState(getMaster(pos, state));
		return master.is(AllBlocks.HYDRO_DAM_HOUSING.get()) && master.getValue(HydroDamHousingBlock.FACING) == state.getValue(FACING);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
		boolean movedByPiston) {
		if (masterValid(level, pos, state))
			level.destroyBlock(getMaster(pos, state), true);
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		if (!level.isClientSide() && player.isCreative() && masterValid(level, pos, state))
			level.destroyBlock(getMaster(pos, state), false);
		return super.playerWillDestroy(level, pos, state, player);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rot) {
		return state;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state;
	}

}
