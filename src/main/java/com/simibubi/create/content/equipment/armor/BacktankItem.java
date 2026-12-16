package com.simibubi.create.content.equipment.armor;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllDataComponents;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Create's backtank: worn on the chest it supplies pressurized air (air shown as the item bar); placed, it is a
 * {@link BacktankBlock} that refills from rotation.
 * <p>
 * Port changes: 26.1.2 armor is a plain item with data components ({@link AllArmorMaterials#chest}), so the
 * backtank is one {@link BlockItem} that is also equippable (as in Create-Fly), instead of Create's armor item that
 * wraps a separate "placeable" block item ({@code copper_backtank_placeable} is not registered).
 */
public class BacktankItem extends BlockItem {
	public static final EquipmentSlot SLOT = EquipmentSlot.CHEST;
	public static final int BAR_COLOR = 0xEFEFEF;

	public BacktankItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Nullable
	public static BacktankItem getWornBy(Entity entity) {
		if (!(entity instanceof LivingEntity livingEntity))
			return null;
		if (!(livingEntity.getItemBySlot(SLOT)
			.getItem() instanceof BacktankItem item))
			return null;
		return item;
	}

	/** A backtank stack filled to the base capacity (Create uses it for creative tabs and JEI). */
	public ItemStack getMaxAirStack() {
		ItemStack stack = getDefaultInstance();
		stack.set(AllDataComponents.BACKTANK_AIR.get(), BacktankUtil.maxAirWithoutEnchants());
		return stack;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13.0F * Mth.clamp(getRemainingAir(stack) / ((float) BacktankUtil.maxAir(stack)), 0, 1));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return BAR_COLOR;
	}

	public static int getRemainingAir(ItemStack stack) {
		return stack.getOrDefault(AllDataComponents.BACKTANK_AIR.get(), 0);
	}
}
