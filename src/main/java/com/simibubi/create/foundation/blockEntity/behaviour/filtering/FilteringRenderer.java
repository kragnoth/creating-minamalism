package com.simibubi.create.foundation.blockEntity.behaviour.filtering;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.simpleRelays.AbstractShaftBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsClient;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueRenderer;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Port of Create's FilteringRenderer, in two parts (client only):
 * <ul>
 * <li>the <b>hover box</b> ({@link #tick} / {@link #submit}): while the player looks at a block with a filter slot, the
 * slot shows Create's outline frame (6 px with an item in it, 4 px empty) when the cursor is on it, the amount label
 * for slots that show a count, and the \"click to set / replace\" tip above the hotbar;</li>
 * <li>the <b>item in the slot</b> ({@link Slots}, used by a block entity renderer): the filter item drawn into the
 * value box position on every side the slot is active on, within the {@code filterItemRenderDistance} config.</li>
 * </ul>
 * 26.1.2 / port changes: same approach as {@link ScrollValueRenderer} (no Catnip outliner: boxes are collected each
 * client tick and drawn in {@link SubmitCustomGeometryEvent}; the outline does not chase or fade and has no checkered
 * face texture); the item is rendered from an {@link ItemStackRenderState} in the FIXED context, extracted by the
 * block entity renderer. Not ported: sided filtering, flat contraption-controls items, filter-item sized boxes.
 */
public class FilteringRenderer {

	// Hover box

	private record Box(BlockPos pos, BlockState state, ValueBoxTransform transform, Direction face, boolean hit,
		boolean itemEmpty, boolean blockItem, Component count) {
	}

	private static List<Box> boxes = List.of();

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
		BlockState state = world.getBlockState(pos);

		if (mc.player.isShiftKeyDown())
			return;
		if (!(world.getBlockEntity(pos) instanceof SmartBlockEntity sbe))
			return;

		ItemStack mainhandItem = mc.player.getItemInHand(InteractionHand.MAIN_HAND);

		for (BlockEntityBehaviour b : sbe.getAllBehaviours()) {
			if (!(b instanceof FilteringBehaviour behaviour))
				continue;
			if (!behaviour.isActive())
				continue;
			if (behaviour.slotPositioning instanceof ValueBoxTransform.Sided sided)
				sided.fromSide(result.getDirection());
			if (!behaviour.slotPositioning.shouldRender(world, pos, state))
				continue;
			if (!behaviour.mayInteract(mc.player))
				continue;

			ItemStack filter = behaviour.getFilter();
			boolean showCount = behaviour.isCountVisible();
			boolean hit = behaviour.slotPositioning.testHit(world, pos, state, target.getLocation()
				.subtract(Vec3.atLowerCornerOf(pos)));
			boolean passive = !hit || behaviour.bypassesInput(mainhandItem);

			ItemStackRenderState probe = new ItemStackRenderState();
			mc.getItemModelResolver()
				.updateForTopItem(probe, filter, ItemDisplayContext.FIXED, world, null, 0);
			found.add(new Box(pos, state, behaviour.slotPositioning, result.getDirection(), !passive, filter.isEmpty(),
				probe.usesBlockLight(), behaviour.getCountLabelForValueBox()));

			if (!hit)
				continue;

			List<MutableComponent> tip = new ArrayList<>();
			tip.add(behaviour.getLabel()
				.copy());
			tip.add(behaviour.getTip());
			if (showCount)
				tip.add(behaviour.getAmountTip());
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
		Font font = mc.font;

		for (Box box : current) {
			if (box.transform instanceof ValueBoxTransform.Sided sided)
				sided.fromSide(box.face);

			ms.pushPose();
			ms.translate(box.pos.getX() - camera.x, box.pos.getY() - camera.y, box.pos.getZ() - camera.z);
			box.transform.transform(mc.level, box.pos, box.state, ms);

			if (box.hit) {
				ms.pushPose();
				ms.scale(-2.01f, -2.01f, 2.01f);
				ms.translate(-8 / 16.0, -8 / 16.0, -.5 / 16.0);
				ScrollValueRenderer.submitOutline(event, ms,
					box.itemEmpty ? ScrollValueRenderer.OUTLINE_4PX_U : ScrollValueRenderer.OUTLINE_U);
				ms.popPose();
			}

			String countText = box.count.getString();
			if (!countText.isEmpty()) {
				float fontScale = -box.transform.getFontScale();
				ms.scale(fontScale, fontScale, fontScale);
				submitCount(event, ms, font, box);
			}
			ms.popPose();
		}
	}

	/** Create's ItemValueBox.renderContents (without the filter-item placement). */
	private static void submitCount(SubmitCustomGeometryEvent event, PoseStack ms, Font font, Box box) {
		ms.translate(17.5, -5, 7);

		float scale = 1.5f;
		ms.translate(-font.width(box.count), 0, 0);

		if (box.itemEmpty) {
			ms.translate(-15, -1, -2.75);
			scale = 1.65f;
		} else {
			ms.translate(-7, 10, box.blockItem ? 10 + 1 / 4f : 0);
		}

		if (box.count.getString()
			.equals("*"))
			ms.translate(-1, 3, 0);

		ms.scale(scale, scale, scale);
		ScrollValueRenderer.submitCountText(event, ms, box.count, 0xEDEDED);
	}

	// Item in the slot

	/** One filter item to draw: where (a transform and side) and what. */
	private static class Slot {
		ValueBoxTransform transform;
		Direction side;
		final ItemStackRenderState item = new ItemStackRenderState();
		boolean blockItem;
		float zNudge;
	}

	/**
	 * The filter items a block entity shows, held in its render state: {@link #extract} in
	 * {@code extractRenderState}, {@link #submit} in {@code submit}.
	 */
	public static class Slots {
		private final List<Slot> slots = new ArrayList<>();
		private Level level;
		private BlockPos pos = BlockPos.ZERO;
		private BlockState state = Blocks.AIR.defaultBlockState();

		public void clear() {
			slots.clear();
		}

		/** Create's renderOnBlockEntity (the part that decides what to draw). */
		public void extract(SmartBlockEntity be, ItemModelResolver resolver, Vec3 cameraPosition) {
			slots.clear();
			if (be == null || be.isRemoved() || be.getLevel() == null)
				return;
			level = be.getLevel();
			pos = be.getBlockPos();
			state = be.getBlockState();

			for (BlockEntityBehaviour b : be.getAllBehaviours()) {
				if (!(b instanceof FilteringBehaviour behaviour))
					continue;

				float max = behaviour.getRenderDistance();
				if (cameraPosition.distanceToSqr(VecHelper.getCenterOf(pos)) > (max * max))
					continue;
				if (!behaviour.isActive())
					continue;

				ValueBoxTransform transform = behaviour.slotPositioning;
				if (transform instanceof ValueBoxTransform.Sided sided) {
					Direction previous = sided.getSide();
					for (Direction d : Direction.values()) {
						ItemStack filter = behaviour.getFilter(d);
						if (filter.isEmpty())
							continue;
						sided.fromSide(d);
						if (!transform.shouldRender(level, pos, state))
							continue;
						add(resolver, transform, d, filter);
					}
					sided.fromSide(previous);
				} else if (!behaviour.getFilter()
					.isEmpty() && transform.shouldRender(level, pos, state)) {
					add(resolver, transform, null, behaviour.getFilter());
				}
			}
		}

		private void add(ItemModelResolver resolver, ValueBoxTransform transform, Direction side, ItemStack filter) {
			Slot slot = new Slot();
			slot.transform = transform;
			slot.side = side;
			resolver.updateForTopItem(slot.item, filter, ItemDisplayContext.FIXED, level, null, 0);
			slot.blockItem = slot.item.usesBlockLight();
			slot.zNudge = customZOffset(filter.getItem());
			slots.add(slot);
		}

		/** Create's ValueBoxRenderer.renderItemIntoValueBox for every slot. */
		public void submit(PoseStack ms, SubmitNodeCollector collector, int light) {
			for (Slot slot : slots) {
				if (slot.transform instanceof ValueBoxTransform.Sided sided && slot.side != null)
					sided.fromSide(slot.side);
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

	/** Create's ValueBoxRenderer.customZOffset: thin items that would poke out of the box. */
	@SuppressWarnings("deprecation")
	private static float customZOffset(Item item) {
		float nudge = -.1f;
		if (item instanceof BlockItem blockItem) {
			Block block = blockItem.getBlock();
			if (block instanceof AbstractShaftBlock)
				return nudge;
			if (block instanceof FenceBlock)
				return nudge;
			if (block.builtInRegistryHolder()
				.is(BlockTags.BUTTONS))
				return nudge;
			if (block == Blocks.END_ROD)
				return nudge;
		}
		return 0;
	}

}
