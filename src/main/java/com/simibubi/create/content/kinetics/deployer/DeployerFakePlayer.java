package com.simibubi.create.content.kinetics.deployer;

import java.util.OptionalInt;
import java.util.UUID;

import org.apache.commons.lang3.tuple.Pair;
import org.jspecify.annotations.Nullable;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.Create;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.UsernameCache;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Port of Create's DeployerFakePlayer.
 * <p>
 * 26.1.2 / port changes: authlib's {@code GameProfile} is a final record, so Create's {@code DeployerGameProfile}
 * subclass (owner id + owner's last known name, resolved lazily) is replaced by a plain profile built once with the
 * same id and name. {@code LivingEntity.eat} is gone (food is a consumable component); the deployer still never eats
 * because {@link #canEat} is false, so Create's {@code eat} override is dropped. The client-only marker on
 * {@code getDefaultDimensions} is gone (eye height 0 on both sides, as the size event already did). The
 * {@code ignoreDeployerAttacks} setting lives in {@link AllConfigs}.
 */
@EventBusSubscriber(modid = Create.ID)
public class DeployerFakePlayer extends FakePlayer {

	public static final UUID fallbackID = UUID.fromString("9e2faded-cafe-4ec2-c314-dad129ae971d");
	@Nullable
	Pair<BlockPos, Float> blockBreakingProgress;
	@Nullable
	ItemStack spawnedItemEffects;
	public boolean placedTracks;
	public boolean onMinecartContraption;
	@Nullable
	private final UUID owner;

	public DeployerFakePlayer(ServerLevel world, @Nullable UUID owner) {
		super(world, profile(owner));
		this.owner = owner;
	}

	/** Create's DeployerGameProfile: the owner's id (claims / protection mods) and last known name. */
	private static GameProfile profile(@Nullable UUID owner) {
		if (owner == null)
			return new GameProfile(fallbackID, "Deployer");
		String lastKnownUsername = UsernameCache.getLastKnownUsername(owner);
		return new GameProfile(owner, lastKnownUsername == null ? "Deployer" : lastKnownUsername);
	}

	@Override
	public OptionalInt openMenu(@Nullable MenuProvider menuProvider) {
		return OptionalInt.empty();
	}

	@Override
	public Component getDisplayName() {
		return CreateLang.translateDirect("block.deployer.damage_source_name");
	}

	@Override
	public EntityDimensions getDefaultDimensions(Pose pose) {
		return super.getDefaultDimensions(pose).withEyeHeight(0);
	}

	@Override
	public Vec3 position() {
		return new Vec3(getX(), getY(), getZ());
	}

	@Override
	public float getCurrentItemAttackStrengthDelay() {
		return 1 / 64f;
	}

	@Override
	public boolean canEat(boolean ignoreHunger) {
		return false;
	}

	@Override
	public boolean canBeAffected(MobEffectInstance pEffectInstance) {
		return false;
	}

	@Override
	public UUID getUUID() {
		return owner == null ? super.getUUID() : owner;
	}

	@SubscribeEvent
	public static void deployerHasEyesOnHisFeet(EntityEvent.Size event) {
		if (event.getEntity() instanceof DeployerFakePlayer)
			event.setNewSize(event.getNewSize()
				.withEyeHeight(0));
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void deployerCollectsDropsFromKilledEntities(LivingDropsEvent event) {
		DamageSource source = event.getSource();
		Entity trueSource = source.getEntity();
		if (trueSource instanceof DeployerFakePlayer fakePlayer) {
			event.getDrops()
				.forEach(stack -> fakePlayer.getInventory()
					.placeItemBackInInventory(stack.getItem()));
			event.setCanceled(true);
		}
	}

	@Override
	protected boolean doesEmitEquipEvent(EquipmentSlot slot) {
		return false;
	}

	@Override
	public void remove(RemovalReason reason) {
		if (blockBreakingProgress != null && !level().isClientSide())
			level().destroyBlockProgress(getId(), blockBreakingProgress.getKey(), -1);
		super.remove(reason);
	}

	@SubscribeEvent
	public static void deployerKillsDoNotSpawnXP(LivingExperienceDropEvent event) {
		if (event.getAttackingPlayer() instanceof DeployerFakePlayer)
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void entitiesDontRetaliate(LivingChangeTargetEvent event) {
		if (!(event.getOriginalAboutToBeSetTarget() instanceof DeployerFakePlayer))
			return;
		LivingEntity entityLiving = event.getEntity();
		if (!(entityLiving instanceof Mob mob))
			return;

		AllConfigs.DeployerAggroSetting setting = AllConfigs.IGNORE_DEPLOYER_ATTACKS.get();

		switch (setting) {
		case ALL -> event.setCanceled(true);
		case CREEPERS -> {
			if (mob instanceof Creeper)
				event.setCanceled(true);
		}
		default -> {
		}
		}
	}

}
