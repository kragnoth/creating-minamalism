package com.simibubi.create.content.fluids.pipes;

import java.util.List;

import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import net.minecraft.world.level.block.entity.BlockEntity;
/**
 * Port of Create's FluidPipeBlockEntity (pipe and encased pipe): the {@link FluidTransportBehaviour} of a six-way
 * pipe, plus the rim attachments its renderer draws.
 * <p>
 * Port changes: the network is updated from {@link #preRemoveSideEffects} when the block goes (Create does this in
 * {@code onRemove}, which 26.1.2 calls after the block entity is gone). Not ported: brackets, advancements, the
 * contraption transform.
 */
public class FluidPipeBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

	public FluidPipeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(new StandardPipeFluidTransportBehaviour(this));
		behaviours.add(new BracketedBlockEntityBehaviour(this)); // D7
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null && !level.isClientSide())
			FluidPropagator.propagateChangedPipe(level, pos, state);
	}

	// D7: brackets turn with the contraption
	@Override
	public void transform(BlockEntity be, StructureTransform transform) {
		BracketedBlockEntityBehaviour bracket = getBehaviour(BracketedBlockEntityBehaviour.TYPE);
		if (bracket != null)
			bracket.transformBracket(transform);
	}
	class StandardPipeFluidTransportBehaviour extends FluidTransportBehaviour {

		public StandardPipeFluidTransportBehaviour(SmartBlockEntity be) {
			super(be);
		}

		@Override
		public boolean canHaveFlowToward(BlockState state, Direction direction) {
			return (FluidPipeBlock.isPipe(state) || state.getBlock() instanceof EncasedPipeBlock)
				&& state.getValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(direction));
		}

		@Override
		public AttachmentTypes getRenderedRimAttachment(BlockGetter world, BlockPos pos, BlockState state,
			Direction direction) {
			AttachmentTypes attachment = super.getRenderedRimAttachment(world, pos, state, direction);

			BlockPos offsetPos = pos.relative(direction);
			BlockState otherState = world.getBlockState(offsetPos);

			if (state.getBlock() instanceof EncasedPipeBlock && attachment != AttachmentTypes.DRAIN)
				return AttachmentTypes.NONE;

			if (attachment == AttachmentTypes.RIM) {
				if (!FluidPipeBlock.isPipe(otherState) && !(otherState.getBlock() instanceof EncasedPipeBlock)
					&& !(otherState.getBlock() instanceof GlassFluidPipeBlock)) {
					FluidTransportBehaviour pipeBehaviour =
						BlockEntityBehaviour.get(world, offsetPos, FluidTransportBehaviour.TYPE);
					if (pipeBehaviour != null && pipeBehaviour.canHaveFlowToward(otherState, direction.getOpposite()))
						return AttachmentTypes.DETAILED_CONNECTION;
				}

				if (!FluidPipeBlock.shouldDrawRim(world, pos, state, direction))
					return FluidPropagator.getStraightPipeAxis(state) == direction.getAxis()
						? AttachmentTypes.CONNECTION
						: AttachmentTypes.DETAILED_CONNECTION;
			}

			if (attachment == AttachmentTypes.NONE
				&& state.getValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(direction)))
				return AttachmentTypes.DETAILED_CONNECTION;

			return attachment;
		}

	}

}
