package com.simibubi.create.foundation.blockEntity.behaviour.scrollValue;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.Create;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsClient;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Port of Create's ScrollValueRenderer + the TextValueBox part of ValueBox: when the player looks at a block with
 * scroll values, each active one shows its value on its box (hovered: with Create's 6 px outline frame and the
 * "hold right-click to edit" tip).
 * <p>
 * 26.1.2 / port changes: Catnip's Outliner is not available, so the boxes are collected each client tick and drawn
 * in {@link SubmitCustomGeometryEvent} (outline icon from Create's {@code icons.png}, text through
 * {@code submitText} with Create's 8x outline). The outline does not chase / fade like Catnip's ChasingAABBOutline.
 * Icon boxes (Create's IconValueBox, for ScrollOptionBehaviour, M0) draw the selected option's icon through
 * {@link AllIcons#submit}. Not ported: bulk scrolling.
 */
public class ScrollValueRenderer {

	private static final Identifier ICON_ATLAS = Create.asResource("textures/gui/icons.png");
	/** AllIcons.VALUE_BOX_HOVER_6PX. */
	public static final int OUTLINE_U = 32;
	/** AllIcons.VALUE_BOX_HOVER_4PX (same row of the atlas, the next cell). */
	public static final int OUTLINE_4PX_U = 48;
	private static final int OUTLINE_V = 128;

	private record Box(BlockPos pos, BlockState state, ValueBoxTransform transform, Direction face, Component text,
		boolean highlight, @Nullable AllIcons icon) {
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
		Direction face = result.getDirection();
		boolean highlightFound = false;

		if (!(world.getBlockEntity(pos) instanceof SmartBlockEntity sbe))
			return;

		for (BlockEntityBehaviour blockEntityBehaviour : sbe.getAllBehaviours()) {
			if (!(blockEntityBehaviour instanceof ScrollValueBehaviour behaviour))
				continue;
			if (!behaviour.isActive())
				continue;

			ItemStack mainhandItem = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
			boolean clipboard = behaviour.bypassesInput(mainhandItem);
			boolean wrench = mainhandItem.getItem() instanceof WrenchItem || mainhandItem.is(Tags.Items.TOOLS_WRENCH);
			if (behaviour.needsWrench() && !wrench && !clipboard)
				continue;

			ValueBoxTransform transform = behaviour.getSlot();
			if (transform instanceof ValueBoxTransform.Sided sided)
				sided.fromSide(face);
			if (!transform.shouldRender(world, pos, sbe.getBlockState()))
				continue;

			boolean highlight = behaviour.testHit(target.getLocation()) && !clipboard && !highlightFound;
			AllIcons icon = behaviour instanceof ScrollOptionBehaviour<?> option ? option.getIconForSelected()
				.getIcon() : null;
			found.add(new Box(pos, sbe.getBlockState(), transform, face, Component.literal(behaviour.formatValue()),
				highlight, icon));

			if (!highlight)
				continue;

			highlightFound = true;
			List<MutableComponent> tip = new ArrayList<>();
			tip.add(behaviour.label.copy());
			tip.add(CreateLang.translateDirect("gui.value_settings.hold_to_edit"));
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

			if (box.highlight) {
				ms.pushPose();
				ms.scale(-2.01f, -2.01f, 2.01f);
				ms.translate(-8 / 16.0, -8 / 16.0, -.5 / 16.0);
				submitOutline(event, ms);
				ms.popPose();
			}

			float fontScale = -box.transform.getFontScale();
			ms.scale(fontScale, fontScale, fontScale);
			if (box.icon != null)
				submitIcon(event, ms, box.icon, box.transform.getOverrideColor());
			else
				submitText(event, ms, font, box.text, box.transform.getOverrideColor());
			ms.popPose();
		}
	}

	/** AllIcons.render: a full-bright 1x1 quad of the icon. */
	private static void submitOutline(SubmitCustomGeometryEvent event, PoseStack ms) {
		submitOutline(event, ms, OUTLINE_U);
	}

	/** The same quad for another icon of the outline row ({@code iconU} in pixels: 32 = 6px, 48 = 4px). */
	public static void submitOutline(SubmitCustomGeometryEvent event, PoseStack ms, int iconU) {
		float u1 = iconU / 256f;
		float u2 = (iconU + 16) / 256f;
		float v1 = OUTLINE_V / 256f;
		float v2 = (OUTLINE_V + 16) / 256f;
		int light = LightCoordsUtil.FULL_BRIGHT;
		event.getSubmitNodeCollector()
			.submitCustomGeometry(ms, RenderTypes.text(ICON_ATLAS), (pose, builder) -> {
				builder.addVertex(pose, 0, 0, 0)
					.setColor(255, 255, 255, 255)
					.setUv(u1, v1)
					.setLight(light);
				builder.addVertex(pose, 0, 1, 0)
					.setColor(255, 255, 255, 255)
					.setUv(u1, v2)
					.setLight(light);
				builder.addVertex(pose, 1, 1, 0)
					.setColor(255, 255, 255, 255)
					.setUv(u2, v2)
					.setLight(light);
				builder.addVertex(pose, 1, 0, 0)
					.setColor(255, 255, 255, 255)
					.setUv(u2, v1)
					.setLight(light);
			});
	}

	/** Create's ValueBox.drawString8x: outlined text at the current transform (item value box counts). */
	public static void submitCountText(SubmitCustomGeometryEvent event, PoseStack ms, Component text, int color) {
		event.getSubmitNodeCollector()
			.submitText(ms, 0, 0, text.getVisualOrderText(), false, Font.DisplayMode.NORMAL,
				LightCoordsUtil.FULL_BRIGHT, 0xFF000000 | color, 0, 0xFF333333);
	}

	/** Create's IconValueBox.renderContents. */
	static void submitIcon(SubmitCustomGeometryEvent event, PoseStack ms, AllIcons icon, int overrideColor) {
		float scale = 2 * 16;
		ms.scale(scale, scale, scale);
		ms.translate(-.5f, -.5f, 5 / 32f);
		icon.submit(event.getSubmitNodeCollector(), ms, overrideColor != -1 ? overrideColor : 0xFFFFFF);
	}

	/** Create's TextValueBox.renderContents. */
	static void submitText(SubmitCustomGeometryEvent event, PoseStack ms, Font font, Component text,
		int overrideColor) {
		float scale = 3;
		ms.scale(scale, scale, 1);
		ms.translate(-4, -3.75, 5);

		int stringWidth = font.width(text);
		float numberScale = (float) font.lineHeight / Math.max(stringWidth, 1);
		boolean singleDigit = stringWidth < 10;
		if (singleDigit)
			numberScale = numberScale / 2;
		float verticalMargin = (stringWidth - font.lineHeight) / 2f;

		ms.scale(numberScale, numberScale, numberScale);
		ms.translate(singleDigit ? stringWidth / 2 : 0, singleDigit ? -verticalMargin : verticalMargin, 0);

		boolean outline = overrideColor == -1;
		int color = outline ? 0xFFEDEDED : 0xFF000000 | overrideColor;
		event.getSubmitNodeCollector()
			.submitText(ms, 0, 0, text.getVisualOrderText(), false, Font.DisplayMode.NORMAL,
				LightCoordsUtil.FULL_BRIGHT, color, 0, outline ? 0xFF333333 : 0);
	}

}
