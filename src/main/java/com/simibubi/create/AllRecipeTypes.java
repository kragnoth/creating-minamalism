package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe;
import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe;
import com.simibubi.create.content.kinetics.crusher.CrushingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.kinetics.saw.CuttingRecipe;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Port of the parts of Create's AllRecipeTypes that exist so far. Ids match Create's.
 * 26.1.2: RecipeSerializer is a record of (MapCodec, StreamCodec).
 */
public class AllRecipeTypes {

	public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Create.ID);
	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
		DeferredRegister.create(Registries.RECIPE_SERIALIZER, Create.ID);

	public static final Entry ITEM_APPLICATION =
		new Entry("item_application", () -> ItemApplicationRecipe.serializer(ManualApplicationRecipe::new));
	public static final Entry DEPLOYING =
		new Entry("deploying", () -> ItemApplicationRecipe.serializer(DeployerApplicationRecipe::new));
	public static final Entry PRESSING =
		new Entry("pressing", () -> StandardProcessingRecipe.<PressingRecipe>serializer(PressingRecipe::new));
	public static final Entry CRUSHING =
		new Entry("crushing", () -> StandardProcessingRecipe.<CrushingRecipe>serializer(CrushingRecipe::new));
	public static final Entry MILLING =
		new Entry("milling", () -> StandardProcessingRecipe.<MillingRecipe>serializer(MillingRecipe::new));
	// M2: mechanical saw
	public static final Entry CUTTING =
		new Entry("cutting", () -> StandardProcessingRecipe.<CuttingRecipe>serializer(CuttingRecipe::new));
	public static final Entry SPLASHING =
		new Entry("splashing", () -> StandardProcessingRecipe.<SplashingRecipe>serializer(SplashingRecipe::new));
	public static final Entry HAUNTING =
		new Entry("haunting", () -> StandardProcessingRecipe.<HauntingRecipe>serializer(HauntingRecipe::new));
	public static final Entry BASIN =
		new Entry("basin", () -> StandardProcessingRecipe.<BasinRecipe>serializer(BasinRecipe::new));
	public static final Entry MIXING =
		new Entry("mixing", () -> StandardProcessingRecipe.<MixingRecipe>serializer(MixingRecipe::new));
	public static final Entry COMPACTING =
		new Entry("compacting", () -> StandardProcessingRecipe.<CompactingRecipe>serializer(CompactingRecipe::new));
	public static final Entry FILLING =
		new Entry("filling", () -> StandardProcessingRecipe.<FillingRecipe>serializer(FillingRecipe::new));
	public static final Entry EMPTYING =
		new Entry("emptying", () -> StandardProcessingRecipe.<EmptyingRecipe>serializer(EmptyingRecipe::new));
	public static final Entry SANDPAPER_POLISHING = new Entry("sandpaper_polishing",
		() -> StandardProcessingRecipe.<SandPaperPolishingRecipe>serializer(SandPaperPolishingRecipe::new));
	public static final Entry SEQUENCED_ASSEMBLY = new Entry("sequenced_assembly", () -> SequencedAssemblyRecipe.SERIALIZER);

	public static void register(IEventBus modEventBus) {
		TYPES.register(modEventBus);
		SERIALIZERS.register(modEventBus);
	}

	public static class Entry implements IRecipeTypeInfo {

		private final Identifier id;
		private final DeferredHolder<RecipeType<?>, RecipeType<?>> type;
		private final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> serializer;

		Entry(String name, Supplier<RecipeSerializer<?>> serializerFactory) {
			this.id = Create.asResource(name);
			this.type = TYPES.register(name, () -> RecipeType.simple(id));
			this.serializer = SERIALIZERS.register(name, serializerFactory);
		}

		@Override
		public Identifier getId() {
			return id;
		}

		@Override
		public RecipeSerializer<?> getSerializer() {
			return serializer.get();
		}

		@Override
		public RecipeType<?> getType() {
			return type.get();
		}

		@SuppressWarnings("unchecked")
		public <T extends Recipe<?>> RecipeType<T> type() {
			return (RecipeType<T>) type.get();
		}
	}

}
