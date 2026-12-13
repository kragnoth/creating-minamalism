package com.simibubi.create.content.fluids.tank;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.fluids.transfer.GenericItemFilling;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

/**
 * Port of Create's FluidTankBlock: tank blocks with {@code top} / {@code bottom} / {@code shape} (window) states set
 * by the multiblock; the wrench toggles windows; light from bright fluids; comparator output is the fill level.
 * As in Create, buckets and other fluid items only fill / empty a (non-creative) tank in creative mode; in survival
 * tanks are filled through pipes.
 * <p>
 * 26.1.2: {@code useItemOn} returns {@code InteractionResult}; the multiblock is split when the block entity is removed
 * ({@link FluidTankBlockEntity#preRemoveSideEffects}) instead of in {@code onRemove}; the boiler's heat check below the
 * tank uses the new {@code updateShape} signature. Not ported: the creative tank, the placement advancement.
 */
public class FluidTankBlock extends Block implements IWrenchable, IBE<FluidTankBlockEntity> {

	public static final BooleanProperty TOP = BooleanProperty.create("top");
	public static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
	public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);

	public static final MapCodec<FluidTankBlock> CODEC = simpleCodec(FluidTankBlock::regular);

	private final boolean creative;

	public static FluidTankBlock regular(Properties properties) {
		return new FluidTankBlock(properties, false);
	}

	protected FluidTankBlock(Properties properties, boolean creative) {
		super(properties);
		this.creative = creative;
		registerDefaultState(defaultBlockState().setValue(TOP, true)
			.setValue(BOTTOM, true)
			.setValue(SHAPE, Shape.WINDOW));
	}

	@Override
	protected MapCodec<? extends FluidTankBlock> codec() {
		return CODEC;
	}

	public static boolean isTank(BlockState state) {
		return state.getBlock() instanceof FluidTankBlock;
	}

	@Override
	protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean moved) {
		if (oldState.getBlock() == state.getBlock())
			return;
		if (moved)
			return;
		FluidTankBlockEntity be = getBlockEntity(world, pos);
		if (be != null)
			be.updateConnectivity();
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(TOP, BOTTOM, SHAPE);
	}

	@Override
	public int getLightEmission(BlockState state, BlockGetter world, BlockPos pos) {
		FluidTankBlockEntity tankAt = ConnectivityHandler.partAt(getBlockEntityType(), world, pos);
		if (tankAt == null || !tankAt.hasLevel())
			return 0;
		FluidTankBlockEntity controllerBE = tankAt.getControllerBE();
		if (controllerBE == null || !controllerBE.window)
			return 0;
		return tankAt.luminosity;
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		FluidTankBlockEntity be = getBlockEntity(context.getLevel(), context.getClickedPos());
		if (be != null)
			be.toggleWindows();
		return InteractionResult.SUCCESS;
	}

	static final VoxelShape CAMPFIRE_SMOKE_CLIP = Block.box(0, 4, 0, 16, 16, 16);

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext context) {
		if (context == CollisionContext.empty())
			return CAMPFIRE_SMOKE_CLIP;
		return state.getShape(level, pos);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (direction == Direction.DOWN && neighbourState.getBlock() != this) {
			FluidTankBlockEntity be = getBlockEntity(level, pos);
			if (be != null)
				be.updateBoilerTemperature();
		}
		return state;
	}

	@Override
	protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter reader, BlockPos pos) {
		return Shapes.block();
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		boolean onClient = level.isClientSide();

		if (stack.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (!player.isCreative() && !creative)
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		FluidExchange exchange = null;
		FluidTankBlockEntity be = ConnectivityHandler.partAt(getBlockEntityType(), level, pos);
		if (be == null)
			return InteractionResult.FAIL;

		ResourceHandler<FluidResource> tankCapability =
			level.getCapability(Capabilities.Fluid.BLOCK, be.getBlockPos(), null);
		if (tankCapability == null)
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		FluidStack prevFluidInTank = fluidIn(tankCapability);

		if (FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be))
			exchange = FluidExchange.ITEM_TO_TANK;
		else if (FluidHelper.tryFillItemFromBE(level, player, hand, stack, be))
			exchange = FluidExchange.TANK_TO_ITEM;

		if (exchange == null) {
			if (GenericItemEmptying.canItemBeEmptied(level, stack) || GenericItemFilling.canItemBeFilled(level, stack))
				return InteractionResult.SUCCESS;
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		SoundEvent soundevent = null;
		BlockState fluidState = null;
		FluidStack fluidInTank = fluidIn(tankCapability);

		if (exchange == FluidExchange.ITEM_TO_TANK) {
			Fluid fluid = fluidInTank.getFluid();
			fluidState = fluid.defaultFluidState()
				.createLegacyBlock();
			soundevent = FluidHelper.getEmptySound(fluidInTank);
		}

		if (exchange == FluidExchange.TANK_TO_ITEM) {
			Fluid fluid = prevFluidInTank.getFluid();
			fluidState = fluid.defaultFluidState()
				.createLegacyBlock();
			soundevent = FluidHelper.getFillSound(prevFluidInTank);
		}

		if (soundevent != null && !onClient) {
			float pitch = Mth
				.clamp(1 - (1f * fluidInTank.getAmount() / (FluidTankBlockEntity.getCapacityMultiplier() * 16)), 0, 1);
			pitch /= 1.5f;
			pitch += .5f;
			pitch += (level.getRandom()
				.nextFloat() - .5f) / 4f;
			level.playSound(null, pos, soundevent, SoundSource.BLOCKS, .5f, pitch);
		}

		if (!FluidStack.isSameFluidSameComponents(fluidInTank, prevFluidInTank)
			|| fluidInTank.getAmount() != prevFluidInTank.getAmount()) {
			FluidTankBlockEntity controllerBE = be.getControllerBE();
			if (controllerBE != null) {
				if (fluidState != null && onClient) {
					BlockParticleOption blockParticleData = new BlockParticleOption(ParticleTypes.BLOCK, fluidState);
					int capacity = tankCapability.getCapacityAsInt(0, FluidResource.of(fluidInTank));
					float fluidLevel = capacity == 0 ? 0 : (float) fluidInTank.getAmount() / capacity;

					boolean reversed = fluidInTank.getFluid()
						.getFluidType()
						.isLighterThanAir();
					if (reversed)
						fluidLevel = 1 - fluidLevel;

					Vec3 vec = hitResult.getLocation();
					vec = new Vec3(vec.x, controllerBE.getBlockPos()
						.getY() + fluidLevel * (controllerBE.height - .5f) + .25f, vec.z);
					Vec3 motion = player.position()
						.subtract(vec)
						.scale(1 / 20f);
					vec = vec.add(motion);
					level.addParticle(blockParticleData, vec.x, vec.y, vec.z, motion.x, motion.y, motion.z);
					return InteractionResult.SUCCESS;
				}

				controllerBE.sendDataImmediately();
				controllerBE.setChanged();
			}
		}

		return InteractionResult.SUCCESS;
	}

	private static FluidStack fluidIn(ResourceHandler<FluidResource> handler) {
		if (handler.size() == 0)
			return FluidStack.EMPTY;
		return handler.getResource(0)
			.toStack(handler.getAmountAsInt(0));
	}

	/** Ticks on both sides: the client animates the fill level. */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return (l, p, s, be) -> {
			if (be instanceof FluidTankBlockEntity tank)
				tank.tick();
		};
	}

	@Override
	public Class<FluidTankBlockEntity> getBlockEntityClass() {
		return FluidTankBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FluidTankBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.FLUID_TANK.get();
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		if (mirror == Mirror.NONE)
			return state;
		boolean x = mirror == Mirror.FRONT_BACK;
		return switch (state.getValue(SHAPE)) {
			case WINDOW_NE -> state.setValue(SHAPE, x ? Shape.WINDOW_NW : Shape.WINDOW_SE);
			case WINDOW_NW -> state.setValue(SHAPE, x ? Shape.WINDOW_NE : Shape.WINDOW_SW);
			case WINDOW_SE -> state.setValue(SHAPE, x ? Shape.WINDOW_SW : Shape.WINDOW_NE);
			case WINDOW_SW -> state.setValue(SHAPE, x ? Shape.WINDOW_SE : Shape.WINDOW_NW);
			default -> state;
		};
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		for (int i = 0; i < rotation.ordinal(); i++)
			state = rotateOnce(state);
		return state;
	}

	private BlockState rotateOnce(BlockState state) {
		return switch (state.getValue(SHAPE)) {
			case WINDOW_NE -> state.setValue(SHAPE, Shape.WINDOW_SE);
			case WINDOW_NW -> state.setValue(SHAPE, Shape.WINDOW_NE);
			case WINDOW_SE -> state.setValue(SHAPE, Shape.WINDOW_SW);
			case WINDOW_SW -> state.setValue(SHAPE, Shape.WINDOW_NW);
			default -> state;
		};
	}

	public enum Shape implements StringRepresentable {
		PLAIN, WINDOW, WINDOW_NW, WINDOW_SW, WINDOW_NE, WINDOW_SE;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	private enum FluidExchange {
		ITEM_TO_TANK, TANK_TO_ITEM
	}

	// Tanks are less noisy when placed in batch
	public static final SoundType SILENCED_METAL = new SoundType(0.1F, 1.5F, SoundEvents.METAL_BREAK,
		SoundEvents.METAL_STEP, SoundEvents.METAL_PLACE, SoundEvents.METAL_HIT, SoundEvents.METAL_FALL);

	@Override
	public SoundType getSoundType(BlockState state, LevelReader world, BlockPos pos, @Nullable Entity entity) {
		SoundType soundType = super.getSoundType(state, world, pos, entity);
		if (entity != null && entity.getPersistentData()
			.contains("SilenceTankSound"))
			return SILENCED_METAL;
		return soundType;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState blockState, Level worldIn, BlockPos pos,
		net.minecraft.core.Direction direction) {
		FluidTankBlockEntity be = getBlockEntity(worldIn, pos);
		if (be == null)
			return 0;
		FluidTankBlockEntity controllerBE = be.getControllerBE();
		return controllerBE == null ? 0 : ComparatorUtil.fractionToRedstoneLevel(controllerBE.getFillState());
	}

	public static void updateBoilerState(BlockState pState, Level pLevel, BlockPos tankPos) {
		BlockState tankState = pLevel.getBlockState(tankPos);
		if (!(tankState.getBlock() instanceof FluidTankBlock tank))
			return;
		FluidTankBlockEntity tankBE = tank.getBlockEntity(pLevel, tankPos);
		if (tankBE == null)
			return;
		FluidTankBlockEntity controllerBE = tankBE.getControllerBE();
		if (controllerBE == null)
			return;
		controllerBE.updateBoilerState();
	}

}
