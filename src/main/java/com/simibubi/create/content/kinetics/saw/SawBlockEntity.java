package com.simibubi.create.content.kinetics.saw;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javax.annotation.ParametersAreNonnullByDefault;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.base.BlockBreakingKineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.processing.recipe.ProcessingInventory;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.foundation.recipe.RecipeFinder;
import com.simibubi.create.foundation.utility.AbstractBlockBreakQueue;
import com.simibubi.create.infrastructure.config.AllConfigs;

import com.simibubi.create.foundation.lib.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's SawBlockEntity (stationary saw: processing upward-facing, block breaking / tree felling sideways).
 * <p>
 * 26.1.2 / port changes: the inventory is the transfer-API {@link ProcessingInventory} ({@code getStack} /
 * {@code setStack}, inserts through a transaction); NBT became {@code ValueOutput} / {@code ValueInput}
 * ({@code PlayEvent} stored with {@code ItemStack.OPTIONAL_CODEC}); Create's {@code RecipeConditions} are inlined
 * ({@link #matchesType}, {@link #outputOf}, {@link #firstIngredientMatches}) since 26.1.2 recipes have no generic
 * ingredient / result accessors; stonecutting results come from {@code SingleItemRecipe.assemble} (Create's
 * druidcraft woodcutting branch is covered by the same {@code SingleItemRecipe} case and was never selected by
 * {@code getRecipes} anyway). Not ported: packages (no package items yet), advancements, ponder ({@code isVirtual}),
 * the render bounding box (the renderer's {@code getRenderBoundingBox}). The activate sounds are played with Create's
 * {@code playExisting} volume / pitch factors (wood .75 / 1.5, stone .125 / 1.25).
 */
@ParametersAreNonnullByDefault
public class SawBlockEntity extends BlockBreakingKineticBlockEntity implements Clearable {
	private static final Object cuttingRecipesKey = new Object();
	/** Port: second cache key, so toggling allowStonecuttingOnSaw doesn't reuse the other search. */
	private static final Object cuttingOnlyRecipesKey = new Object();

	public ProcessingInventory inventory;
	private int recipeIndex;
	private FilteringBehaviour filtering;

	private ItemStack playEvent;

	public SawBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		inventory = new ProcessingInventory(this::start).withSlotLimit(!AllConfigs.bulkCutting());
		inventory.remainingTime = -1;
		recipeIndex = 0;
		playEvent = ItemStack.EMPTY;
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(
				Capabilities.Item.BLOCK,
				AllBlockEntityTypes.SAW.get(),
				(be, context) -> {
					if (context != Direction.DOWN)
						return be.inventory;
					return null;
				}
		);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		filtering = new FilteringBehaviour(this, new SawFilterSlot()).forRecipes();
		behaviours.add(filtering);
		behaviours.add(new DirectBeltInputBehaviour(this).allowingBeltFunnelsWhen(this::canProcess));
	}

	@Override
	public void write(ValueOutput compound, boolean clientPacket) {
		inventory.serialize(compound.child("Inventory"));
		compound.putInt("RecipeIndex", recipeIndex);
		super.write(compound, clientPacket);

		if (!clientPacket || playEvent.isEmpty())
			return;
		compound.store("PlayEvent", ItemStack.OPTIONAL_CODEC, playEvent);
		playEvent = ItemStack.EMPTY;
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		inventory.deserialize(compound.childOrEmpty("Inventory"));
		recipeIndex = compound.getIntOr("RecipeIndex", 0);
		compound.read("PlayEvent", ItemStack.OPTIONAL_CODEC)
			.ifPresent(stack -> playEvent = stack);
	}

	/** Create's tickAudio (client): particles and the activate sound once an item has been cut. */
	private void tickAudio() {
		if (getSpeed() == 0)
			return;

		if (!playEvent.isEmpty()) {
			boolean isWood = false;
			Item item = playEvent.getItem();
			if (item instanceof BlockItem) {
				Block block = ((BlockItem) item).getBlock();
				isWood = block.getSoundType(block.defaultBlockState(), level, worldPosition, null) == SoundType.WOOD;
			}
			spawnEventParticles(playEvent);
			playEvent = ItemStack.EMPTY;
			if (!isWood)
				level.playLocalSound(worldPosition, AllSoundEvents.SAW_ACTIVATE_STONE.value(), SoundSource.BLOCKS,
					3 * .125f, 1 * 1.25f, true);
			else
				level.playLocalSound(worldPosition, AllSoundEvents.SAW_ACTIVATE_WOOD.value(), SoundSource.BLOCKS,
					3 * .75f, 1 * 1.5f, true);
			return;
		}
	}

	@Override
	public void tick() {
		if (shouldRun() && ticksUntilNextProgress < 0)
			destroyNextTick();
		super.tick();
		if (level.isClientSide())
			tickAudio();

		if (!canProcess())
			return;
		if (getSpeed() == 0)
			return;
		if (inventory.remainingTime == -1) {
			if (!inventory.isEmpty() && !inventory.appliedRecipe)
				start(inventory.getStack(0));
			return;
		}

		float processingSpeed = Mth.clamp(Math.abs(getSpeed()) / 24, 1, 128);
		inventory.remainingTime -= processingSpeed;

		if (inventory.remainingTime > 0)
			spawnParticles(inventory.getStack(0));

		if (inventory.remainingTime < 5 && !inventory.appliedRecipe) {
			if (level.isClientSide())
				return;
			playEvent = inventory.getStack(0);
			applyRecipe();
			inventory.appliedRecipe = true;
			inventory.recipeDuration = 20;
			inventory.remainingTime = 20;
			sendData();
			return;
		}

		Vec3 itemMovement = getItemMovementVec();
		Direction itemMovementFacing = Direction.getApproximateNearest(itemMovement.x, itemMovement.y, itemMovement.z);
		if (inventory.remainingTime > 0)
			return;
		inventory.remainingTime = 0;

		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (stack.isEmpty())
				continue;
			ItemStack tryExportingToBeltFunnel = getBehaviour(DirectBeltInputBehaviour.TYPE)
				.tryExportingToBeltFunnel(stack, itemMovementFacing.getOpposite(), false);
			if (tryExportingToBeltFunnel != null) {
				if (tryExportingToBeltFunnel.getCount() != stack.getCount()) {
					inventory.setStack(slot, tryExportingToBeltFunnel);
					notifyUpdate();
					return;
				}
				if (!tryExportingToBeltFunnel.isEmpty())
					return;
			}
		}

		BlockPos nextPos = worldPosition.offset(BlockPos.containing(itemMovement));
		DirectBeltInputBehaviour behaviour = BlockEntityBehaviour.get(level, nextPos, DirectBeltInputBehaviour.TYPE);
		if (behaviour != null) {
			boolean changed = false;
			if (!behaviour.canInsertFromSide(itemMovementFacing))
				return;
			if (level.isClientSide())
				return;
			for (int slot = 0; slot < inventory.size(); slot++) {
				ItemStack stack = inventory.getStack(slot);
				if (stack.isEmpty())
					continue;
				ItemStack remainder = behaviour.handleInsertion(stack, itemMovementFacing, false);
				if (ItemStack.matches(remainder, stack))
					continue;
				inventory.setStack(slot, remainder);
				changed = true;
			}
			if (changed) {
				setChanged();
				sendData();
			}
			return;
		}

		// Eject Items
		Vec3 outPos = VecHelper.getCenterOf(worldPosition)
			.add(itemMovement.scale(.5f)
				.add(0, .5, 0));
		Vec3 outMotion = itemMovement.scale(.0625)
			.add(0, .125, 0);
		for (int slot = 0; slot < inventory.size(); slot++) {
			ItemStack stack = inventory.getStack(slot);
			if (stack.isEmpty())
				continue;
			ItemEntity entityIn = new ItemEntity(level, outPos.x, outPos.y, outPos.z, stack);
			entityIn.setDeltaMovement(outMotion);
			level.addFreshEntity(entityIn);
		}
		inventory.clear();
		level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		inventory.remainingTime = -1;
		sendData();
	}

	@Override
	public void invalidate() {
		super.invalidate();
		invalidateCapabilities();
	}

	@Override
	public void clearContent() {
		inventory.clear();
		filtering.setFilter(ItemStack.EMPTY);
	}

	@Override
	public void destroy() {
		super.destroy();
		ItemHelper.dropContents(level, worldPosition, inventory);
	}

	protected void spawnEventParticles(ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return;

		ParticleOptions particleData = null;
		if (stack.getItem() instanceof BlockItem)
			particleData = new BlockParticleOption(ParticleTypes.BLOCK, ((BlockItem) stack.getItem()).getBlock()
				.defaultBlockState());
		else
			particleData = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack));

		RandomSource r = level.getRandom();
		Vec3 v = VecHelper.getCenterOf(this.worldPosition)
			.add(0, 5 / 16f, 0);
		for (int i = 0; i < 10; i++) {
			Vec3 m = VecHelper.offsetRandomly(new Vec3(0, 0.25f, 0), r, .125f);
			level.addParticle(particleData, v.x, v.y, v.z, m.x, m.y, m.y);
		}
	}

	protected void spawnParticles(ItemStack stack) {
		if (stack == null || stack.isEmpty())
			return;

		ParticleOptions particleData = null;
		float speed = 1;
		if (stack.getItem() instanceof BlockItem)
			particleData = new BlockParticleOption(ParticleTypes.BLOCK, ((BlockItem) stack.getItem()).getBlock()
				.defaultBlockState());
		else {
			particleData = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack));
			speed = .125f;
		}

		RandomSource r = level.getRandom();
		Vec3 vec = getItemMovementVec();
		Vec3 pos = VecHelper.getCenterOf(this.worldPosition);
		float offset = inventory.recipeDuration != 0 ? (float) (inventory.remainingTime) / inventory.recipeDuration : 0;
		offset /= 2;
		if (inventory.appliedRecipe)
			offset -= .5f;
		level.addParticle(particleData, pos.x() + -vec.x * offset, pos.y() + .45f, pos.z() + -vec.z * offset,
			-vec.x * speed, r.nextFloat() * speed, -vec.z * speed);
	}

	public Vec3 getItemMovementVec() {
		boolean alongX = !getBlockState().getValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE);
		int offset = getSpeed() < 0 ? -1 : 1;
		return new Vec3(offset * (alongX ? 1 : 0), 0, offset * (alongX ? 0 : -1));
	}

	private void applyRecipe() {
		ItemStack input = inventory.getStack(0);
		List<ItemStack> list = new ArrayList<>();

		List<RecipeHolder<? extends Recipe<?>>> recipes = getRecipes();
		if (recipes.isEmpty())
			return;
		if (recipeIndex >= recipes.size())
			recipeIndex = 0;

		Recipe<?> recipe = recipes.get(recipeIndex).value();

		int rolls = input.getCount();
		inventory.clear();

		for (int roll = 0; roll < rolls; roll++) {
			List<ItemStack> results = new LinkedList<>();
			if (recipe instanceof CuttingRecipe)
				results = ((CuttingRecipe) recipe).rollResults(level.getRandom());
			else if (recipe instanceof SingleItemRecipe single)
				results.add(single.assemble(new SingleRecipeInput(input)));

			for (ItemStack stack : results) {
				ItemHelper.addToList(stack, list);
			}
			ItemStackTemplate remainder = input.getCraftingRemainder();
			if (remainder != null)
				ItemHelper.addToList(remainder.create(), list);
		}

		for (int slot = 0; slot < list.size() && slot + 1 < inventory.size(); slot++)
			inventory.setStack(slot + 1, list.get(slot));
	}

	private List<RecipeHolder<? extends Recipe<?>>> getRecipes() {
		Optional<RecipeHolder<CuttingRecipe>> assemblyRecipe = SequencedAssemblyRecipe.getRecipeHolder(level, inventory.getStack(0),
			AllRecipeTypes.CUTTING.getType(), CuttingRecipe.class);
		if (assemblyRecipe.isPresent() && filtering.test(assemblyRecipe.get().value()
			.getResultItem()))
			return ImmutableList.of(assemblyRecipe.get());

		boolean stonecutting = AllConfigs.allowStonecuttingOnSaw();
		Predicate<RecipeHolder<? extends Recipe<?>>> types = r -> matchesType(r, stonecutting);

		ItemStack input = inventory.getStack(0);
		List<RecipeHolder<? extends Recipe<?>>> startedSearch =
			RecipeFinder.get(stonecutting ? cuttingRecipesKey : cuttingOnlyRecipesKey, level, types);
		return startedSearch.stream()
			.filter(r -> firstIngredientMatches(r.value(), input))
			.filter(r -> filtering.test(outputOf(r.value(), input)))
			.filter(r -> !MechanicalMixerBlockEntity.shouldIgnoreInAutomation(r))
			.collect(Collectors.toList());
	}

	/** Create's RecipeConditions.isOfType(CUTTING, allowStonecuttingOnSaw ? STONECUTTING : null). */
	private static boolean matchesType(RecipeHolder<? extends Recipe<?>> holder, boolean stonecutting) {
		RecipeType<?> type = holder.value()
			.getType();
		return type == AllRecipeTypes.CUTTING.getType() || stonecutting && type == RecipeType.STONECUTTING;
	}

	/** Create's RecipeConditions.firstIngredientMatches. */
	private static boolean firstIngredientMatches(Recipe<?> recipe, ItemStack stack) {
		if (recipe instanceof CuttingRecipe cutting)
			return !cutting.getIngredients()
				.isEmpty()
				&& cutting.getIngredients()
					.get(0)
					.test(stack);
		if (recipe instanceof SingleItemRecipe single)
			return single.input()
				.test(stack);
		return false;
	}

	/** The result item Create's RecipeConditions.outputMatchesFilter tests against the filter. */
	private static ItemStack outputOf(Recipe<?> recipe, ItemStack input) {
		if (recipe instanceof CuttingRecipe cutting)
			return cutting.getResultItem();
		if (recipe instanceof SingleItemRecipe single)
			return single.assemble(new SingleRecipeInput(input));
		return ItemStack.EMPTY;
	}

	public void insertItem(ItemEntity entity) {
		if (!canProcess())
			return;
		if (!inventory.isEmpty())
			return;
		if (!entity.isAlive())
			return;
		if (level.isClientSide())
			return;

		inventory.clear();
		ItemStack stack = entity.getItem()
			.copy();
		int inserted;
		try (Transaction transaction = Transaction.openRoot()) {
			inserted = inventory.insert(0, ItemResource.of(stack), stack.getCount(), transaction);
			transaction.commit();
		}
		stack.shrink(inserted);
		if (stack.isEmpty())
			entity.discard();
		else
			entity.setItem(stack);
	}

	public void start(ItemStack inserted) {
		if (!canProcess())
			return;
		if (inventory.isEmpty())
			return;
		if (level.isClientSide())
			return;

		List<RecipeHolder<? extends Recipe<?>>> recipes = getRecipes();
		boolean valid = !recipes.isEmpty();
		int time = 50;

		if (recipes.isEmpty()) {
			inventory.remainingTime = inventory.recipeDuration = 10;
			inventory.appliedRecipe = false;
			sendData();
			return;
		}

		if (valid) {
			recipeIndex++;
			if (recipeIndex >= recipes.size())
				recipeIndex = 0;
		}

		Recipe<?> recipe = recipes.get(recipeIndex).value();
		if (recipe instanceof CuttingRecipe) {
			time = ((CuttingRecipe) recipe).getProcessingDuration();
		}

		inventory.remainingTime = time * Math.max(1, (inserted.getCount() / 5));
		inventory.recipeDuration = inventory.remainingTime;
		inventory.appliedRecipe = false;
		sendData();
	}

	protected boolean canProcess() {
		return getBlockState().getValue(SawBlock.FACING) == Direction.UP;
	}

	// Block Breaker

	@Override
	protected boolean shouldRun() {
		return getBlockState().getValue(SawBlock.FACING)
			.getAxis()
			.isHorizontal();
	}

	@Override
	protected BlockPos getBreakingPos() {
		return getBlockPos().relative(getBlockState().getValue(SawBlock.FACING));
	}

	@Override
	public void onBlockBroken(BlockState stateToBreak) {
		Optional<AbstractBlockBreakQueue> dynamicTree =
			TreeCutter.findDynamicTree(stateToBreak.getBlock(), breakingPos);
		if (dynamicTree.isPresent()) {
			dynamicTree.get()
				.destroyBlocks(level, null, this::dropItemFromCutTree);
			return;
		}

		super.onBlockBroken(stateToBreak);
		TreeCutter.findTree(level, breakingPos, stateToBreak)
			.destroyBlocks(level, null, this::dropItemFromCutTree);
	}

	public void dropItemFromCutTree(BlockPos pos, ItemStack stack) {
		float distance = (float) Math.sqrt(pos.distSqr(breakingPos));
		Vec3 dropPos = VecHelper.getCenterOf(pos);
		ItemEntity entity = new ItemEntity(level, dropPos.x, dropPos.y, dropPos.z, stack);
		entity.setDeltaMovement(Vec3.atLowerCornerOf(breakingPos.subtract(this.worldPosition))
			.scale(distance / 20f));
		level.addFreshEntity(entity);
	}

	@Override
	public boolean canBreak(BlockState stateToBreak, float blockHardness) {
		boolean sawable = isSawable(stateToBreak);
		return super.canBreak(stateToBreak, blockHardness) && sawable;
	}

	public static boolean isSawable(BlockState stateToBreak) {
		if (stateToBreak.is(BlockTags.SAPLINGS))
			return false;
		if (TreeCutter.isLog(stateToBreak) || (stateToBreak.is(BlockTags.LEAVES)))
			return true;
		if (TreeCutter.isRoot(stateToBreak))
			return true;
		Block block = stateToBreak.getBlock();
		if (block instanceof BambooStalkBlock)
			return true;
		if (stateToBreak.is(TreeCutter.SOLID_CROPS))
			return true;
		if (block instanceof CactusBlock)
			return true;
		if (block instanceof SugarCaneBlock)
			return true;
		if (block instanceof KelpPlantBlock)
			return true;
		if (block instanceof KelpBlock)
			return true;
		if (block instanceof ChorusPlantBlock)
			return true;
		if (TreeCutter.canDynamicTreeCutFrom(block))
			return true;
		return false;
	}
}
