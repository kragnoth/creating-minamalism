package com.simibubi.create.content.kinetics.press;

import java.util.List;
import java.util.Optional;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's MechanicalPressBlockEntity: presses loose items on the ground below it
 * and items on a depot two blocks below. Create's BasinOperatingBlockEntity parent
 * (compacting in a basin), advancements and the track counter are not ported.
 */
public class MechanicalPressBlockEntity extends KineticBlockEntity {

	public final PressingBehaviour pressingBehaviour;

	public MechanicalPressBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		pressingBehaviour = new PressingBehaviour(this);
	}

	public PressingBehaviour getPressingBehaviour() {
		return pressingBehaviour;
	}

	@Override
	public void tick() {
		super.tick();
		pressingBehaviour.tick();
	}

	/** Client-side tick for the head animation (see MechanicalPressBlock#getTicker). */
	public void clientTick() {
		pressingBehaviour.tick();
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		super.write(compound, clientPacket);
		pressingBehaviour.write(compound, clientPacket);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		pressingBehaviour.read(compound, clientPacket);
	}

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

	/**
	 * Create's tryProcessOnBelt + BeltPressingCallbacks.whenItemHeld for a depot: unless bulk
	 * pressing is on, one item of the stack is pressed per cycle; the results replace it if
	 * it was the last one, otherwise they go to the depot's output buffer.
	 */
	public boolean tryProcessOnDepot(DepotBlockEntity depot, boolean simulate) {
		ItemStack held = depot.getHeldItem();
		if (held.isEmpty())
			return false;
		Optional<PressingRecipe> recipe = getRecipe(held);
		if (recipe.isEmpty())
			return false;

		boolean bulk = canProcessInBulk() || held.getCount() == 1;
		if (!bulk && !depot.hasRoomFor(recipe.get()
			.getResultItem()))
			return false; // output buffer full: wait until it is emptied
		if (simulate)
			return true;

		pressingBehaviour.particleItems.add(held.copy());
		List<ItemStack> outputs =
			RecipeApplier.applyRecipeOn(level, bulk ? held : held.copyWithCount(1), recipe.get(), true);

		ItemStack remaining = bulk ? ItemStack.EMPTY : held.copyWithCount(held.getCount() - 1);
		depot.setHeldItem(remaining);
		for (ItemStack output : outputs)
			depot.addResult(output);
		depot.sendData();
		sendData();
		return true;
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

	public boolean canProcessInBulk() {
		return AllConfigs.bulkPressing();
	}

	public int getParticleAmount() {
		return 15;
	}

}
