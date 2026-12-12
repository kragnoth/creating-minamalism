package com.simibubi.create.content.processing.burner;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

/**
 * Port of Create's BlazeBurnerBlock: a burner housing a captured blaze, fed fuel by hand. Its {@link HeatLevel}
 * (the {@code blaze} block state) is what heats the basin above it.
 * <p>
 * Port changes for 26.1.2: {@code useItemOn} returns {@code InteractionResult}; {@code getCloneItemStack} /
 * {@code getAnalogOutputSignal} take the new signatures; the fuel container left behind uses
 * {@code Item.getCraftingRemainder} (an {@code ItemStackTemplate}). Not ported (features that do not exist yet):
 * the stock keeper interaction, schematic item requirements and contraption movement behaviour. Like Create, a
 * {@code FakePlayer} (deployer and the like) cannot top regular fuel up past the 500 tick threshold; every real
 * player can. The goggles check goes through {@code AllItems.GOGGLES}.
 */
public class BlazeBurnerBlock extends HorizontalDirectionalBlock implements IBE<BlazeBurnerBlockEntity>, IWrenchable {

	public static final EnumProperty<HeatLevel> HEAT_LEVEL = EnumProperty.create("blaze", HeatLevel.class);

	public static final MapCodec<BlazeBurnerBlock> CODEC = simpleCodec(BlazeBurnerBlock::new);

	public BlazeBurnerBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HEAT_LEVEL, HeatLevel.NONE));
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(HEAT_LEVEL, FACING);
	}

	/** The basin above rechecks its recipe when the heat below it changes (Create). */
	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (level.isClientSide())
			return;
		if (level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin)
			basin.notifyChangeOfContents();
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return getLitOrUnlitStack(state);
	}

	@Override
	public Class<BlazeBurnerBlockEntity> getBlockEntityClass() {
		return BlazeBurnerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BlazeBurnerBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.HEATER.get();
	}

	/** An unlit burner has no block entity (Create). */
	@Override
	public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		if (state.getValue(HEAT_LEVEL) == HeatLevel.NONE)
			return null;
		return IBE.super.newBlockEntity(pos, state);
	}

	/** Ticks on both sides: the client animates the head and spawns particles. */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		if (state.getValue(HEAT_LEVEL) == HeatLevel.NONE)
			return null;
		return (l, p, s, be) -> {
			if (be instanceof BlazeBurnerBlockEntity burner)
				burner.tick();
		};
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		HeatLevel heat = state.getValue(HEAT_LEVEL);

		// Goggles on the blaze
		if (stack.is(AllItems.GOGGLES.get()) && heat != HeatLevel.NONE) {
			BlazeBurnerBlockEntity be = getBlockEntity(level, pos);
			if (be == null || be.goggles)
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			if (!level.isClientSide()) {
				be.goggles = true;
				be.notifyUpdate();
			}
			return InteractionResult.SUCCESS;
		}

		// An empty hand takes them off again
		if (stack.isEmpty() && heat != HeatLevel.NONE) {
			BlazeBurnerBlockEntity be = getBlockEntity(level, pos);
			if (be == null || !be.goggles)
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			if (!level.isClientSide()) {
				be.goggles = false;
				be.notifyUpdate();
			}
			return InteractionResult.SUCCESS;
		}

		if (heat == HeatLevel.NONE) {
			if (stack.getItem() instanceof FlintAndSteelItem) {
				level.playSound(player, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F,
					level.getRandom().nextFloat() * 0.4F + 0.8F);
				if (level.isClientSide())
					return InteractionResult.SUCCESS;
				stack.hurtAndBreak(1, player, hand);
				level.setBlockAndUpdate(pos, AllBlocks.LIT_BLAZE_BURNER.get()
					.defaultBlockState());
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		boolean doNotConsume = player.isCreative();
		boolean forceOverflow = !(player instanceof FakePlayer);
		ItemStack[] leftover = new ItemStack[] {ItemStack.EMPTY};
		boolean success = tryInsert(state, level, pos, stack, doNotConsume, forceOverflow, false, leftover);

		// Port addition (Liquid Burner): a container of fuel fluid empties into the burner's tank. The client
		// claims the click too, so a bucket does not also place its fluid in the world.
		if (!success && holdsFluidFuel(stack)) {
			if (level.isClientSide())
				return InteractionResult.SUCCESS;
			if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, (Direction) null, null))
				return InteractionResult.SUCCESS_SERVER;
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		if (!level.isClientSide() && !doNotConsume && !leftover[0].isEmpty()) {
			if (stack.isEmpty())
				player.setItemInHand(hand, leftover[0]);
			else
				player.getInventory()
					.placeItemBackInInventory(leftover[0]);
		}
		return success ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** Whether an item holds a fluid the burner's tank takes (see {@link BlazeBurnerBlockEntity#getFluidFuel}). */
	private static boolean holdsFluidFuel(ItemStack stack) {
		if (stack.isEmpty())
			return false;
		ItemStack copy = stack.copyWithCount(1);
		ResourceHandler<FluidResource> handler = copy.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forStack(copy));
		if (handler == null)
			return false;
		for (int i = 0; i < handler.size(); i++)
			if (BlazeBurnerBlockEntity.getFluidFuel(handler.getResource(i)) != null)
				return true;
		return false;
	}

	/**
	 * Create's tryInsert, with the returned container (bucket-like fuel remainders) handed back through
	 * {@code leftover[0]} instead of an {@code InteractionResultHolder}.
	 *
	 * @return whether the fuel was accepted
	 */
	public static boolean tryInsert(BlockState state, Level world, BlockPos pos, ItemStack stack,
		boolean doNotConsume, boolean forceOverflow, boolean simulate, ItemStack[] leftover) {
		leftover[0] = ItemStack.EMPTY;
		if (!state.hasBlockEntity())
			return false;
		if (!(world.getBlockEntity(pos) instanceof BlazeBurnerBlockEntity burnerBE))
			return false;

		if (burnerBE.isCreativeFuel(stack)) {
			if (!simulate)
				burnerBE.applyCreativeFuel();
			return true;
		}
		if (!burnerBE.tryUpdateFuel(stack, forceOverflow, simulate))
			return false;

		if (!doNotConsume) {
			ItemStackTemplate remainder = stack.getItem()
				.getCraftingRemainder();
			if (remainder != null)
				leftover[0] = remainder.create();
			if (!world.isClientSide())
				stack.shrink(1);
		}
		return true;
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		ItemStack stack = context.getItemInHand();
		Item item = stack.getItem();
		BlockState defaultState = defaultBlockState();
		if (!(item instanceof BlazeBurnerBlockItem blockItem))
			return defaultState;
		HeatLevel initialHeat = blockItem.hasCapturedBlaze() ? HeatLevel.SMOULDERING : HeatLevel.NONE;
		return defaultState.setValue(HEAT_LEVEL, initialHeat)
			.setValue(FACING, context.getHorizontalDirection()
				.getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return AllShapes.HEATER_BLOCK_SHAPE;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext context) {
		if (context == CollisionContext.empty())
			return AllShapes.HEATER_BLOCK_SPECIAL_COLLISION_SHAPE;
		return getShape(state, level, pos, context);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos,
		net.minecraft.core.Direction direction) {
		return Math.max(0, state.getValue(HEAT_LEVEL)
			.ordinal() - 1);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (random.nextInt(10) != 0)
			return;
		if (!state.getValue(HEAT_LEVEL)
			.isAtLeast(HeatLevel.SMOULDERING))
			return;
		level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.CAMPFIRE_CRACKLE,
			SoundSource.BLOCKS, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false);
	}

	public static HeatLevel getHeatLevelOf(BlockState blockState) {
		return blockState.hasProperty(HEAT_LEVEL) ? blockState.getValue(HEAT_LEVEL) : HeatLevel.NONE;
	}

	public static int getLight(BlockState state) {
		return switch (state.getValue(HEAT_LEVEL)) {
			case NONE -> 0;
			case SMOULDERING -> 8;
			default -> 15;
		};
	}

	/** The item that stands for this burner: the empty one when unlit, the blaze-filled one otherwise. */
	public static ItemStack getLitOrUnlitStack(BlockState state) {
		boolean isLit = state.getValue(HEAT_LEVEL) != HeatLevel.NONE;
		return new ItemStack(isLit ? AllItems.BLAZE_BURNER.get() : AllItems.EMPTY_BLAZE_BURNER.get());
	}

	public enum HeatLevel implements StringRepresentable {
		NONE, SMOULDERING, FADING, KINDLED, SEETHING;

		public static final Codec<HeatLevel> CODEC = StringRepresentable.fromEnum(HeatLevel::values);

		public static HeatLevel byIndex(int index) {
			return values()[index];
		}

		public HeatLevel nextActiveLevel() {
			return byIndex(ordinal() % (values().length - 1) + 1);
		}

		public boolean isAtLeast(HeatLevel heatLevel) {
			return this.ordinal() >= heatLevel.ordinal();
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

}
