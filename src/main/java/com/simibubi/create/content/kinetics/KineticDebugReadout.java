package com.simibubi.create.content.kinetics;

import java.util.Locale;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Debug readout (not in Create; was the goggles stand-in before phase I): right-click a kinetic block with a stick
 * to see its speed, its network's stress, size and gear slip state in the action bar. Values are read on the
 * server, so they reflect the real network state even where the goggle overlay only has synced client values.
 */
public class KineticDebugReadout {

	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (!event.getItemStack()
			.is(Items.STICK))
			return;
		BlockEntity be = event.getLevel()
			.getBlockEntity(event.getPos());
		if (!(be instanceof KineticBlockEntity kbe))
			return;

		event.setCanceled(true);
		event.setCancellationResult(InteractionResult.SUCCESS);
		if (event.getLevel()
			.isClientSide())
			return;

		MutableComponent text = Component.literal(String.format(Locale.ROOT, "Speed: %s RPM", fmt(kbe.getSpeed())));
		if (kbe.hasNetwork()) {
			float stress = kbe.getNetworkStress();
			float capacity = kbe.getNetworkCapacity();
			ChatFormatting colour = kbe.isOverStressed() ? ChatFormatting.RED : ChatFormatting.AQUA;
			text.append(Component.literal(String.format(Locale.ROOT, " | Stress: %s / %s SU", fmt(stress), fmt(capacity)))
					.withStyle(colour))
				.append(Component.literal(String.format(Locale.ROOT, " | Network: %d blocks", kbe.getNetworkSize())));
			if (kbe.isOverStressed())
				text.append(Component.literal(" | OVERSTRESSED")
					.withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
			else if (kbe.isNetworkSlipping())
				text.append(Component.literal(String.format(Locale.ROOT, " | SLIPPING (this block at %d%%%s)",
					Math.round(kbe.getSlipFactor() * 100), kbe.isSlipEmitter() ? ", at the slipping mesh" : ""))
					.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
		} else {
			text.append(Component.literal(" | no network")
				.withStyle(ChatFormatting.GRAY));
		}
		event.getEntity()
			.sendOverlayMessage(text);
	}

	private static String fmt(float value) {
		return value == (long) value ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
	}

}
