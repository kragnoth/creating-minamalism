package com.simibubi.create.content.kinetics.deployer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.tuple.Pair;
import org.jspecify.annotations.Nullable;

import com.google.common.collect.HashMultimap;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.Create;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItem;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity.Mode;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.extensions.IBaseRailBlockExtension;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
/**
 * Port of Create's DeployerHandler: what the deployer's fake player does with its held item (use / punch on
 * entities and blocks, block breaking progress, harvesting).
 * <p>
 * 26.1.2 / port changes:
 * <ul>
 * <li>No mixins in the port: Create's {@code BlockMixin} (block drops popped during {@link #safeOnUse} go to the
 * deployer) is an {@link EntityJoinLevelEvent} listener here that takes item entities joining at a captured
 * position.</li>
 * <li>Create's {@code ItemUseWorld} (a wrapped level with bedrock walls so bucket / sand paper rays only reach the
 * target block) needs a level wrapper the port doesn't have; the same limit is a transient
 * {@code block_interaction_range} modifier that ends the item's ray inside the target block.</li>
 * <li>{@code Entity.interact} takes the hit location (the entity's centre here); {@code Item.use} returns
 * {@code InteractionResult} (held item from {@code Success.heldItemTransformedTo}, as ServerPlayerGameMode);
 * food comes from the {@code FOOD} component; {@code onDestroyedByPlayer} takes the tool stack.</li>
 * <li>Minecart contraption assemblers and train tracks are not ported (their checks are gone; rails still set
 * {@code placedTracks}). Contraption entities are never targeted, as in Create (C2d).</li>
 * <li>Create's {@code AllItemTags.DEPLOYABLE_DRINK} is {@link #DEPLOYABLE_DRINK} (no item tag registry in the
 * port).</li>
 * </ul>
 */
@EventBusSubscriber(modid = Create.ID)
public class DeployerHandler {

	/** Create: AllItemTags.DEPLOYABLE_DRINK ({@code #create:deployable_drink}). */
	public static final TagKey<Item> DEPLOYABLE_DRINK = TagKey.create(Registries.ITEM, Create.asResource("deployable_drink"));

	private static final Map<BlockPos, List<ItemEntity>> CAPTURED_BLOCK_DROPS = new HashMap<>();
	public static final Map<BlockPos, List<ItemEntity>> CAPTURED_BLOCK_DROPS_VIEW =
		Collections.unmodifiableMap(CAPTURED_BLOCK_DROPS);

	private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE;

	/** Create's BlockMixin: block drops spawned while a deployer uses that block are collected instead. */
	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public static void captureBlockDrops(EntityJoinLevelEvent event) {
		if (CAPTURED_BLOCK_DROPS.isEmpty() || event.loadedFromDisk() || event.getLevel()
			.isClientSide())
			return;
		if (!(event.getEntity() instanceof ItemEntity itemEntity))
			return;
		List<ItemEntity> list = CAPTURED_BLOCK_DROPS.get(itemEntity.blockPosition());
		if (list == null)
			return;
		list.add(itemEntity);
		event.setCanceled(true);
	}

	static boolean shouldActivate(ItemStack held, Level world, BlockPos targetPos, @Nullable Direction facing) {
		if (held.getItem() instanceof BlockItem)
			if (world.getBlockState(targetPos)
				.getBlock() == ((BlockItem) held.getItem()).getBlock())
				return false;

		if (held.getItem() instanceof BucketItem bucketItem) {
			Fluid fluid = bucketItem.getContent();
			if (fluid != Fluids.EMPTY && world.getFluidState(targetPos)
				.getType() == fluid)
				return false;
		}

		if (!held.isEmpty() && facing == Direction.DOWN
			&& BlockEntityBehaviour.get(world, targetPos, TransportedItemStackHandlerBehaviour.TYPE) != null)
			return false;

		return true;
	}

	static void activate(DeployerFakePlayer player, Vec3 vec, BlockPos clickedPos, Vec3 extensionVector, Mode mode) {
		HashMultimap<Holder<Attribute>, AttributeModifier> attributeModifiers = HashMultimap.create();
		ItemStack mainHandItem = player.getMainHandItem();
		mainHandItem.getAttributeModifiers()
			.modifiers()
			.forEach(e -> attributeModifiers.put(e.attribute(), e.modifier()));
		EnchantmentHelper.forEachModifier(mainHandItem, EquipmentSlot.MAINHAND, attributeModifiers::put);

		player.getAttributes()
			.addTransientAttributeModifiers(attributeModifiers);
		activateInner(player, vec, clickedPos, extensionVector, mode);
		player.getAttributes()
			.removeAttributeModifiers(attributeModifiers);
	}

	private static void activateInner(DeployerFakePlayer player, Vec3 vec, BlockPos clickedPos, Vec3 extensionVector,
		Mode mode) {

		Vec3 rayOrigin = vec.add(extensionVector.scale(3 / 2f + 1 / 64f));
		Vec3 rayTarget = vec.add(extensionVector.scale(5 / 2f - 1 / 64f));
		player.setPos(rayOrigin.x, rayOrigin.y, rayOrigin.z);
		BlockPos pos = BlockPos.containing(vec);
		ItemStack stack = player.getMainHandItem();
		Item item = stack.getItem();

		// Check for entities
		final ServerLevel level = player.level();
		List<Entity> entities = level.getEntitiesOfClass(Entity.class, new AABB(clickedPos))
			.stream()
			.filter(e -> !(e instanceof AbstractContraptionEntity)) // C2d
			.toList();
		InteractionHand hand = InteractionHand.MAIN_HAND;
		if (!entities.isEmpty()) {
			Entity entity = entities.get(level.getRandom()
				.nextInt(entities.size()));
			List<ItemEntity> capturedDrops = new ArrayList<>();
			boolean success = false;
			entity.captureDrops(capturedDrops);

			// Use on entity
			if (mode == Mode.USE) {
				InteractionResult cancelResult = CommonHooks.onInteractEntity(player, entity, hand);
				if (cancelResult == InteractionResult.FAIL) {
					entity.captureDrops(null);
					return;
				}
				if (cancelResult == null) {
					Vec3 location = entity.getBoundingBox()
						.getCenter()
						.subtract(entity.position());
					if (entity.interact(player, hand, location)
						.consumesAction()) {
						if (entity instanceof AbstractVillager villager) {
							if (villager.getTradingPlayer() instanceof DeployerFakePlayer)
								villager.setTradingPlayer(null);
						}
						success = true;
					} else if (entity instanceof LivingEntity livingEntity
						&& stack.interactLivingEntity(player, livingEntity, hand)
							.consumesAction())
						success = true;
				}
				if (!success && entity instanceof Player playerEntity) {
					FoodProperties foodProperties = stack.get(DataComponents.FOOD);
					if (foodProperties != null && playerEntity.canEat(foodProperties.canAlwaysEat())) {
						ItemStack copy = stack.copy();
						player.setItemInHand(hand, stack.finishUsingItem(level, playerEntity));
						player.spawnedItemEffects = copy;
						success = true;
					}
					if (stack.is(DEPLOYABLE_DRINK)) {
						player.spawnedItemEffects = stack.copy();
						player.setItemInHand(hand, stack.finishUsingItem(level, playerEntity));
						success = true;
					}
				}
			}

			// Punch entity
			if (mode == Mode.PUNCH) {
				player.resetAttackStrengthTicker();
				player.attack(entity);
				success = true;
			}

			entity.captureDrops(null);
			capturedDrops.forEach(e -> player.getInventory()
				.placeItemBackInInventory(e.getItem()));
			if (success)
				return;
		}

		// Shoot ray
		ClipContext rayTraceContext =
			new ClipContext(rayOrigin, rayTarget, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
		BlockHitResult result = level.clip(rayTraceContext);
		if (!result.getBlockPos()
			.equals(clickedPos))
			result = new BlockHitResult(result.getLocation(), result.getDirection(), clickedPos, result.isInside());
		BlockState clickedState = level.getBlockState(clickedPos);
		Direction face = result.getDirection();
		if (face == null)
			face = Direction.getApproximateNearest(extensionVector.x, extensionVector.y, extensionVector.z)
				.getOpposite();

		// Left click
		if (mode == Mode.PUNCH) {
			if (!level.mayInteract(player, clickedPos))
				return;
			if (clickedState.getShape(level, clickedPos)
				.isEmpty()) {
				player.blockBreakingProgress = null;
				return;
			}
			LeftClickBlock event = CommonHooks.onLeftClickBlock(player, clickedPos, face,
				ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
			if (event.isCanceled())
				return;
			if (BlockHelper.extinguishFire(level, player, clickedPos, face))
				return;
			if (event.getUseBlock() != TriState.FALSE)
				clickedState.attack(level, clickedPos, player);
			if (stack.isEmpty())
				return;

			float progress = clickedState.getDestroyProgress(player, level, clickedPos) * 16;
			float before = 0;
			Pair<BlockPos, Float> blockBreakingProgress = player.blockBreakingProgress;
			if (blockBreakingProgress != null)
				before = blockBreakingProgress.getValue();
			progress += before;
			level.playSound(null, clickedPos, clickedState.getSoundType()
				.getHitSound(), SoundSource.NEUTRAL, .25f, 1);

			if (progress >= 1) {
				tryHarvestBlock(player, player.gameMode, clickedPos);
				level.destroyBlockProgress(player.getId(), clickedPos, -1);
				player.blockBreakingProgress = null;
				return;
			}
			if (progress <= 0) {
				player.blockBreakingProgress = null;
				return;
			}

			if ((int) (before * 10) != (int) (progress * 10))
				level.destroyBlockProgress(player.getId(), clickedPos, (int) (progress * 10));
			player.blockBreakingProgress = Pair.of(clickedPos, progress);
			return;
		}

		// Right click
		UseOnContext itemusecontext = new UseOnContext(player, hand, result);
		TriState useBlock = TriState.DEFAULT;
		TriState useItem = TriState.DEFAULT;
		if (!clickedState.getShape(level, clickedPos)
			.isEmpty()) {
			RightClickBlock event = CommonHooks.onRightClickBlock(player, hand, clickedPos, result);
			useBlock = event.getUseBlock();
			useItem = event.getUseItem();
		}

		// Item has custom active use
		if (useItem != TriState.FALSE) {
			InteractionResult actionresult = stack.onItemUseFirst(itemusecontext);
			if (actionresult != InteractionResult.PASS)
				return;
		}

		boolean holdingSomething = !player.getMainHandItem()
			.isEmpty();
		boolean flag1 =
			!(player.isShiftKeyDown() && holdingSomething) || (stack.doesSneakBypassUse(level, clickedPos, player));

		// Use on block
		if (useBlock != TriState.FALSE && flag1
			&& safeOnUse(clickedState, level, clickedPos, player, hand, result).consumesAction())
			return;
		if (stack.isEmpty())
			return;
		if (useItem == TriState.FALSE)
			return;

		// Reposition fire placement for convenience
		if (item == Items.FLINT_AND_STEEL) {
			Direction newFace = result.getDirection();
			BlockPos newPos = result.getBlockPos();
			if (!BaseFireBlock.canBePlacedAt(level, clickedPos, newFace))
				newFace = Direction.UP;
			if (clickedState.isAir())
				newPos = newPos.relative(face.getOpposite());
			result = new BlockHitResult(result.getLocation(), newFace, newPos, result.isInside());
			itemusecontext = new UseOnContext(player, hand, result);
		}

		// 'Inert' item use behaviour & block placement
		InteractionResult onItemUse = stack.useOn(itemusecontext);
		if (onItemUse.consumesAction()) {
			if (item instanceof BlockItem bi && bi.getBlock() instanceof IBaseRailBlockExtension)
				player.placedTracks = true;
			return;
		}
		if (item == Items.ENDER_PEARL)
			return;
		if (stack.is(DEPLOYABLE_DRINK))
			return;

		// buckets create their own ray: limit it to the target block (Create: ItemUseWorld's bedrock walls)
		boolean limitReach = item instanceof BucketItem || item instanceof SandPaperItem;
		AttributeModifier reachLimit = null;
		AttributeInstance reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
		if (limitReach && reach != null) {
			double wanted = 1 - 1 / 32d;
			reachLimit = new AttributeModifier(Create.asResource("deployer_item_reach"), wanted - reach.getValue(), ADD);
			reach.addTransientModifier(reachLimit);
		}

		int oldCount = stack.getCount();
		int oldDamage = stack.getDamageValue();
		InteractionResult onItemRightClick;
		try {
			onItemRightClick = item.use(level, player, hand);
		} finally {
			if (reachLimit != null)
				reach.removeModifier(reachLimit);
		}

		if (onItemRightClick.consumesAction() && item instanceof MobBucketItem bucketItem)
			bucketItem.checkExtraContent(player, level, stack, clickedPos);

		ItemStack resultStack = onItemRightClick instanceof InteractionResult.Success success
			? Objects.requireNonNullElse(success.heldItemTransformedTo(), player.getItemInHand(hand))
			: player.getItemInHand(hand);
		if (resultStack != stack || resultStack.getCount() != oldCount || resultStack.getUseDuration(player) > 0
			|| resultStack.getDamageValue() != oldDamage) {
			player.setItemInHand(hand, resultStack);
		}

		if (stack.getItem() instanceof SandPaperItem && stack.has(AllDataComponents.SAND_PAPER_POLISHING)) {
			player.spawnedItemEffects = stack.get(AllDataComponents.SAND_PAPER_POLISHING)
				.item();
			level.playSound(null, pos, AllSoundEvents.SANDING_SHORT.get(), SoundSource.BLOCKS, .25f, 1f);
		}

		if (!player.getUseItem()
			.isEmpty())
			player.setItemInHand(hand, stack.finishUsingItem(level, player));

		player.stopUsingItem();
	}

	public static boolean tryHarvestBlock(ServerPlayer player, ServerPlayerGameMode interactionManager, BlockPos pos) {
		// <> PlayerInteractionManager#tryHarvestBlock

		ServerLevel world = player.level();
		BlockState blockstate = world.getBlockState(pos);
		GameType gameType = interactionManager.getGameModeForPlayer();

		if (CommonHooks.fireBlockBreak(world, gameType, player, pos, blockstate)
			.isCanceled())
			return false;

		BlockEntity blockEntity = world.getBlockEntity(pos);
		if (player.blockActionRestricted(world, pos, gameType))
			return false;

		ItemStack prevHeldItem = player.getMainHandItem();
		ItemStack heldItem = prevHeldItem.copy();

		boolean canHarvest = blockstate.canHarvestBlock(world, pos, player);
		prevHeldItem.mineBlock(world, blockstate, pos, player);
		if (prevHeldItem.isEmpty() && !heldItem.isEmpty())
			EventHooks.onPlayerDestroyItem(player, heldItem, InteractionHand.MAIN_HAND);

		BlockPos posUp = pos.above();
		BlockState stateUp = world.getBlockState(posUp);
		if (blockstate.getBlock() instanceof DoublePlantBlock
			&& blockstate.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.LOWER
			&& stateUp.getBlock() == blockstate.getBlock()
			&& stateUp.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
			// hack to prevent DoublePlantBlock from dropping a duplicate item
			world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
			world.setBlock(posUp, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		} else {
			if (!blockstate.onDestroyedByPlayer(world, pos, player, heldItem, canHarvest, world.getFluidState(pos)))
				return true;
		}

		blockstate.getBlock()
			.destroy(world, pos, blockstate);
		if (!canHarvest)
			return true;

		Block.getDrops(blockstate, world, pos, blockEntity, player, prevHeldItem)
			.forEach(item -> player.getInventory()
				.placeItemBackInInventory(item));
		blockstate.spawnAfterBreak(world, pos, prevHeldItem, true);
		return true;
	}

	public static InteractionResult safeOnUse(BlockState state, Level world, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult ray) {
		List<ItemEntity> drops = new ArrayList<>(4);
		CAPTURED_BLOCK_DROPS.put(pos, drops);
		try {
			InteractionResult result = BlockHelper.invokeUse(state, world, player, hand, ray);
			for (ItemEntity itemEntity : drops)
				player.getInventory()
					.placeItemBackInInventory(itemEntity.getItem());
			return result;
		} finally {
			CAPTURED_BLOCK_DROPS.remove(pos);
		}
	}

}
