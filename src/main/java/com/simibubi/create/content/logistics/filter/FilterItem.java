package com.simibubi.create.content.logistics.filter;

import java.util.List;
import java.util.function.Consumer;

import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Port of Create's FilterItem (list and attribute filters).
 * <p>
 * Port changes: the package (address) filter and its package-data matching are left out (packages are not ported);
 * Create's {@code ItemCopyingRecipe.SupportsItemCopying} is not ported, so {@link #getComponentType()} is a plain
 * abstract method here; {@code use} returns {@link InteractionResult} (26.1.2) and the tooltip uses the 26.1.2
 * {@code appendHoverText} with a consumer.
 */
public abstract class FilterItem extends Item implements MenuProvider {
	public static ListFilterItem regular(Properties properties) {
		return new ListFilterItem(properties);
	}

	public static AttributeFilterItem attribute(Properties properties) {
		return new AttributeFilterItem(properties);
	}

	protected FilterItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (context.getPlayer() == null)
			return InteractionResult.PASS;
		return use(context.getLevel(), context.getPlayer(), context.getHand());
	}

	@Override
	@SuppressWarnings("deprecation")
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
		Consumer<Component> tooltip, TooltipFlag flag) {
		if (Minecraft.getInstance()
			.hasShiftDown())
			return;
		List<Component> makeSummary = makeSummary(stack);
		if (makeSummary.isEmpty())
			return;
		tooltip.accept(CommonComponents.SPACE);
		makeSummary.forEach(tooltip);
	}

	public abstract List<Component> makeSummary(ItemStack filter);

	@Override
	public InteractionResult use(Level world, Player player, InteractionHand hand) {
		ItemStack heldItem = player.getItemInHand(hand);

		if (!player.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND) {
			if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer)
				serverPlayer.openMenu(this, buf -> ItemStack.STREAM_CODEC.encode(buf, heldItem));
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	@Override
	public abstract AbstractContainerMenu createMenu(int id, Inventory inv, Player player);

	@Override
	public Component getDisplayName() {
		return components().getOrDefault(DataComponents.ITEM_NAME, CommonComponents.EMPTY);
	}

	public static boolean testDirect(ItemStack filter, ItemStack stack, boolean matchNBT) {
		if (matchNBT)
			return ItemStack.isSameItemSameComponents(filter, stack);
		return ItemHelper.sameItem(filter, stack);
	}

	/**
	 * For safe printing of filters via schematic
	 * @return The components stored on your filter item that are used in determining whether something matches the filter
	 */
	public List<DataComponentType<?>> getComponentTypes() {
		return List.of(getComponentType());
	}

	public abstract DataComponentType<?> getComponentType();

	public abstract FilterItemStack makeStackWrapper(ItemStack filter);

	public abstract ItemStack[] getFilterItems(ItemStack stack);
}
