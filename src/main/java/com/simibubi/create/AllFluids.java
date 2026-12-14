package com.simibubi.create;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.InteractionInformation;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Port of Create's AllFluids: honey and chocolate (placeable fluids with source / flowing forms, a block and a bucket),
 * their lava interactions (flowing honey + lava = limestone, flowing chocolate + lava = scoria, sources make obsidian)
 * and Create's bucket dispense behaviour.
 * <p>
 * Port changes for 26.1.2: plain {@link DeferredRegister}s instead of Registrate's {@code standardFluid}; textures are
 * a {@code FluidModel} registered in {@code CreateClient.registerFluidModels} (26.1 has no per-type texture getters);
 * Create's custom fog colour / distance for these fluids is not ported (vanilla fog). Not ported yet: the potion and
 * tea virtual fluids.
 */
public class AllFluids {

	public static final DeferredRegister<FluidType> FLUID_TYPES =
		DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Create.ID);
	public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Create.ID);

	public static final Placeable HONEY = new Placeable("honey", 2000, 1400, MapColor.TERRACOTTA_YELLOW);
	public static final Placeable CHOCOLATE = new Placeable("chocolate", 1500, 1400, MapColor.TERRACOTTA_BROWN);

	public static void register(IEventBus modEventBus) {
		FLUID_TYPES.register(modEventBus);
		FLUIDS.register(modEventBus);
	}

	/** Create: AllFluids.registerFluidInteractions (common setup). */
	public static void registerFluidInteractions() {
		FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new InteractionInformation(
			HONEY.type.get(),
			fluidState -> fluidState.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : limestone()));
		FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new InteractionInformation(
			CHOCOLATE.type.get(),
			fluidState -> fluidState.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : scoria()));
	}

	/** Create: what lava turns into where it meets this fluid in pipes / open pipe ends, or null. */
	public static @Nullable BlockState getLavaInteraction(FluidState fluidState) {
		Fluid fluid = fluidState.getType();
		if (fluid.isSame(HONEY.source.get()))
			return limestone();
		if (fluid.isSame(CHOCOLATE.source.get()))
			return scoria();
		return null;
	}

	private static BlockState limestone() {
		return AllPaletteBlocks.get("limestone")
			.get()
			.defaultBlockState();
	}

	private static BlockState scoria() {
		return AllPaletteBlocks.get("scoria")
			.get()
			.defaultBlockState();
	}

	/** Create's bucket dispense behaviour: a dispenser places the fluid and keeps the empty bucket. */
	private static final DispenseItemBehavior DEFAULT = new DefaultDispenseItemBehavior();
	private static final DispenseItemBehavior DISPENSE_FLUID = new DefaultDispenseItemBehavior() {
		@Override
		protected ItemStack execute(BlockSource source, ItemStack stack) {
			DispensibleContainerItem container = (DispensibleContainerItem) stack.getItem();
			BlockPos pos = source.pos()
				.relative(source.state()
					.getValue(DispenserBlock.FACING));
			Level level = source.level();
			if (container.emptyContents(null, level, pos, null, stack))
				return new ItemStack(Items.BUCKET);
			return DEFAULT.dispense(source, stack);
		}
	};

	/** Common setup: Create registers the dispense behaviour on each bucket. */
	public static void registerDispenseBehaviours() {
		DispenserBlock.registerBehavior(HONEY.bucket.get(), DISPENSE_FLUID);
		DispenserBlock.registerBehavior(CHOCOLATE.bucket.get(), DISPENSE_FLUID);
	}

	/**
	 * Create's {@code REGISTRATE.standardFluid(name, ...)}: fluid type, source and flowing fluid, liquid block and bucket,
	 * all named after {@code name} ({@code create:honey}, {@code create:flowing_honey}, {@code create:honey_bucket}).
	 */
	public static final class Placeable {
		public final String name;
		public final DeferredHolder<FluidType, FluidType> type;
		public final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
		public final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
		public final DeferredBlock<LiquidBlock> block;
		public final DeferredItem<BucketItem> bucket;

		Placeable(String name, int viscosity, int density, MapColor mapColor) {
			this.name = name;
			type = FLUID_TYPES.register(name, () -> new FluidType(FluidType.Properties.create()
				.descriptionId("fluid.create." + name)
				.viscosity(viscosity)
				.density(density)
				.sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
				.sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
			Supplier<BaseFlowingFluid.Properties> props = () -> new BaseFlowingFluid.Properties(type::value,
				this::sourceFluid, this::flowingFluid).levelDecreasePerBlock(2)
				.tickRate(25)
				.slopeFindDistance(3)
				.explosionResistance(100f)
				.block(this::liquidBlock)
				.bucket(this::bucketItem);
			source = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(props.get()));
			flowing = FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(props.get()));
			block = AllBlocks.BLOCKS.registerBlock(name, p -> new LiquidBlock(source.get(), p),
				() -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
					.mapColor(mapColor)
					.pushReaction(PushReaction.DESTROY)
					.noLootTable());
			bucket = AllItems.ITEMS.registerItem(name + "_bucket", p -> new BucketItem(source.get(), p),
				() -> new Item.Properties().craftRemainder(Items.BUCKET)
					.stacksTo(1));
		}

		private BaseFlowingFluid.Source sourceFluid() {
			return source.get();
		}

		private BaseFlowingFluid.Flowing flowingFluid() {
			return flowing.get();
		}

		private LiquidBlock liquidBlock() {
			return block.get();
		}

		private BucketItem bucketItem() {
			return bucket.get();
		}
	}
}
