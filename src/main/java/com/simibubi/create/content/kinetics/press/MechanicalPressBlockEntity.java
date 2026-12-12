package com.simibubi.create.content.kinetics.press;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.PressingBehaviour.Mode;
import com.simibubi.create.content.kinetics.press.PressingBehaviour.PressingBehaviourSpecifics;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.SmartInventory;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's MechanicalPressBlockEntity: presses loose items on the ground below it and, through its
 * {@link PressingBehaviour} (Create's {@code PressingBehaviourSpecifics}), items a depot or belt two blocks below
 * hands it. As a {@link BasinOperatingBlockEntity} it also compacts: with a basin two blocks below it runs
 * {@code create:compacting} recipes and, unless disabled in the config, the 2x2 and 3x3 crafting recipes of one
 * item (iron ingots to an iron block).
 * <p>
 * Port changes: advancements and the track counter are not ported; no recipe trie (see
 * {@link BasinOperatingBlockEntity}); no {@code MechanicalCraftingRecipe} check in the static filter (that recipe
 * type is not ported).
 */
public class MechanicalPressBlockEntity extends BasinOperatingBlockEntity implements PressingBehaviourSpecifics {

	private static final Object compressingRecipesKey = new Object();

	public PressingBehaviour pressingBehaviour;

	public MechanicalPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		pressingBehaviour = new PressingBehaviour(this);
		behaviours.add(pressingBehaviour);
	}

	public PressingBehaviour getPressingBehaviour() {
		return pressingBehaviour;
	}

	/** Client-side tick for the head animation (see MechanicalPressBlock#getTicker). */
	public void clientTick() {
		pressingBehaviour.tick();
	}

	@Override
	public boolean tryProcessInWorld(ItemEntity itemEntity, boolean simulate) {
		ItemStack item = itemEntity.getItem();
		Optional<PressingRecipe> recipe = getRecipe(item);
		if (recipe.isEmpty())
			return false;
		if (simulate)
			return true;

		pressingBehaviour.particleItems.add(item.copy());
		if (canProcessInBulk() || item.getCount() == 1) {
			RecipeApplier.applyRecipeOn(itemEntity, recipe.get(), true);
		} else {
			for (ItemStack result : RecipeApplier.applyRecipeOn(level, item.copyWithCount(1), recipe.get(), true)) {
				ItemEntity created =
					new ItemEntity(level, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), result);
				created.setDefaultPickUpDelay();
				created.setDeltaMovement(PressingBehaviour.offsetRandomly(level.getRandom(), .05f));
				level.addFreshEntity(created);
			}
			// Set a new stack rather than shrinking in place so the entity's synced data updates
			ItemStack remaining = item.copy();
			remaining.shrink(1);
			itemEntity.setItem(remaining);
		}
		return true;
	}

	@Override
	public boolean tryProcessOnBelt(TransportedItemStack input, @Nullable List<ItemStack> outputList, boolean simulate) {
		Optional<PressingRecipe> recipe = getRecipe(input.stack);
		if (recipe.isEmpty())
			return false;
		if (simulate)
			return true;
		pressingBehaviour.particleItems.add(input.stack.copy());
		List<ItemStack> outputs = RecipeApplier.applyRecipeOn(level,
			canProcessInBulk() ? input.stack : input.stack.copyWithCount(1), recipe.get(), true);

		if (outputList != null)
			outputList.addAll(outputs);
		return true;
	}

	/** Called by the press head at the bottom of its stroke in basin mode: the basin's recipe happens now. */
	@Override
	public boolean tryProcessInBasin(boolean simulate) {
		applyBasinRecipe();

		Optional<BasinBlockEntity> basin = getBasin();
		if (basin.isPresent()) {
			SmartInventory inputs = basin.get()
				.getInputInventory();
			for (int slot = 0; slot < inputs.getSlots(); slot++) {
				ItemStack stackInSlot = inputs.getStackInSlot(slot);
				if (stackInSlot.isEmpty())
					continue;
				pressingBehaviour.particleItems.add(stackInSlot.copy());
			}
		}

		return true;
	}

	@Override
	public void onPressingCompleted() {
		if (pressingBehaviour.onBasin() && matchBasinRecipe(currentRecipe)
			&& getBasin().filter(BasinBlockEntity::canContinueProcessing)
				.isPresent())
			startProcessingBasin();
		else
			basinChecker.scheduleUpdate();
	}

	@Override
	public float getKineticSpeed() {
		return getSpeed();
	}

	public Optional<PressingRecipe> getRecipe(ItemStack item) {
		Level level = getLevel();
		if (level == null)
			return Optional.empty();
		Optional<PressingRecipe> assemblyRecipe =
			SequencedAssemblyRecipe.getRecipe(level, item, AllRecipeTypes.PRESSING.getType(), PressingRecipe.class);
		if (assemblyRecipe.isPresent())
			return assemblyRecipe;

		SingleRecipeInput input = new SingleRecipeInput(item);
		return CreateRecipeAccess.byType(level, AllRecipeTypes.PRESSING.<PressingRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.findFirst();
	}

	@Override
	public boolean canProcessInBulk() {
		return AllConfigs.bulkPressing();
	}

	@Override
	public int getParticleAmount() {
		return 15;
	}

	/**
	 * Create's MechanicalPressBlockEntity.canCompress: a crafting recipe that is a 2x2 or 3x3 of one ingredient
	 * (and the config allows it). The mixer leaves these to the press.
	 */
	public static boolean canCompress(Recipe<?> recipe) {
		if (!(recipe instanceof CraftingRecipe) || !AllConfigs.ALLOW_SHAPED_SQUARE_IN_PRESS.get())
			return false;
		List<Ingredient> ingredients = BasinRecipe.ingredientsOf(recipe);
		int size = ingredients.size();
		if (size != 4 && size != 9)
			return false;
		Ingredient first = ingredients.get(0);
		for (Ingredient ingredient : ingredients)
			if (!ingredient.equals(first))
				return false;
		return true;
	}

	@Override
	protected boolean matchStaticFilters(RecipeHolder<? extends Recipe<?>> recipe) {
		return (recipe.value() instanceof CraftingRecipe && canCompress(recipe.value())
			&& !shouldIgnoreInAutomation(recipe)) || recipe.value()
				.getType() == AllRecipeTypes.COMPACTING.getType();
	}

	/** Create's AllRecipeTypes.shouldIgnoreInAutomation: recipes whose id ends in "_manual_only". */
	private static boolean shouldIgnoreInAutomation(RecipeHolder<?> recipe) {
		return recipe.id()
			.identifier()
			.getPath()
			.endsWith("_manual_only");
	}

	@Override
	protected Object getRecipeCacheKey() {
		return compressingRecipesKey;
	}

	@Override
	public void startProcessingBasin() {
		if (pressingBehaviour.running && pressingBehaviour.runningTicks <= PressingBehaviour.CYCLE / 2)
			return;
		super.startProcessingBasin();
		pressingBehaviour.start(Mode.BASIN);
	}

	@Override
	protected void onBasinRemoved() {
		pressingBehaviour.particleItems.clear();
		pressingBehaviour.running = false;
		pressingBehaviour.runningTicks = 0;
		sendData();
	}

	@Override
	protected boolean isRunning() {
		return pressingBehaviour.running;
	}

}
