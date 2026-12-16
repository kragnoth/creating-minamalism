package com.simibubi.create.content.equipment.armor;

import java.util.List;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.Create;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;

/**
 * Create's diving helmet. With a backtank that has air, the wearer breathes underwater (and, all netherite, in lava),
 * using one unit of air per second.
 * <p>
 * Port changes: 26.1.2 armor is a plain item with data components (see {@link AllArmorMaterials#helmet}). Create's
 * built-in Aqua Affinity (enchantment overrides) is the submerged mining speed attribute in 26.1, as in Create-Fly.
 * "Fire resistant" items are {@code DAMAGE_RESISTANT} to the fire tag. Advancements are not ported.
 */
@EventBusSubscriber(modid = Create.ID)
public class DivingHelmetItem extends Item {
	public static final EquipmentSlot SLOT = EquipmentSlot.HEAD;

	/** Create's Aqua Affinity: mining underwater at normal speed (x5 = +4 multiplied total). */
	public static final AttributeModifier SPEED_MODIFIER = new AttributeModifier(
		Create.asResource("diving_helmet_mining_speed"), 4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

	public DivingHelmetItem(Properties properties) {
		super(properties);
	}

	public static ItemAttributeModifiers createAttributeModifiers(ArmorMaterial material) {
		return new ItemAttributeModifiers(ImmutableList.<ItemAttributeModifiers.Entry>builder()
			.addAll(material.createAttributes(ArmorType.HELMET)
				.modifiers())
			.add(new ItemAttributeModifiers.Entry(Attributes.SUBMERGED_MINING_SPEED, SPEED_MODIFIER,
				EquipmentSlotGroup.HEAD))
			.build());
	}

	public static boolean isWornBy(Entity entity) {
		return !getWornItem(entity).isEmpty();
	}

	public static ItemStack getWornItem(Entity entity) {
		if (!(entity instanceof LivingEntity livingEntity))
			return ItemStack.EMPTY;
		ItemStack stack = livingEntity.getItemBySlot(SLOT);
		if (!(stack.getItem() instanceof DivingHelmetItem))
			return ItemStack.EMPTY;
		return stack;
	}

	/** 26.1: Create's {@code has(FIRE_RESISTANT)} is "resists fire damage" (DAMAGE_RESISTANT with the fire tag). */
	static boolean isFireResistant(ItemStack stack) {
		var resistant = stack.get(DataComponents.DAMAGE_RESISTANT);
		// 26.1.2: DamageResistant holds a HolderSet (Properties.fireResistant() stores the IS_FIRE tag's named set), so
		// compare the set's tag key; comparing the HolderSet itself to the TagKey compiles but is always false.
		return resistant != null && resistant.types()
			.unwrapKey()
			.filter(DamageTypeTags.IS_FIRE::equals)
			.isPresent();
	}

	@SubscribeEvent
	public static void breatheUnderwater(LivingBreatheEvent event) {
		LivingEntity entity = event.getEntity();
		Level level = entity.level();

		ItemStack helmet = getWornItem(entity);
		if (helmet.isEmpty())
			return;

		boolean lavaDiving = entity.isInLava();
		if (!isFireResistant(helmet) && lavaDiving)
			return;

		if (event.canBreathe() && !lavaDiving)
			return;

		List<ItemStack> backtanks = BacktankUtil.getAllWithAir(entity);
		if (backtanks.isEmpty())
			return;

		if (lavaDiving) {
			// Create: AllAdvancements.DIVING_SUIT_LAVA (advancements not ported)
			if (backtanks.stream()
				.noneMatch(DivingHelmetItem::isFireResistant))
				return;
		}

		// Port: Create stores VisualBacktankAir here for its HUD on the client; 26.1.2 fires this event on the server
		// only, so RemainingAirOverlay works out the same state client-side.

		if (level.getGameTime() % 20 == 0)
			BacktankUtil.consumeAir(entity, backtanks.get(0), 1);

		if (lavaDiving)
			return;

		// Create: AllAdvancements.DIVING_SUIT (advancements not ported)
		event.setCanBreathe(true);
		event.setRefillAirAmount(entity.getMaxAirSupply());
	}
}
