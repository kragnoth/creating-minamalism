package com.simibubi.create.content.kinetics.belt;

import java.util.Map;

import com.simibubi.create.Create;

import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;

/**
 * The part of Create's BeltHelper the transport layer uses (belts themselves are not ported yet).
 * 26.1.2: fluid containers are detected through the transfer API's {@code Capabilities.Fluid.ITEM}.
 */
public class BeltHelper {

	/** Create: AllTags.AllItemTags.UPRIGHT_ON_BELT / NOT_UPRIGHT_ON_BELT. */
	public static final TagKey<Item> UPRIGHT_ON_BELT = TagKey.create(Registries.ITEM, Create.asResource("upright_on_belt"));
	public static final TagKey<Item> NOT_UPRIGHT_ON_BELT =
		TagKey.create(Registries.ITEM, Create.asResource("not_upright_on_belt"));

	public static final Map<Item, Boolean> uprightCache = new Object2BooleanOpenHashMap<>();

	public static boolean isItemUpright(ItemStack stack) {
		return uprightCache.computeIfAbsent(stack.getItem(), item -> {
			boolean isFluidHandler = stack.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forStack(stack)) != null;
			boolean useUpright = stack.is(UPRIGHT_ON_BELT);
			boolean forceDisableUpright = !stack.is(NOT_UPRIGHT_ON_BELT);

			return (isFluidHandler || useUpright) && forceDisableUpright;
		});
	}

	/** Create clears this on tag reload; call from a TagsUpdatedEvent listener. */
	public static void clearUprightCache() {
		uprightCache.clear();
	}

}
