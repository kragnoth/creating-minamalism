package com.simibubi.create.content.equipment.armor;

import com.simibubi.create.AllItems;
import com.simibubi.create.Create;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Port of Create's RemainingAirOverlay (E1), extended with a fill bar. It sits to the right of the hotbar and shows
 * the backtank icon, the air time left (mm:ss) and a gauge of the air left across all worn backtanks.
 * <p>
 * Shown while a worn backtank is not full or the player is breathing from it. Hidden when every worn tank is full and idle. Below 25% the gauge
 * turns red; under a minute of breathing time the text flashes red like Create's.
 */
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public class RemainingAirOverlay {

	private static final int BAR_W = 42, BAR_H = 5;

	@SubscribeEvent
	public static void register(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.HOTBAR, Create.asResource("remaining_air"), RemainingAirOverlay::render);
	}

	private static boolean isBreathingFromTank(LocalPlayer player) {
		ItemStack helmet = DivingHelmetItem.getWornItem(player);
		if (helmet.isEmpty() || BacktankUtil.getAllWithAir(player).isEmpty())
			return false;
		if (player.isInLava())
			return DivingHelmetItem.isFireResistant(helmet);
		boolean eyesInWater = player.isEyeInFluid(FluidTags.WATER) && !player.level()
			.getBlockState(BlockPos.containing(player.getX(), player.getEyeY(), player.getZ()))
			.is(Blocks.BUBBLE_COLUMN);
		return eyesInWater && !MobEffectUtil.hasWaterBreathing(player) && !player.getAbilities().invulnerable;
	}

	public static void render(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.options.hideGui || mc.gameMode == null
			|| mc.gameMode.getPlayerMode() == GameType.SPECTATOR || player.isCreative())
			return;

		ItemStack shown = ItemStack.EMPTY;
		int air = 0, max = 0;
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (!slot.isArmor())
				continue;
			ItemStack stack = player.getItemBySlot(slot);
			if (!(stack.getItem() instanceof BacktankItem))
				continue;
			air += BacktankUtil.getAir(stack);
			max += BacktankUtil.maxAir(stack);
			if (shown.isEmpty() || BacktankUtil.getAir(stack) > 0 && BacktankUtil.getAir(shown) == 0)
				shown = stack;
		}
		if (shown.isEmpty() || max <= 0)
			return;

		// 26.1.2: LivingBreatheEvent only fires on the server, so Create's client-side VisualBacktankAir is never set.
		// "In use" is worked out here instead, with the same rules DivingHelmetItem.breatheUnderwater applies.
		boolean inUse = isBreathingFromTank(player);
		if (air >= max && !inUse)
			return;

		// backtank air is in seconds of breathing
		int secondsLeft = air;
		float fill = Mth.clamp(air / (float) max, 0, 1);

		int x = g.guiWidth() / 2 + 96;
		int y = g.guiHeight() - 21;

		// soft backdrop panel
		g.fill(x - 2, y - 1, x + 18 + BAR_W + 3, y + 19, 0x60000000);

		g.item(shown.isEmpty() ? new ItemStack(AllItems.COPPER_BACKTANK.get()) : shown, x, y + 1);

		// time left
		int textColor = 0xFFFFFFFF;
		if (inUse && secondsLeft < 60 && secondsLeft % 2 == 0)
			textColor = 0xFFFF5555;
		String time = StringUtil.formatTickDuration(Math.max(0, secondsLeft) * 20, 20);
		g.text(mc.font, time, x + 19, y + 1, textColor, true);

		// gauge: dark frame, recessed track, coloured fill with a lighter top line
		int bx = x + 19, by = y + 12;
		g.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF1B1410);
		g.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF3B302A);
		int fw = Math.round(BAR_W * fill);
		if (fw > 0) {
			boolean low = fill < .25f;
			int main = low ? 0xFFD8473A : 0xFF7FC8E8;
			int light = low ? 0xFFF08A78 : 0xFFC4ECFA;
			int dark = low ? 0xFF8E2A22 : 0xFF4A8FB0;
			g.fill(bx, by, bx + fw, by + BAR_H, main);
			g.fill(bx, by, bx + fw, by + 1, light);
			g.fill(bx, by + BAR_H - 1, bx + fw, by + BAR_H, dark);
		}
		// tick marks at quarters
		for (int i = 1; i < 4; i++)
			g.fill(bx + BAR_W * i / 4, by, bx + BAR_W * i / 4 + 1, by + 1, 0x80000000);
	}
}
