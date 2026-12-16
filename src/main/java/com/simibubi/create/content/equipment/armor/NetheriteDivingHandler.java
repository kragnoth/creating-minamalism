package com.simibubi.create.content.equipment.armor;

import com.simibubi.create.AllTags.AllItemTags;
import com.simibubi.create.Create;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Create's netherite diving set bonus: helmet + backtank with air + netherite leggings + netherite boots make the wearer
 * immune to fire and lava.
 * <p>
 * Port: Create applies the immunity with a mixin on {@code Entity.fireImmune()}. This port has no mixins, so the same
 * effect is two events: fire / lava damage is cancelled ({@link #cancelFireDamage}) and the wearer is put out each tick
 * ({@link #extinguish}). "Netherite armor" is any equippable item that resists fire damage (26.1.2:
 * {@code DAMAGE_RESISTANT} with the fire tag; Create: an ArmorItem with {@code FIRE_RESISTANT}).
 */
@EventBusSubscriber(modid = Create.ID)
public final class NetheriteDivingHandler {
	public static final String NETHERITE_DIVING_BITS_KEY = "CreateNetheriteDivingBits";
	public static final String FIRE_IMMUNE_KEY = "CreateFireImmune";

	@SubscribeEvent
	public static void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
		EquipmentSlot slot = event.getSlot();
		if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
			return;
		}

		LivingEntity entity = event.getEntity();
		ItemStack to = event.getTo();

		if (slot == EquipmentSlot.HEAD) {
			if (isNetheriteDivingHelmet(to)) {
				setBit(entity, slot);
			} else {
				clearBit(entity, slot);
			}
		} else if (slot == EquipmentSlot.CHEST) {
			if (isNetheriteBacktank(to) && BacktankUtil.hasAirRemaining(to)) {
				setBit(entity, slot);
			} else {
				clearBit(entity, slot);
			}
		} else if (slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) {
			if (isNetheriteArmor(to)) {
				setBit(entity, slot);
			} else {
				clearBit(entity, slot);
			}
		}
	}

	public static boolean isNetheriteDivingHelmet(ItemStack stack) {
		return stack.getItem() instanceof DivingHelmetItem && isNetheriteArmor(stack);
	}

	public static boolean isNetheriteBacktank(ItemStack stack) {
		return stack.is(AllItemTags.PRESSURIZED_AIR_SOURCES.tag) && isNetheriteArmor(stack);
	}

	public static boolean isNetheriteArmor(ItemStack stack) {
		return stack.has(DataComponents.EQUIPPABLE) && DivingHelmetItem.isFireResistant(stack);
	}

	/**
	 * The full netherite diving set worked out from the worn items alone (helmet, backtank with air, fire-resistant
	 * leggings and boots). The equipment bits above are server-side only; this also works on the client, where the
	 * worn items are synced, so the visuals (NetheriteDivingClient) can use it for any entity.
	 */
	public static boolean wearsFullSet(LivingEntity entity) {
		return isNetheriteDivingHelmet(entity.getItemBySlot(EquipmentSlot.HEAD))
			&& isNetheriteBacktank(entity.getItemBySlot(EquipmentSlot.CHEST))
			&& BacktankUtil.hasAirRemaining(entity.getItemBySlot(EquipmentSlot.CHEST))
			&& isNetheriteArmor(entity.getItemBySlot(EquipmentSlot.LEGS))
			&& isNetheriteArmor(entity.getItemBySlot(EquipmentSlot.FEET));
	}

	public static boolean isFireImmune(Entity entity) {
		return entity.getPersistentData()
			.getBooleanOr(FIRE_IMMUNE_KEY, false);
	}

	@SubscribeEvent
	public static void cancelFireDamage(LivingIncomingDamageEvent event) {
		if (event.getSource()
			.is(DamageTypeTags.IS_FIRE) && isFireImmune(event.getEntity()))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void extinguish(EntityTickEvent.Post event) {
		Entity entity = event.getEntity();
		if (entity instanceof LivingEntity && entity.isOnFire() && isFireImmune(entity))
			entity.clearFire();
	}

	public static void setBit(LivingEntity entity, EquipmentSlot slot) {
		CompoundTag nbt = entity.getPersistentData();
		byte bits = nbt.getByteOr(NETHERITE_DIVING_BITS_KEY, (byte) 0);
		if ((bits & 0b1111) == 0b1111) {
			return;
		}

		bits |= 1 << slot.getIndex();
		nbt.putByte(NETHERITE_DIVING_BITS_KEY, bits);

		if ((bits & 0b1111) == 0b1111) {
			setFireImmune(entity, true);
		}
	}

	public static void clearBit(LivingEntity entity, EquipmentSlot slot) {
		CompoundTag nbt = entity.getPersistentData();
		if (!nbt.contains(NETHERITE_DIVING_BITS_KEY)) {
			return;
		}

		byte bits = nbt.getByteOr(NETHERITE_DIVING_BITS_KEY, (byte) 0);
		boolean prevFullSet = (bits & 0b1111) == 0b1111;
		bits &= ~(1 << slot.getIndex());
		nbt.putByte(NETHERITE_DIVING_BITS_KEY, bits);

		if (prevFullSet) {
			setFireImmune(entity, false);
		}
	}

	// TODO: sync to the client
	// The feature works without syncing because health and burning are calculated server-side and synced through vanilla code.
	// This method will not be called when the entity is wearing a full diving set on creation because the NBT values are persistent.
	public static void setFireImmune(LivingEntity entity, boolean fireImmune) {
		entity.getPersistentData().putBoolean(FIRE_IMMUNE_KEY, fireImmune);
	}
}
