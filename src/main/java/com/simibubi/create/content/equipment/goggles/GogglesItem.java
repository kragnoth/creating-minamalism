package com.simibubi.create.content.equipment.goggles;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.simibubi.create.AllItems;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Port of Create's GogglesItem.
 * <p>
 * 26.1.2: the {@code Equipable} interface and armor dispense behaviour are replaced by the {@code equippable(HEAD)}
 * item component (set in AllItems), which also gives right-click-to-wear and dispenser equipping. Worn, the item
 * renders on the head with Create's goggles model through the item model definition's {@code display_context} select
 * ({@code assets/create/items/goggles.json}) instead of Create's GogglesModel wrapper.
 */
public class GogglesItem extends Item {

	private static final List<Predicate<Player>> IS_WEARING_PREDICATES = new ArrayList<>();

	static {
		addIsWearingPredicate(player -> player.getItemBySlot(EquipmentSlot.HEAD)
			.is(AllItems.GOGGLES.get()));
	}

	public GogglesItem(Properties properties) {
		super(properties);
	}

	public static boolean isWearingGoggles(Player player) {
		for (Predicate<Player> predicate : IS_WEARING_PREDICATES) {
			if (predicate.test(player)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Use this method to add custom entry points to the goggles overlay, e.g. custom
	 * armor, handheld alternatives, etc.
	 */
	public static synchronized void addIsWearingPredicate(Predicate<Player> predicate) {
		IS_WEARING_PREDICATES.add(predicate);
	}
}
