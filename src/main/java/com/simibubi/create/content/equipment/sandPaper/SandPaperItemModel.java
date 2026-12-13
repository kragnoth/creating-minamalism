package com.simibubi.create.content.equipment.sandPaper;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Item model type {@code create:sand_paper} (client only): draws the paper with its normal model and, while it is
 * polishing something, the polished item on top of it, bobbing as the sandpaper is used.
 * <p>
 * Port of Create's SandPaperItemRenderer. 26.1.2 / port changes: item models are {@link ItemModel}s that fill an
 * {@link ItemStackRenderState}; the polished item is resolved into a second render state and drawn by a special
 * layer ({@link PolishingRenderer}) that puts it into the paper's display transform. Not ported: the sideways
 * first-person tilt while using (vanilla's eating animation already moves the item) and Create's JEI animation mode
 * ({@code SAND_PAPER_JEI}).
 */
public class SandPaperItemModel implements ItemModel {

	private final ItemModel base;
	private final ItemTransforms transforms;

	private SandPaperItemModel(ItemModel base, ItemTransforms transforms) {
		this.base = base;
		this.transforms = transforms;
	}

	@Override
	public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
		ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
		output.appendModelIdentityElement(this);
		base.update(output, item, resolver, displayContext, level, owner, seed);

		SandPaperItemComponent polishing = item.get(AllDataComponents.SAND_PAPER_POLISHING.get());
		if (polishing == null || polishing.item()
			.isEmpty())
			return;

		ItemStackRenderState polished = new ItemStackRenderState();
		resolver.updateForTopItem(polished, polishing.item(), ItemDisplayContext.GUI, level, owner, seed);
		if (polished.isEmpty())
			return;

		// Create: "reverse bobbing" of the item while the sandpaper is in use
		float time = SandPaperItem.USE_DURATION;
		LivingEntity user = owner == null ? null : owner.asLivingEntity();
		if (user != null && user.isUsingItem())
			time = user.getUseItemRemainingTicks() - AnimationTickHolder.getPartialTicks() + 1.0F;

		output.setAnimated();
		ItemStackRenderState.LayerRenderState layer = output.newLayer();
		layer.setItemTransform(transforms.getTransform(displayContext));
		layer.setupSpecialModel(PolishingRenderer.INSTANCE, new Polishing(polished, displayContext, time));
	}

	private record Polishing(ItemStackRenderState item, ItemDisplayContext context, float time) {
	}

	/** Draws the polished item in the (already display-transformed) space of the paper. */
	private enum PolishingRenderer implements SpecialModelRenderer<Polishing> {
		INSTANCE;

		@Override
		public void submit(@Nullable Polishing polishing, PoseStack poseStack, SubmitNodeCollector collector,
			int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
			if (polishing == null)
				return;
			boolean gui = polishing.context == ItemDisplayContext.GUI;

			poseStack.pushPose();
			// The layer's transform ends with a (-.5, -.5, -.5) shift to the model corner; Create's frame is centred
			poseStack.translate(.5f, .5f, .5f);

			if (gui) {
				poseStack.translate(0.0F, .2f, 1.0F);
				poseStack.scale(.75f, .75f, .75f);
			} else {
				int modifier = polishing.context.leftHand() ? -1 : 1;
				poseStack.mulPose(Axis.YP.rotationDegrees(modifier * 40));
			}

			if (polishing.time / (float) SandPaperItem.USE_DURATION < 0.8F) {
				float bobbing = -Mth.abs(Mth.cos(polishing.time / 4.0F * (float) Math.PI) * 0.1F);
				if (gui)
					poseStack.translate(bobbing, bobbing, 0.0F);
				else
					poseStack.translate(0.0f, bobbing, 0.0F);
			}

			polishing.item.submit(poseStack, collector, lightCoords, overlayCoords, outlineColor);
			poseStack.popPose();
		}

		@Override
		public void getExtents(Consumer<Vector3fc> output) {
		}

		@Override
		public @Nullable Polishing extractArgument(ItemStack stack) {
			return null;
		}
	}

	/** {@code {"type": "create:sand_paper", "model": "create:item/sand_paper"}} in an item definition. */
	public record Unbaked(Identifier model) implements ItemModel.Unbaked {

		public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(
			i -> i.group(Identifier.CODEC.fieldOf("model")
				.forGetter(Unbaked::model))
				.apply(i, Unbaked::new));

		@Override
		public MapCodec<Unbaked> type() {
			return MAP_CODEC;
		}

		@Override
		public void resolveDependencies(ResolvableModel.Resolver resolver) {
			resolver.markDependency(model);
		}

		@Override
		public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
			ItemModel base = new CuboidItemModelWrapper.Unbaked(model, Optional.empty(), List.of()).bake(context, transformation);
			ItemTransforms transforms = context.blockModelBaker()
				.getModel(model)
				.getTopTransforms();
			return new SandPaperItemModel(base, transforms);
		}
	}

}
