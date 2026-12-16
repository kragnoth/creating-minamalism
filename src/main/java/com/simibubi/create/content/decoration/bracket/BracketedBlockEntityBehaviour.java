package com.simibubi.create.content.decoration.bracket;

import java.util.Optional;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's {@code BracketedBlockEntityBehaviour}: the bracket (a {@link BracketBlock} state) attached to a
 * shaft, cogwheel or pipe block entity. Saved as {@code Bracket}; {@code Redraw} asks the client to rebuild.
 * <p>
 * Port changes: the bracket drops in {@link #destroy} (Create did this in each block's {@code onRemove});
 * {@link #tryRemoveBracket} is Create's {@code IWrenchableWithBracket.tryRemoveBracket}. Schematic item requirements
 * are not ported (the port has no {@code ItemRequirement}).
 */
public class BracketedBlockEntityBehaviour extends BlockEntityBehaviour {

	public static final BehaviourType<BracketedBlockEntityBehaviour> TYPE = new BehaviourType<>();

	private @Nullable BlockState bracket;
	private boolean reRender;
	private final Predicate<BlockState> pred;

	public BracketedBlockEntityBehaviour(SmartBlockEntity be) {
		this(be, state -> true);
	}

	public BracketedBlockEntityBehaviour(SmartBlockEntity be, Predicate<BlockState> pred) {
		super(be);
		this.pred = pred;
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	public void applyBracket(BlockState state) {
		this.bracket = state;
		reRender = true;
		blockEntity.notifyUpdate();
		Level level = getWorld();
		if (level.isClientSide())
			return;
		blockEntity.getBlockState()
			.updateNeighbourShapes(level, getPos(), 3);
	}

	public void transformBracket(StructureTransform transform) {
		if (bracket != null)
			applyBracket(transform.apply(bracket));
	}

	public @Nullable BlockState removeBracket(boolean inOnReplacedContext) {
		if (bracket == null)
			return null;
		BlockState removed = bracket;
		Level level = getWorld();
		if (!level.isClientSide())
			level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, getPos(), Block.getId(bracket));
		bracket = null;
		reRender = true;
		if (inOnReplacedContext) {
			blockEntity.sendData();
			return removed;
		}
		blockEntity.notifyUpdate();
		if (!level.isClientSide())
			blockEntity.getBlockState()
				.updateNeighbourShapes(level, getPos(), 3);
		return removed;
	}

	/** Create: the shaft / pipe blocks' {@code onRemove} dropped the bracket when the block went away. */
	@Override
	public void destroy() {
		Level level = getWorld();
		if (bracket == null || level == null || level.isClientSide())
			return;
		BlockState removed = bracket;
		bracket = null;
		Block.popResource(level, getPos(), new ItemStack(removed.getBlock()));
	}

	public boolean isBracketPresent() {
		return bracket != null;
	}

	public boolean isBracketValid(BlockState bracketState) {
		return bracketState.getBlock() instanceof BracketBlock;
	}

	public @Nullable BlockState getBracket() {
		return bracket;
	}

	public boolean canHaveBracket() {
		return pred.test(blockEntity.getBlockState());
	}

	@Override
	public void write(ValueOutput output, boolean clientPacket) {
		if (bracket != null && isBracketValid(bracket))
			output.store("Bracket", BlockState.CODEC, bracket);
		if (clientPacket && reRender) {
			output.putBoolean("Redraw", true);
			reRender = false;
		}
		super.write(output, clientPacket);
	}

	@Override
	public void read(ValueInput input, boolean clientPacket) {
		// Create: cleared first, so a sync without the key removes the bracket on the client
		bracket = input.read("Bracket", BlockState.CODEC)
			.filter(this::isBracketValid)
			.orElse(null);
		if (clientPacket && input.getBooleanOr("Redraw", false))
			getWorld().sendBlockUpdated(getPos(), blockEntity.getBlockState(), blockEntity.getBlockState(), 16);
		super.read(input, clientPacket);
	}

	/**
	 * Create's {@code IWrenchableWithBracket.tryRemoveBracket}: a wrench takes the bracket off first (into the
	 * player's inventory unless creative); a fluid pipe then reconnects to its neighbours.
	 */
	public static boolean tryRemoveBracket(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BracketedBlockEntityBehaviour behaviour = BlockEntityBehaviour.get(level, pos, TYPE);
		if (behaviour == null || !behaviour.isBracketPresent())
			return false;
		BlockState removed = behaviour.removeBracket(false);
		if (level.isClientSide() || removed == null)
			return true;

		Player player = context.getPlayer();
		if (player != null && !player.isCreative())
			player.getInventory()
				.placeItemBackInInventory(new ItemStack(removed.getBlock()));

		BlockState state = level.getBlockState(pos);
		if (state.is(AllBlocks.FLUID_PIPE.get())) {
			Direction.Axis axis = FluidPropagator.getStraightPipeAxis(state);
			Direction preferred = axis == null ? Direction.UP : Direction.fromAxisAndDirection(axis,
				Direction.AxisDirection.POSITIVE);
			BlockState updated = AllBlocks.FLUID_PIPE.get()
				.updateBlockState(state, preferred, null, level, pos);
			if (updated != state)
				level.setBlockAndUpdate(pos, updated);
		}
		return true;
	}

	/** Shortcut used by the block / renderer hooks. */
	public static Optional<BracketedBlockEntityBehaviour> of(@Nullable BlockEntity be) {
		return Optional.ofNullable(BlockEntityBehaviour.get(be, TYPE));
	}
}
