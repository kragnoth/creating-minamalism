package com.simibubi.create.compat.jei;

import java.util.List;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.Create;
import com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.kinetics.crusher.CrushingRecipe;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.kinetics.fan.processing.HauntingRecipe;
import com.simibubi.create.content.kinetics.fan.processing.SplashingRecipe;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import com.simibubi.create.content.kinetics.mixer.MixingRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.kinetics.saw.CuttingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Port of the parts of Create's CreateJEI plugin that match ported content. Only loaded
 * when JEI is installed (JEI finds it through the @JeiPlugin annotation).
 * <p>
 * 26.1.2: recipes are server-only, so Create's types are synced to the client (see
 * Create#onDatapackSync) and read here from {@link CreateRecipeAccess}. New machines add
 * their category here as they are ported.
 */
@JeiPlugin
public class CreateJEI implements IModPlugin {

	private static final Identifier ID = Create.asResource("jei_plugin");

	private IRecipeHolderType<PressingRecipe> pressing;
	private IRecipeHolderType<MillingRecipe> milling;
	private IRecipeHolderType<ManualApplicationRecipe> itemApplication;
	private IRecipeHolderType<DeployerApplicationRecipe> deploying;
	private IRecipeHolderType<SequencedAssemblyRecipe> sequencedAssembly;
	private IRecipeHolderType<SplashingRecipe> fanWashing;
	private IRecipeHolderType<HauntingRecipe> fanHaunting;
	private IRecipeHolderType<CrushingRecipe> crushing;
	private IRecipeHolderType<MixingRecipe> mixing;
	private IRecipeHolderType<CompactingRecipe> compacting;
	private IRecipeHolderType<FillingRecipe> filling;
	private IRecipeHolderType<EmptyingRecipe> emptying;
	private IRecipeHolderType<SandPaperPolishingRecipe> polishing;
	private IRecipeHolderType<CuttingRecipe> sawing;

	@Override
	public Identifier getPluginUid() {
		return ID;
	}

	private void createTypes() {
		if (pressing != null)
			return;
		pressing = IRecipeHolderType.create(AllRecipeTypes.PRESSING.<PressingRecipe>type());
		milling = IRecipeHolderType.create(AllRecipeTypes.MILLING.<MillingRecipe>type());
		itemApplication = IRecipeHolderType.create(AllRecipeTypes.ITEM_APPLICATION.<ManualApplicationRecipe>type());
		deploying = IRecipeHolderType.create(AllRecipeTypes.DEPLOYING.<DeployerApplicationRecipe>type());
		sequencedAssembly = IRecipeHolderType.create(AllRecipeTypes.SEQUENCED_ASSEMBLY.<SequencedAssemblyRecipe>type());
		fanWashing = IRecipeHolderType.create(AllRecipeTypes.SPLASHING.<SplashingRecipe>type());
		fanHaunting = IRecipeHolderType.create(AllRecipeTypes.HAUNTING.<HauntingRecipe>type());
		crushing = IRecipeHolderType.create(AllRecipeTypes.CRUSHING.<CrushingRecipe>type());
		mixing = IRecipeHolderType.create(AllRecipeTypes.MIXING.<MixingRecipe>type());
		compacting = IRecipeHolderType.create(AllRecipeTypes.COMPACTING.<CompactingRecipe>type());
		filling = IRecipeHolderType.create(AllRecipeTypes.FILLING.<FillingRecipe>type());
		emptying = IRecipeHolderType.create(AllRecipeTypes.EMPTYING.<EmptyingRecipe>type());
		polishing = IRecipeHolderType.create(AllRecipeTypes.SANDPAPER_POLISHING.<SandPaperPolishingRecipe>type());
		sawing = IRecipeHolderType.create(AllRecipeTypes.CUTTING.<CuttingRecipe>type());
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		createTypes();
		IGuiHelper gui = registration.getJeiHelpers()
			.getGuiHelper();
		registration.addRecipeCategories(
			new ProcessingCategory<>(pressing, Component.translatable("create.recipe.pressing"),
				gui.createDrawableItemLike(AllItems.MECHANICAL_PRESS.get()), 1),
			new ProcessingCategory<>(milling, Component.translatable("create.recipe.milling"),
				gui.createDrawableItemLike(AllItems.MILLSTONE.get()), 1),
			new ItemApplicationCategory<>(itemApplication, Component.translatable("create.recipe.item_application"),
				gui.createDrawableItemLike(AllItems.ANDESITE_CASING.get())),
			new ItemApplicationCategory<>(deploying, Component.translatable("create.recipe.deploying"),
				gui.createDrawableItemLike(AllItems.DEPLOYER.get())),
			new SequencedAssemblyCategory(sequencedAssembly,
				gui.createDrawableItemLike(AllItems.PRECISION_MECHANISM.get())),
			new ProcessingCategory<>(fanWashing, Component.translatable("create.recipe.fan_washing"),
				gui.createDrawableItemLike(net.minecraft.world.item.Items.WATER_BUCKET), 1),
			new ProcessingCategory<>(fanHaunting, Component.translatable("create.recipe.fan_haunting"),
				gui.createDrawableItemLike(net.minecraft.world.item.Items.SOUL_CAMPFIRE), 1),
			new ProcessingCategory<>(crushing, Component.translatable("create.recipe.crushing"),
				gui.createDrawableItemLike(AllItems.CRUSHING_WHEEL.get()), 1, 8),
			new ProcessingCategory<>(mixing, Component.translatable("create.recipe.mixing"),
				gui.createDrawableItemLike(AllItems.MECHANICAL_MIXER.get()), 9, 4),
			new ProcessingCategory<>(compacting, Component.translatable("create.recipe.packing"),
				gui.createDrawableItemLike(AllItems.MECHANICAL_PRESS.get()), 9, 4),
			new ProcessingCategory<>(filling, Component.translatable("create.recipe.spout_filling"),
				gui.createDrawableItemLike(AllItems.SPOUT.get()), 2, 1),
			new ProcessingCategory<>(emptying, Component.translatable("create.recipe.draining"),
				gui.createDrawableItemLike(AllItems.ITEM_DRAIN.get()), 1, 2),
			new ProcessingCategory<>(polishing, Component.translatable("create.recipe.sandpaper_polishing"),
				gui.createDrawableItemLike(AllItems.SAND_PAPER.get()), 1),
			// M2: Create's "sawing" category (icon: saw + oak log there)
			new ProcessingCategory<>(sawing, Component.translatable("create.recipe.sawing"),
				gui.createDrawableItemLike(AllItems.MECHANICAL_SAW.get()), 1));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		createTypes();
		registration.addRecipes(pressing, recipes(AllRecipeTypes.PRESSING.<PressingRecipe>type()));
		registration.addRecipes(milling, recipes(AllRecipeTypes.MILLING.<MillingRecipe>type()));
		registration.addRecipes(itemApplication,
			recipes(AllRecipeTypes.ITEM_APPLICATION.<ManualApplicationRecipe>type()));
		registration.addRecipes(deploying, recipes(AllRecipeTypes.DEPLOYING.<DeployerApplicationRecipe>type()));
		// Create: sand paper polishing also shown as deploying (DeployerApplicationRecipe.convert)
		registration.addRecipes(deploying, recipes(AllRecipeTypes.SANDPAPER_POLISHING.<SandPaperPolishingRecipe>type())
			.stream()
			.map(DeployerApplicationRecipe::convert)
			.toList());
		registration.addRecipes(sequencedAssembly,
			recipes(AllRecipeTypes.SEQUENCED_ASSEMBLY.<SequencedAssemblyRecipe>type()));
		registration.addRecipes(fanWashing, recipes(AllRecipeTypes.SPLASHING.<SplashingRecipe>type()));
		registration.addRecipes(fanHaunting, recipes(AllRecipeTypes.HAUNTING.<HauntingRecipe>type()));
		registration.addRecipes(crushing, recipes(AllRecipeTypes.CRUSHING.<CrushingRecipe>type()));
		registration.addRecipes(mixing, recipes(AllRecipeTypes.MIXING.<MixingRecipe>type()));
		registration.addRecipes(compacting, recipes(AllRecipeTypes.COMPACTING.<CompactingRecipe>type()));
		registration.addRecipes(filling, recipes(AllRecipeTypes.FILLING.<FillingRecipe>type()));
		registration.addRecipes(emptying, recipes(AllRecipeTypes.EMPTYING.<EmptyingRecipe>type()));
		registration.addRecipes(polishing,
			recipes(AllRecipeTypes.SANDPAPER_POLISHING.<SandPaperPolishingRecipe>type()));
		registration.addRecipes(sawing, recipes(AllRecipeTypes.CUTTING.<CuttingRecipe>type()));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		createTypes();
		registration.addCraftingStation(pressing, AllItems.MECHANICAL_PRESS.get(), AllItems.DEPOT.get());
		registration.addCraftingStation(milling, AllItems.MILLSTONE.get(), AllItems.CRUSHING_WHEEL.get());
		registration.addCraftingStation(crushing, AllItems.CRUSHING_WHEEL.get());
		registration.addCraftingStation(mixing, AllItems.MECHANICAL_MIXER.get(), AllItems.BASIN.get());
		registration.addCraftingStation(compacting, AllItems.MECHANICAL_PRESS.get(), AllItems.BASIN.get());
		registration.addCraftingStation(filling, AllItems.SPOUT.get());
		registration.addCraftingStation(emptying, AllItems.ITEM_DRAIN.get());
		registration.addCraftingStation(polishing, AllItems.SAND_PAPER.get(), AllItems.RED_SAND_PAPER.get());
		// M2: Create's "block_cutting" category (stonecutting via saw) is the vanilla stonecutting category here
		registration.addCraftingStation(sawing, AllItems.MECHANICAL_SAW.get());
		registration.addCraftingStation(RecipeTypes.STONECUTTING, AllItems.MECHANICAL_SAW.get());
		// Fan processing: Create has its own "Bulk Smoking / Blasting" categories; here the fan joins vanilla's
		registration.addCraftingStation(fanWashing, AllItems.ENCASED_FAN.get());
		registration.addCraftingStation(fanHaunting, AllItems.ENCASED_FAN.get());
		registration.addCraftingStation(RecipeTypes.SMOKING, AllItems.ENCASED_FAN.get());
		registration.addCraftingStation(RecipeTypes.BLASTING, AllItems.ENCASED_FAN.get());
		registration.addCraftingStation(RecipeTypes.SMELTING, AllItems.ENCASED_FAN.get());
		// Deployer as in Create; the depot stays a catalyst (manual depot application is a port addition)
		registration.addCraftingStation(itemApplication, AllItems.DEPLOYER.get(), AllItems.DEPOT.get());
		registration.addCraftingStation(deploying, AllItems.DEPLOYER.get(), AllItems.DEPOT.get());
		registration.addCraftingStation(sequencedAssembly, AllItems.DEPLOYER.get(), AllItems.DEPOT.get(),
			AllItems.MECHANICAL_PRESS.get());
	}

	private static <I extends RecipeInput, R extends Recipe<I>> List<RecipeHolder<R>> recipes(RecipeType<R> type) {
		return List.copyOf(CreateRecipeAccess.clientByType(type));
	}

}
