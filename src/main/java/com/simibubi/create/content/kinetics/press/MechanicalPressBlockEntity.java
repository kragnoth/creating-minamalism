package com.simibubi.create.content.kinetics.press;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.press.PressingBehaviour.PressingBehaviourSpecifics;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's MechanicalPressBlockEntity: presses loose items on the ground below it and, through its
 * {@link PressingBehaviour} (Create's {@code PressingBehaviourSpecifics}), items a depot (later belts) two blocks below
 * hands it. Create's BasinOperatingBlockEntity parent
 * (compacting in a basin), advancements and the track counter are not ported.
 */
public class MechanicalPressBlockEntity extends KineticBlockEntity implements PressingBehaviourSpecifics {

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

	/** Basin compacting is not ported. */
	@Override
	public boolean tryProcessInBasin(boolean simulate) {
		return false;
	}

	@Override
	public void onPressingCompleted() {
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

}
