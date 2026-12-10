package com.simibubi.create.api.equipment.goggles;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of Create's IHaveGoggleInformation. Implement this interface on the {@link BlockEntity} that wants to add
 * info to the goggle overlay.
 * <p>
 * Not ported yet: {@code containedFluidTooltip} (fluids are not ported).
 */
public non-sealed interface IHaveGoggleInformation extends IHaveCustomOverlayIcon {
	/**
	 * This method will be called when looking at a {@link BlockEntity} that implements this interface
	 *
	 * @return {@code true} if the tooltip creation was successful and should be
	 * displayed, or {@code false} if the overlay should not be displayed
	 */
	default boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		return false;
	}
}
