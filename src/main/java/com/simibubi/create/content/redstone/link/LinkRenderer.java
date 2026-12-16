package com.simibubi.create.content.redstone.link;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.Create;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsClient;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueRenderer;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.foundation.utility.Iterate;
import com.simibubi.create.infrastructure.config.CClient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Port of Create's LinkRenderer, in two parts (client only), like the port's {@link FilteringRenderer}:
 * <ul>
 * <li>the <b>hover boxes</b> ({@link #tick} / {@link #submit}): looking at a link shows the outline of the frequency
 * slot under the cursor and the "Frequency #1 / #2, click with item to set / replace" tip;</li>
 * <li>the <b>frequency items</b> ({@link Slots}, used by {@link RedstoneLinkRenderer}).</li>
 * </ul>
 * 26.1.2 / port: no Catnip outliner (boxes collected each client tick, drawn in {@link SubmitCustomGeometryEvent});
 * passive (not hovered) slots draw no outline. Ticks from its own subscriber, not CreateClient.
 */
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public class LinkRenderer {

	// Hover boxes

	private record Box(BlockPos pos, BlockState state, ValueBoxTransform transform, boolean empty) {
	}

	private static List<Box> boxes = List.of();

	@SubscribeEvent
	static void onClientTick(ClientTickEvent.Post event) {
		tick();
	}

	@SubscribeEvent
	static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
		submit(event);
	}

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		List<Box> found = new ArrayList<>();
		boxes = found;
		HitResult target = mc.hitResult;
		if (!(target instanceof BlockHitResult result) || mc.player == null)
			return;

		ClientLevel world = mc.level;
		if (world == null)
			return;
		BlockPos pos = result.getBlockPos();

		LinkBehaviour behaviour = BlockEntityBehaviour.get(world, pos, LinkBehaviour.TYPE);
		if (behaviour == null)
			return;

		Component freq1 = CreateLang.translateDirect("logistics.firstFrequency");
		Component freq2 = CreateLang.translateDirect("logistics.secondFrequency");

		for (boolean first : Iterate.trueAndFalse) {
			Component label = first ? freq1 : freq2;
			boolean hit = behaviour.testHit(first, target.getLocation());
			if (!hit)
				continue;

			ValueBoxTransform transform = first ? behaviour.firstSlot : behaviour.secondSlot;
			boolean empty = behaviour.getNetworkKey()
				.get(first)
				.getStack()
				.isEmpty();
			found.add(new Box(pos, world.getBlockState(pos), transform, empty));

			List<MutableComponent> tip = new ArrayList<>();
			tip.add(label.copy());
			tip.add(
				CreateLang.translateDirect(empty ? "logistics.filter.click_to_set" : "logistics.filter.click_to_replace"));
			ValueSettingsClient.INSTANCE.showHoverTip(tip);
		}
	}

	public static void submit(SubmitCustomGeometryEvent event) {
		List<Box> current = boxes;
		if (current.isEmpty())
			return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null)
			return;
		Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
		PoseStack ms = event.getPoseStack();

		for (Box box : current) {
			ms.pushPose();
			ms.translate(box.pos.getX() - camera.x, box.pos.getY() - camera.y, box.pos.getZ() - camera.z);
			box.transform.transform(mc.level, box.pos, box.state, ms);
			ms.scale(-2.01f, -2.01f, 2.01f);
			ms.translate(-8 / 16.0, -8 / 16.0, -.5 / 16.0);
			ScrollValueRenderer.submitOutline(event, ms,
				box.empty ? ScrollValueRenderer.OUTLINE_4PX_U : ScrollValueRenderer.OUTLINE_U);
			ms.popPose();
		}
	}

	// Frequency items

	private static class Slot {
		ValueBoxTransform transform;
		final ItemStackRenderState item = new ItemStackRenderState();
		boolean blockItem;
		float zNudge;
	}

	/**
	 * The two frequency items of a link, held in its render state: {@link #extract} in {@code extractRenderState},
	 * {@link #submit} in {@code submit} (Create's renderOnBlockEntity).
	 */
	public static class Slots {
		private final List<Slot> slots = new ArrayList<>();
		private Level level;
		private BlockPos pos = BlockPos.ZERO;
		private BlockState state = Blocks.AIR.defaultBlockState();

		public void extract(SmartBlockEntity be, ItemModelResolver resolver, Vec3 cameraPosition) {
			slots.clear();
			if (be == null || be.isRemoved() || be.getLevel() == null)
				return;
			float max = CClient.filterItemRenderDistance();
			if (cameraPosition.distanceToSqr(VecHelper.getCenterOf(be.getBlockPos())) > (max * max))
				return;
			LinkBehaviour behaviour = be.getBehaviour(LinkBehaviour.TYPE);
			if (behaviour == null)
				return;
			level = be.getLevel();
			pos = be.getBlockPos();
			state = be.getBlockState();

			for (boolean first : Iterate.trueAndFalse) {
				ItemStack stack = first ? behaviour.frequencyFirst.getStack() : behaviour.frequencyLast.getStack();
				if (stack.isEmpty())
					continue;
				Slot slot = new Slot();
				slot.transform = first ? behaviour.firstSlot : behaviour.secondSlot;
				resolver.updateForTopItem(slot.item, stack, ItemDisplayContext.FIXED, level, null, 0);
				slot.blockItem = slot.item.usesBlockLight();
				slot.zNudge = FilteringRenderer.customZOffset(stack.getItem());
				slots.add(slot);
			}
		}

		/** Create's ValueBoxRenderer.renderItemIntoValueBox for both slots. */
		public void submit(PoseStack ms, SubmitNodeCollector collector, int light) {
			for (Slot slot : slots) {
				ms.pushPose();
				slot.transform.transform(level, pos, state, ms);
				float scale = (!slot.blockItem ? .5f : 1f) + 1 / 64f;
				float zOffset = (!slot.blockItem ? -.15f : 0) + slot.zNudge;
				ms.scale(scale, scale, scale);
				ms.translate(0, 0, zOffset);
				slot.item.submit(ms, collector, light, OverlayTexture.NO_OVERLAY, 0);
				ms.popPose();
			}
		}
	}

}
