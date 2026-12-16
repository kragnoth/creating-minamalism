package com.simibubi.create.content.equipment.armor;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.foundation.lib.nbt.NBTHelper;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Create's diving boots: the wearer sinks faster in water and can walk and jump on the bottom; netherite boots also
 * speed up movement in lava.
 * <p>
 * Port changes (no mixins in this port; same results through events):
 * <ul>
 * <li>Create's {@code HeavyBootsOnPlayerMixin}: {@link #noSwimmingWithHeavyBoots}.</li>
 * <li>Create's {@code LavaSwimmingMixin}: {@link #onTickPost}.</li>
 * </ul>
 * 26.1.2 armor is a plain item with data components (see {@link AllArmorMaterials}).
 */
@EventBusSubscriber(modid = Create.ID)
public class DivingBootsItem extends Item {
	public static final EquipmentSlot SLOT = EquipmentSlot.FEET;

	public DivingBootsItem(Properties properties) {
		super(properties);
	}

	public static boolean isWornBy(Entity entity) {
		return !getWornItem(entity).isEmpty();
	}

	public static ItemStack getWornItem(Entity entity) {
		if (!(entity instanceof LivingEntity livingEntity))
			return ItemStack.EMPTY;
		ItemStack stack = livingEntity.getItemBySlot(SLOT);
		if (!(stack.getItem() instanceof DivingBootsItem))
			return ItemStack.EMPTY;
		return stack;
	}

	@SubscribeEvent
	public static void accelerateDescentUnderwater(EntityTickEvent.Pre event) {
		if (!(event.getEntity() instanceof LivingEntity entity))
			return;

		if (!affects(entity))
			return;

		Vec3 motion = entity.getDeltaMovement();
		boolean isJumping = entity.isJumping();
		entity.setOnGround(entity.onGround() || entity.verticalCollision);

		if (isJumping && entity.onGround()) {
			motion = motion.add(0, .5f, 0);
			entity.setOnGround(false);
		} else {
			motion = motion.add(0, -0.05f, 0);
		}

		float multiplier = 1.3f;
		if (motion.multiply(1, 0, 1)
			.length() < 0.145f && (entity.zza > 0 || entity.xxa != 0) && !entity.isShiftKeyDown())
			motion = motion.multiply(multiplier, 1, multiplier);
		entity.setDeltaMovement(motion);
	}

	/**
	 * Create's HeavyBootsOnPlayerMixin makes {@code LocalPlayer.isUnderWater()} false with heavy boots on, so the player
	 * never starts sprint-swimming. Vanilla's updateSwimming (in baseTick, before travel) is what starts swimming, so
	 * the port clears sprinting and swimming before the tick; clearing it after the tick was undone by the next
	 * baseTick and the player still swam for that tick's movement.
	 */
	@SubscribeEvent
	public static void noSwimmingWithHeavyBoots(EntityTickEvent.Pre event) {
		if (!(event.getEntity() instanceof Player player) || !player.getPersistentData()
			.contains("HeavyBoots") || !player.isInWater())
			return;
		if (player.isSprinting())
			player.setSprinting(false);
		if (player.isSwimming())
			player.setSwimming(false);
	}

	/**
	 * Create's LavaSwimmingMixin multiplies the motion right after the lava move, before vanilla's lava drag and
	 * gravity. Without mixins this runs after the tick, so it first undoes vanilla's drag and gravity (deep lava: x0.5;
	 * at the surface: x(0.5, 0.8, 0.5); gravity / 4), applies Create's multiplier to the motion Create saw, then
	 * re-applies drag and gravity. Vanilla's jump-out-of-lava boost (y = 0.3) and the shallow-lava falling adjustment
	 * are left as vanilla set them.
	 */
	@SubscribeEvent
	public static void onTickPost(EntityTickEvent.Post event) {
		if (!(event.getEntity() instanceof LivingEntity entity))
			return;
		if (!entity.isInLava() || !getWornItem(entity).is(AllItems.NETHERITE_DIVING_BOOTS.get()))
			return;

		Vec3 v = entity.getDeltaMovement();
		boolean shallow = entity.getFluidHeight(FluidTags.LAVA) <= entity.getFluidJumpThreshold();
		double dragY = shallow ? 0.8 : 0.5;
		double gravity = entity.getGravity() / 4.0;
		boolean jumpedOut = v.y == 0.3F;

		Vec3 moved = new Vec3(v.x / 0.5, jumpedOut ? v.y : (v.y + gravity) / dragY, v.z / 0.5);
		entity.setDeltaMovement(moved);
		Vec3 m = moved.multiply(getMovementMultiplier(entity));
		entity.setDeltaMovement(m.x * 0.5, jumpedOut ? v.y : m.y * dragY - gravity, m.z * 0.5);
	}

	/** Port addition: weights released with the toggle key (ToggleDivingBootsPacket); the boots then don't sink. */
	public static boolean isReleased(ItemStack boots) {
		return boots.getOrDefault(AllDataComponents.DIVING_BOOTS_RELEASED, false);
	}

	protected static boolean affects(LivingEntity entity) {
		ItemStack boots = getWornItem(entity);
		if (boots.isEmpty() || isReleased(boots)) {
			entity.getPersistentData()
				.remove("HeavyBoots");
			return false;
		}

		NBTHelper.putMarker(entity.getPersistentData(), "HeavyBoots");
		if (!entity.isInWater())
			return false;
		if (entity.getPose() == Pose.SWIMMING)
			return false;
		if (entity instanceof Player playerEntity) {
			if (playerEntity.getAbilities().flying)
				return false;
		}
		return true;
	}

	public static Vec3 getMovementMultiplier(LivingEntity entity) {
		double yMotion = entity.getDeltaMovement().y;
		double vMultiplier = yMotion < 0 ? Math.max(0, 2.5 - Math.abs(yMotion) * 2) : 1;

		if (!entity.onGround()) {
			if (entity.isJumping() && entity.getPersistentData()
				.contains("LavaGrounded")) {
				boolean eyeInFluid = entity.isEyeInFluid(FluidTags.LAVA);
				vMultiplier = yMotion == 0 ? 0 : (eyeInFluid ? 1 : 0.5) / yMotion;
			} else if (yMotion > 0)
				vMultiplier = 1.3;

			entity.getPersistentData()
				.remove("LavaGrounded");
			return new Vec3(1.75, vMultiplier, 1.75);
		}

		entity.getPersistentData()
			.putBoolean("LavaGrounded", true);
		double hMultiplier = entity.isSprinting() ? 1.85 : 1.75;
		return new Vec3(hMultiplier, vMultiplier, hMultiplier);
	}
}
