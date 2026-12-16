package com.simibubi.create.content.equipment.armor;

import java.util.Map;

import com.google.common.collect.Maps;
import com.simibubi.create.Create;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Create's armor materials (copper / netherite diving gear), 26.1.2 shape: armor is a data-component setup
 * ({@link ArmorMaterial} record + {@link Equippable} with an equipment asset), not an ArmorItem / material registry.
 * Values are Create's; the 26.1 shape follows Create-Fly. Cardboard armor is not ported.
 * <p>
 * Equipment assets: {@code assets/create/equipment/<name>.json}, textures under
 * {@code textures/entity/equipment/humanoid/}.
 */
public class AllArmorMaterials {

	public static final ResourceKey<EquipmentAsset> COPPER_ASSET = asset("copper");
	public static final ResourceKey<EquipmentAsset> NETHERITE_ASSET = asset("netherite");

	public static final ArmorMaterial COPPER = new ArmorMaterial(7, defense(1, 3, 4, 2, 4), 7,
		SoundEvents.ARMOR_EQUIP_GOLD, 0.0F, 0.0F, ItemTags.REPAIRS_COPPER_ARMOR, COPPER_ASSET);

	public static final ArmorMaterial NETHERITE = new ArmorMaterial(37, defense(3, 6, 8, 3, 11), 15,
		SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F, ItemTags.REPAIRS_NETHERITE_ARMOR, NETHERITE_ASSET);

	private static ResourceKey<EquipmentAsset> asset(String name) {
		return ResourceKey.create(EquipmentAssets.ROOT_ID, Create.asResource(name));
	}

	private static Map<ArmorType, Integer> defense(int boots, int leggings, int chestplate, int helmet, int body) {
		return Maps.newEnumMap(Map.of(ArmorType.BOOTS, boots, ArmorType.LEGGINGS, leggings, ArmorType.CHESTPLATE,
			chestplate, ArmorType.HELMET, helmet, ArmorType.BODY, body));
	}

	/** Properties for a diving helmet: armor stats plus the submerged mining speed bonus (see DivingHelmetItem). */
	public static Item.Properties helmet(Item.Properties p, ArmorMaterial material) {
		return p.durability(ArmorType.HELMET.getDurability(material.durability()))
			.attributes(DivingHelmetItem.createAttributeModifiers(material))
			.enchantable(material.enchantmentValue())
			.component(DataComponents.EQUIPPABLE, equippable(EquipmentSlot.HEAD, material.equipSound(), material))
			.repairable(material.repairIngredient());
	}

	/** Properties for a backtank: worn on the chest, no durability (it holds air instead). */
	public static Item.Properties chest(Item.Properties p, ArmorMaterial material) {
		return p.stacksTo(1)
			.attributes(material.createAttributes(ArmorType.CHESTPLATE))
			.enchantable(material.enchantmentValue())
			.repairable(material.repairIngredient())
			.component(DataComponents.EQUIPPABLE, equippable(EquipmentSlot.CHEST, material.equipSound(), material));
	}

	private static Equippable equippable(EquipmentSlot slot, Holder<SoundEvent> sound, ArmorMaterial material) {
		return Equippable.builder(slot)
			.setEquipSound(sound)
			.setAsset(material.assetId())
			.build();
	}
}
