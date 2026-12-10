package com.simibubi.create.content.kinetics.deployer;

import java.util.List;
import java.util.Optional;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Port of Create's ManualApplicationRecipe ("create:item_application"): right-click a
 * block in the world with an item to convert it, e.g. a stripped log + andesite alloy
 * -> andesite casing. Advancements are not ported yet.
 */
public class ManualApplicationRecipe extends ItemApplicationRecipe {

	public ManualApplicationRecipe(ItemApplicationRecipeParams params) {
		super(AllRecipeTypes.ITEM_APPLICATION, params);
	}

	public static void manualApplicationRecipesApplyInWorld(PlayerInteractEvent.RightClickBlock event) {
		Level level = event.getLevel();
		ItemStack heldItem = event.getItemStack();
		BlockPos pos = event.getPos();
		BlockState blockState = level.getBlockState(pos);

		if (heldItem.isEmpty())
			return;
		if (blockState.isAir())
			return;
		if (event.isCanceled())
			return;

		Optional<ManualApplicationRecipe> foundRecipe = CreateRecipeAccess.byType(level, AllRecipeTypes.ITEM_APPLICATION.<ManualApplicationRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(mar -> mar.testBlock(blockState) && mar.getRequiredHeldItem()
				.test(heldItem))
			.findFirst();

		if (foundRecipe.isEmpty())
			return;

		event.setCancellationResult(InteractionResult.SUCCESS);
		event.setCanceled(true);

		if (level.isClientSide())
			return;

		level.playSound(null, pos, SoundEvents.COPPER_BREAK, SoundSource.PLAYERS, 1, 1.45f);
		ManualApplicationRecipe recipe = foundRecipe.get();
		level.destroyBlock(pos, false);

		BlockState transformedBlock = recipe.transformBlock(blockState, level.getRandom());
		level.setBlock(pos, transformedBlock, Block.UPDATE_ALL);
		recipe.rollResults(level.getRandom())
			.forEach(stack -> Block.popResource(level, pos, stack));

		Player player = event.getEntity();
		consumeHeldItem(player, event.getHand(), heldItem, recipe.shouldKeepHeldItem());
	}

	/** Create's held-item handling: damage tools, otherwise use up one (keeping the crafting remainder). */
	public static void consumeHeldItem(Player player, InteractionHand hand, ItemStack heldItem, boolean keepHeldItem) {
		boolean creative = player != null && player.isCreative();
		boolean unbreakable = heldItem.has(DataComponents.UNBREAKABLE);
		if (unbreakable || keepHeldItem || creative)
			return;

		if (heldItem.getMaxDamage() > 0) {
			heldItem.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
			return;
		}
		// 26.1.2: crafting remainders are ItemStackTemplates
		ItemStackTemplate remainder = heldItem.getCraftingRemainder();
		ItemStack leftover = remainder == null ? ItemStack.EMPTY : remainder.create();
		heldItem.shrink(1);
		if (heldItem.isEmpty()) {
			player.setItemInHand(hand, leftover);
		} else if (!leftover.isEmpty() && !player.getInventory()
			.add(leftover)) {
			player.drop(leftover, false);
		}
	}

	public boolean testBlock(BlockState in) {
		return getProcessedItem().test(new ItemStack(in.getBlock()
			.asItem()));
	}

	public BlockState transformBlock(BlockState in, RandomSource randomSource) {
		ProcessingOutput mainOutput = results.get(0);
		ItemStack output = mainOutput.rollOutput(randomSource);
		if (output.getItem() instanceof BlockItem bi)
			return BlockHelper.copyProperties(in, bi.getBlock()
				.defaultBlockState());
		return Blocks.AIR.defaultBlockState();
	}

	@Override
	public List<ItemStack> rollResults(RandomSource randomSource) {
		return rollResults(getRollableResultsExceptBlock(), randomSource);
	}

	public List<ProcessingOutput> getRollableResultsExceptBlock() {
		ProcessingOutput mainOutput = results.get(0);
		if (mainOutput.getStack()
			.getItem() instanceof BlockItem)
			return results.subList(1, results.size());
		return results;
	}

}
