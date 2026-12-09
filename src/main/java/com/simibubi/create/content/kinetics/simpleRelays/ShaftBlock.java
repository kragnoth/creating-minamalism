package com.simibubi.create.content.kinetics.simpleRelays;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's ShaftBlock. Encasing, girder conversion, powered shafts and the
 * pole placement helper are left for a later pass.
 */
public class ShaftBlock extends AbstractShaftBlock {

	public static final MapCodec<ShaftBlock> CODEC = simpleCodec(ShaftBlock::new);

	public ShaftBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends ShaftBlock> codec() {
		return CODEC;
	}

	public static boolean isShaft(BlockState state) {
		return state.is(AllBlocks.SHAFT.get());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return AllShapes.SIX_VOXEL_POLE.get(state.getValue(AXIS));
	}

	@Override
	public float getParticleTargetRadius() {
		return .35f;
	}

	@Override
	public float getParticleInitialRadius() {
		return .125f;
	}

}
