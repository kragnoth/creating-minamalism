package com.simibubi.create.content.equipment.sandPaper;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Port of Create's SandPaperItem (and the red sand paper): polishes an item from the off hand or lying on the
 * floor where the player looks (the {@code create:sandpaper_polishing} recipes), and scrapes oxidation / wax off
 * blocks like an axe.
 * <p>
 * 26.1.2 / port changes: {@code use} returns an {@link InteractionResult}; the use animation is
 * {@link ItemUseAnimation#EAT} and the per-tick particles and sound are done in {@link #onUseTick} (Create hooked
 * its {@code CustomUseEffectsItem} / a mixin into {@code LivingEntity}); crafting remainders are
 * {@code ItemStackTemplate}s; the polishing display is {@link SandPaperItemModel} (Create: a
 * {@code CustomRenderedItemModelRenderer}); the sounds are {@link AllSoundEvents}. {@code useOn} also fires the
 * item-used-on-block trigger and a block-change game event, like {@code AxeItem}.
 */
public class SandPaperItem extends Item {

	public static final int USE_DURATION = 32;

	public SandPaperItem(Properties properties) {
		super(properties.durability(8)
			.enchantable(1));
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);

		// Already holding something to polish (e.g. the use was interrupted and restarted)
		if (stack.has(AllDataComponents.SAND_PAPER_POLISHING.get())) {
			player.startUsingItem(hand);
			return InteractionResult.CONSUME;
		}

		// Item in the other hand
		InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		ItemStack itemInOtherHand = player.getItemInHand(otherHand);
		if (SandPaperPolishingRecipe.canPolish(level, itemInOtherHand)) {
			ItemStack rest = itemInOtherHand.copy();
			ItemStack toPolish = rest.split(1);
			player.startUsingItem(hand);
			stack.set(AllDataComponents.SAND_PAPER_POLISHING.get(), new SandPaperItemComponent(toPolish));
			player.setItemInHand(otherHand, rest);
			return InteractionResult.SUCCESS;
		}

		// Item lying on the floor where the player looks
		BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
		Vec3 hitVec = hit.getLocation();

		AABB bb = new AABB(hitVec, hitVec).inflate(1f);
		ItemEntity pickUp = null;
		for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, bb)) {
			if (!itemEntity.isAlive())
				continue;
			if (itemEntity.position()
				.distanceTo(player.position()) > 3)
				continue;
			if (!SandPaperPolishingRecipe.canPolish(level, itemEntity.getItem()))
				continue;
			pickUp = itemEntity;
			break;
		}

		if (pickUp == null)
			return InteractionResult.FAIL;

		ItemStack rest = pickUp.getItem()
			.copy();
		ItemStack toPolish = rest.split(1);

		player.startUsingItem(hand);

		if (!level.isClientSide()) {
			stack.set(AllDataComponents.SAND_PAPER_POLISHING.get(), new SandPaperItemComponent(toPolish));
			if (rest.isEmpty())
				pickUp.discard();
			else
				pickUp.setItem(rest);
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (!(entity instanceof Player player))
			return stack;
		SandPaperItemComponent polishing = stack.get(AllDataComponents.SAND_PAPER_POLISHING.get());
		if (polishing == null)
			return stack;

		ItemStack toPolish = polishing.item();

		if (level.isClientSide()) {
			spawnParticles(entity.getEyePosition(1)
				.add(entity.getLookAngle()
					.scale(.5f)),
				toPolish, level);
			return stack;
		}

		ItemStack polished = SandPaperPolishingRecipe.applyPolish(level, toPolish);
		Inventory playerInv = player.getInventory();
		if (!polished.isEmpty())
			playerInv.placeItemBackInInventory(polished);

		// 26.1.2: crafting remainders are ItemStackTemplates
		ItemStackTemplate remainder = toPolish.getCraftingRemainder();
		if (remainder != null)
			playerInv.placeItemBackInInventory(remainder.create());

		stack.remove(AllDataComponents.SAND_PAPER_POLISHING.get());
		stack.hurtAndBreak(1, entity, entity.getUsedItemHand());
		return stack;
	}

	/** Releasing early gives the item back. */
	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
		SandPaperItemComponent polishing = stack.get(AllDataComponents.SAND_PAPER_POLISHING.get());
		if (polishing == null)
			return false;
		if (entity instanceof Player player && !level.isClientSide())
			player.getInventory()
				.placeItemBackInInventory(polishing.item());
		stack.remove(AllDataComponents.SAND_PAPER_POLISHING.get());
		return false;
	}

	/** Particles from the polished item every tick, the sanding sound from tick 6 on, every 7th tick. */
	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int ticksRemaining) {
		SandPaperItemComponent polishing = stack.get(AllDataComponents.SAND_PAPER_POLISHING.get());
		if (polishing != null && level.isClientSide() && !polishing.item()
			.isEmpty())
			entity.spawnItemParticles(polishing.item(), 1);

		int ticksUsed = USE_DURATION - ticksRemaining;
		if (!level.isClientSide() && (ticksUsed - 6) % 7 == 0 && ticksUsed >= 6) {
			RandomSource random = entity.getRandom();
			level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), AllSoundEvents.SANDING_SHORT.get(),
				SoundSource.PLAYERS, 0.9F + 0.2F * random.nextFloat(), random.nextFloat() * 0.2F + 0.9F);
		}
	}

	public static void spawnParticles(Vec3 location, ItemStack polishedStack, Level world) {
		if (polishedStack.isEmpty())
			return;
		for (int i = 0; i < 20; i++) {
			Vec3 motion = VecHelper.offsetRandomly(Vec3.ZERO, world.getRandom(), 1 / 8f);
			world.addParticle(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(polishedStack)),
				location.x, location.y, location.z, motion.x, motion.y, motion.z);
		}
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);

		float pitch = 1 + (level.getRandom()
			.nextFloat() * 0.5f - 1f) / 5f;
		@Nullable
		BlockState newState = state.getToolModifiedState(context, ItemAbilities.AXE_SCRAPE, false);
		if (newState != null) {
			level.playSound(player, pos, AllSoundEvents.SANDING_LONG.get(), SoundSource.BLOCKS, 1, pitch);
			level.levelEvent(player, LevelEvent.PARTICLES_SCRAPE, pos, 0);
		} else {
			newState = state.getToolModifiedState(context, ItemAbilities.AXE_WAX_OFF, false);
			if (newState != null) {
				level.playSound(player, pos, AllSoundEvents.SANDING_LONG.get(), SoundSource.BLOCKS, 1, pitch);
				level.levelEvent(player, LevelEvent.PARTICLES_WAX_OFF, pos, 0);
			}
		}

		if (newState == null)
			return InteractionResult.PASS;

		if (player instanceof ServerPlayer serverPlayer)
			CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
		level.setBlock(pos, newState, 11);
		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
		if (player != null)
			stack.hurtAndBreak(1, player, context.getHand());
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean canPerformAction(ItemInstance stack, ItemAbility itemAbility) {
		return itemAbility == ItemAbilities.AXE_SCRAPE || itemAbility == ItemAbilities.AXE_WAX_OFF;
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.EAT;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION;
	}

}
