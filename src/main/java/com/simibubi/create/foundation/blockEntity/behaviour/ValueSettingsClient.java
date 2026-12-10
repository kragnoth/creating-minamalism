package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Port of Create's ValueSettingsClient: tracks a held right-click on a value box (opens the
 * {@link ValueSettingsScreen} after 5 ticks, or sends a short click on release) and draws the hover tip above the
 * hotbar. 26.1.2: a NeoForge GUI layer ({@code create:value_settings}, registered in CreateClient) on
 * {@link GuiGraphicsExtractor}.
 */
public class ValueSettingsClient implements ValueSettingsInputHandler.ClientHooks {

	public static final ValueSettingsClient INSTANCE = new ValueSettingsClient();

	public int interactHeldTicks = -1;
	public @Nullable BlockPos interactHeldPos = null;
	public @Nullable BehaviourType<?> interactHeldBehaviour = null;
	public @Nullable InteractionHand interactHeldHand = null;
	public @Nullable Direction interactHeldFace = null;

	public @Nullable List<MutableComponent> lastHoverTip;
	public int hoverTicks;
	public int hoverWarmup;

	// Do NOT cache Minecraft.getInstance() in a field: INSTANCE is created during mod construction,
	// when the Minecraft instance can still be null.
	private static Minecraft mc() {
		return Minecraft.getInstance();
	}

	@Override
	public void cancelIfWarmupAlreadyStarted(PlayerInteractEvent.RightClickBlock event) {
		if (interactHeldTicks != -1 && event.getPos()
			.equals(interactHeldPos)) {
			event.setCanceled(true);
			event.setCancellationResult(InteractionResult.FAIL);
		}
	}

	@Override
	public void startInteractionWith(BlockPos pos, BehaviourType<?> behaviourType, InteractionHand hand,
		Direction side) {
		interactHeldTicks = 0;
		interactHeldPos = pos;
		interactHeldBehaviour = behaviourType;
		interactHeldHand = hand;
		interactHeldFace = side;
	}

	public void cancelInteraction() {
		interactHeldTicks = -1;
	}

	public void tick() {
		if (hoverWarmup > 0)
			hoverWarmup--;
		if (hoverTicks > 0)
			hoverTicks--;
		if (interactHeldTicks == -1)
			return;

		Minecraft mc = mc();
		Player player = mc.player;

		if (!ValueSettingsInputHandler.canInteract(player) || mc.level == null || interactHeldPos == null
			|| interactHeldBehaviour == null) {
			cancelInteraction();
			return;
		}
		HitResult hitResult = mc.hitResult;
		if (!(hitResult instanceof BlockHitResult blockHitResult) || !blockHitResult.getBlockPos()
			.equals(interactHeldPos)) {
			cancelInteraction();
			return;
		}
		BlockEntityBehaviour behaviour = BlockEntityBehaviour.get(mc.level, interactHeldPos, interactHeldBehaviour);
		if (!(behaviour instanceof ValueSettingsBehaviour valueSettingBehaviour)
			|| valueSettingBehaviour.bypassesInput(player.getMainHandItem())
			|| !valueSettingBehaviour.testHit(blockHitResult.getLocation())) {
			cancelInteraction();
			return;
		}
		if (!mc.options.keyUse.isDown()) {
			ClientPacketDistributor.sendToServer(new ValueSettingsPacket(interactHeldPos, 0, 0, interactHeldHand,
				blockHitResult, interactHeldFace, false, valueSettingBehaviour.netId()));
			valueSettingBehaviour.onShortInteract(player, interactHeldHand, interactHeldFace, blockHitResult);
			cancelInteraction();
			return;
		}

		if (interactHeldTicks > 3)
			player.swinging = false;
		if (interactHeldTicks++ < 5)
			return;
		mc.setScreen(new ValueSettingsScreen(interactHeldPos,
			valueSettingBehaviour.createBoard(player, blockHitResult), valueSettingBehaviour.getValueSettings(),
			valueSettingBehaviour::newSettingHovered, valueSettingBehaviour.netId()));
		interactHeldTicks = -1;
	}

	public void showHoverTip(List<MutableComponent> tip) {
		if (mc().screen != null)
			return;
		if (hoverWarmup < 6) {
			hoverWarmup += 2;
			return;
		} else
			hoverWarmup++;
		hoverTicks = hoverTicks == 0 ? 11 : Math.max(hoverTicks, 6);
		lastHoverTip = tip;
	}

	public void render(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = mc();
		if (mc.options.hideGui || !ValueSettingsInputHandler.canInteract(mc.player))
			return;
		List<MutableComponent> tip = lastHoverTip;
		if (hoverTicks == 0 || tip == null)
			return;

		int x = guiGraphics.guiWidth() / 2;
		int y = guiGraphics.guiHeight() - 75 - tip.size() * 12;
		float alpha = hoverTicks > 5 ? (11 - hoverTicks) / 5f : Math.min(1, hoverTicks / 5f);
		int a = Mth.clamp((int) (alpha * 255), 4, 255) << 24;

		for (int i = 0; i < tip.size(); i++) {
			MutableComponent mutableComponent = tip.get(i);
			guiGraphics.text(mc.font, mutableComponent, x - mc.font.width(mutableComponent) / 2, y,
				(i == 0 ? 0xFBDC7D : 0xFFFFFF) | a);
			y += 12;
		}
	}

}