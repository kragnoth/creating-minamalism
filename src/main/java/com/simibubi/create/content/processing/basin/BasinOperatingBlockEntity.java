package com.simibubi.create.content.processing.basin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.simple.DeferralBehaviour;
import com.simibubi.create.foundation.recipe.RecipeFinder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's BasinOperatingBlockEntity: a kinetic machine working the basin two blocks below it (mixer, and the
 * press when compacting). When the basin's contents change it looks for the first matching recipe (most ingredients
 * first), starts its own animation, and applies the recipe when that animation says so.
 * <p>
 * Port changes: no recipe trie (Create's fast lookup); candidates come from {@link RecipeFinder}, the server's
 * recipes passing {@link #matchStaticFilters}, cached per machine kind. No advancements.
 */
public abstract class BasinOperatingBlockEntity extends KineticBlockEntity {

	public DeferralBehaviour basinChecker;
	public boolean basinRemoved;
	protected @Nullable Recipe<?> currentRecipe;

	public BasinOperatingBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
		super(typeIn, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		basinChecker = new DeferralBehaviour(this, this::updateBasin);
		behaviours.add(basinChecker);
	}

	@Override
	public void onSpeedChanged(float prevSpeed) {
		super.onSpeedChanged(prevSpeed);
		if (getSpeed() == 0)
			basinRemoved = true;
		basinRemoved = false;
		basinChecker.scheduleUpdate();
	}

	@Override
	public void tick() {
		if (basinRemoved) {
			basinRemoved = false;
			onBasinRemoved();
			sendData();
			return;
		}

		super.tick();
	}

	protected boolean updateBasin() {
		if (!isSpeedRequirementFulfilled())
			return true;
		if (getSpeed() == 0)
			return true;
		if (isRunning())
			return true;
		if (level == null || level.isClientSide())
			return true;
		Optional<BasinBlockEntity> basin = getBasin();
		if (basin.filter(BasinBlockEntity::canContinueProcessing)
			.isEmpty())
			return true;

		List<Recipe<?>> recipes = getMatchingRecipes();
		if (recipes.isEmpty())
			return true;
		currentRecipe = recipes.get(0);
		startProcessingBasin();
		sendData();
		return true;
	}

	protected abstract boolean isRunning();

	public void startProcessingBasin() {
	}

	public boolean continueWithPreviousRecipe() {
		return true;
	}

	protected boolean matchBasinRecipe(@Nullable Recipe<?> recipe) {
		if (recipe == null)
			return false;
		Optional<BasinBlockEntity> basin = getBasin();
		return basin.isPresent() && BasinRecipe.match(basin.get(), recipe);
	}

	protected void applyBasinRecipe() {
		if (currentRecipe == null)
			return;

		Optional<BasinBlockEntity> optionalBasin = getBasin();
		if (optionalBasin.isEmpty())
			return;
		BasinBlockEntity basin = optionalBasin.get();
		boolean wasEmpty = basin.canContinueProcessing();
		if (!BasinRecipe.apply(basin, currentRecipe))
			return;
		basin.inputTank.sendDataImmediately();

		// Continue mixing
		if (wasEmpty && matchBasinRecipe(currentRecipe)) {
			continueWithPreviousRecipe();
			sendData();
		}

		basin.notifyChangeOfContents();
	}

	protected List<Recipe<?>> getMatchingRecipes() {
		Optional<BasinBlockEntity> optionalBasin = getBasin();
		if (optionalBasin.isEmpty() || optionalBasin.get()
			.isEmpty())
			return new ArrayList<>();

		List<Recipe<?>> list = new ArrayList<>();
		for (RecipeHolder<? extends Recipe<?>> holder : RecipeFinder.get(getRecipeCacheKey(), level,
			this::matchStaticFilters))
			if (matchBasinRecipe(holder.value()))
				list.add(holder.value());

		list.sort((r1, r2) -> BasinRecipe.ingredientsOf(r2)
			.size()
			- BasinRecipe.ingredientsOf(r1)
				.size());
		return list;
	}

	protected abstract void onBasinRemoved();

	protected Optional<BasinBlockEntity> getBasin() {
		if (level == null)
			return Optional.empty();
		if (level.getBlockEntity(worldPosition.below(2)) instanceof BasinBlockEntity basin)
			return Optional.of(basin);
		return Optional.empty();
	}

	protected abstract boolean matchStaticFilters(RecipeHolder<? extends Recipe<?>> recipe);

	protected abstract Object getRecipeCacheKey();

}
