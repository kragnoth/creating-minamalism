package com.simibubi.create.content.logistics.depot;

import java.util.List;
import java.util.Optional;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationInput;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * NOT IN CREATE - addition for this port. Lets a player do by hand what a deployer does
 * to an item on a depot: right-click the depot holding the "applied" item.
 * <p>
 * Recipe lookup follows Create's deployer (DeployerHandler / BeltDeployerCallbacks):
 * <ol>
 * <li>the next deploying step of a sequenced assembly the item is in (or starts) - this
 * is what makes precision mechanisms craftable without a deployer;</li>
 * <li>a plain {@code create:deploying} recipe;</li>
 * <li>a {@code create:item_application} recipe (Create's deployer converts these too).</li>
 * </ol>
 * One item of the depot stack is processed per click. The results replace it; if more of
 * the stack remains they go to the depot's output buffer. The held item is used up unless
 * the recipe says {@code keep_held_item} (tools lose durability instead).
 */
public class DepotManualApplication {

	public static boolean tryApply(Level level, BlockPos pos, DepotBehaviour depot, Player player, InteractionHand hand,
		ItemStack heldItem) {
		TransportedItemStack transported = depot.getHeldItem();
		if (transported == null)
			return false;
		ItemStack target = transported.stack;
		if (target.isEmpty())
			return false;

		ItemStack single = target.copyWithCount(1);
		ItemApplicationInput input = new ItemApplicationInput(single, heldItem);
		Optional<? extends ItemApplicationRecipe> recipe = findRecipe(level, single, input);
		if (recipe.isEmpty())
			return false;

		ItemApplicationRecipe found = recipe.get();
		// Roll the full result list: ManualApplicationRecipe#rollResults leaves out a block
		// result (in the world that becomes the placed block), which would lose it here.
		List<ItemStack> results = found.rollResults(found.getRollableResults(), level.getRandom());

		// As Create's BeltDeployerCallbacks.activate: results get random angles (the visual shuffle when several
		// items come out), the rest of the stack stays held, extras go to the depot's output buffer.
		List<TransportedItemStack> collect = results.stream()
			.filter(stack -> !stack.isEmpty())
			.map(stack -> {
				TransportedItemStack copy = transported.copy();
				boolean centered = BeltHelper.isItemUpright(stack);
				copy.stack = stack;
				copy.locked = false;
				copy.angle = centered ? 180 : Create.RANDOM.nextInt(360);
				return copy;
			})
			.toList();

		TransportedItemStack left = transported.copy();
		left.stack.shrink(1);
		TransportedResult result = left.stack.isEmpty() ? TransportedResult.convertTo(collect)
			: TransportedResult.convertToAndLeaveHeld(collect, left);
		if (collect.isEmpty() && left.stack.isEmpty())
			result = TransportedResult.removeItem();
		depot.transportedHandler.handleProcessingOnItem(transported, result);

		Item appliedItem = heldItem.getItem();
		ManualApplicationRecipe.consumeHeldItem(player, hand, heldItem, found.shouldKeepHeldItem());

		level.playSound(null, pos, SoundEvents.COPPER_BREAK, SoundSource.PLAYERS, .75f, 1.45f);
		if (level instanceof ServerLevel serverLevel)
			serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, appliedItem), pos.getX() + .5,
				pos.getY() + 13 / 16f, pos.getZ() + .5, 6, .15, .05, .15, .05);
		return true;
	}

	private static Optional<? extends ItemApplicationRecipe> findRecipe(Level level, ItemStack single,
		ItemApplicationInput input) {
		Optional<DeployerApplicationRecipe> assembly = SequencedAssemblyRecipe.getRecipe(level, single,
			AllRecipeTypes.DEPLOYING.getType(), DeployerApplicationRecipe.class);
		if (assembly.isPresent() && assembly.get()
			.matches(input, level))
			return assembly;

		Optional<DeployerApplicationRecipe> deploying = CreateRecipeAccess.byType(level,
				AllRecipeTypes.DEPLOYING.<DeployerApplicationRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.findFirst();
		if (deploying.isPresent())
			return deploying;

		return CreateRecipeAccess.byType(level, AllRecipeTypes.ITEM_APPLICATION.<ManualApplicationRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.findFirst();
	}

}
