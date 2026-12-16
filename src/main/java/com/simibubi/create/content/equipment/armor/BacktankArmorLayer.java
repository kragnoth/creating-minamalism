package com.simibubi.create.content.equipment.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.level.Level;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Port of Create's BacktankArmorLayer (E1): a worn backtank is drawn on the wearer's back as the backtank block model
 * (facing south), with its cogs spinning and the shaft input nub, on every humanoid renderer (players, armor stands,
 * zombies, ...) like Create's {@code registerOnAll}. 26.1.2 submit API; offsets as in Create / Create-Fly.
 * <p>
 * Port: the enchantment glint over the worn backtank is not drawn yet.
 */
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public class BacktankArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<? super S>> extends RenderLayer<S, M> {

	public BacktankArmorLayer(RenderLayerParent<S, M> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack ms, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
		if (state.pose == Pose.SLEEPING || !(state.chestEquipment.getItem() instanceof BacktankItem item))
			return;

		boolean netherite = item.getBlock() == AllBlocks.NETHERITE_BACKTANK.get();
		BlockStateModelPart body = (netherite ? AllPartialModels.NETHERITE_BACKTANK_BODY
			: AllPartialModels.COPPER_BACKTANK_BODY).get();
		BlockStateModelPart cogs = (netherite ? AllPartialModels.NETHERITE_BACKTANK_COGS
			: AllPartialModels.COPPER_BACKTANK_COGS).get();
		BlockStateModelPart nob = (netherite ? AllPartialModels.NETHERITE_BACKTANK_SHAFT
			: AllPartialModels.COPPER_BACKTANK_SHAFT).get();

		ms.pushPose();
		getParentModel().body.translateAndRotate(ms);
		ms.translate(-0.5f, 0.625f, 1.0f);
		ms.scale(1, -1, -1);

		// the block model facing south (blockstate y = 180)
		ms.pushPose();
		centeredY(ms, 180);
		KineticBlockEntityRenderer.submitPart(ms, collector, body, light);
		ms.popPose();

		// Create: center().rotateYDegrees(180).uncenter().translate(0, 6.5 / 16, 11 / 16)
		//   .rotate(rad(2 * renderTime % 360), EAST).translate(0, -6.5 / 16, -11 / 16)
		ms.pushPose();
		centeredY(ms, 180);
		ms.translate(0, 6.5f / 16, 11f / 16);
		ms.mulPose(Axis.XP.rotationDegrees(2 * renderTime() % 360));
		ms.translate(0, -6.5f / 16, -11f / 16);
		KineticBlockEntityRenderer.submitPart(ms, collector, cogs, light);
		ms.popPose();

		// Create: the shaft input, moved down 3 / 16
		ms.pushPose();
		ms.translate(0, -3f / 16, 0);
		KineticBlockEntityRenderer.submitPart(ms, collector, nob, light);
		ms.popPose();

		ms.popPose();
	}

	private static void centeredY(PoseStack ms, float degrees) {
		ms.translate(.5f, .5f, .5f);
		ms.mulPose(Axis.YP.rotationDegrees(degrees));
		ms.translate(-.5f, -.5f, -.5f);
	}

	private static float renderTime() {
		Minecraft mc = Minecraft.getInstance();
		Level level = mc.level;
		if (level == null)
			return 0;
		return KineticBlockEntityRenderer.getRenderTime(level, mc.getDeltaTracker()
			.getGameTimeDeltaPartialTick(false));
	}

	// ---- registration: every humanoid renderer (Create: BacktankArmorLayer.registerOnAll)

	@SubscribeEvent
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public static void addLayers(EntityRenderersEvent.AddLayers event) {
		for (PlayerModelType skin : event.getSkins()) {
			AvatarRenderer<?> renderer = event.getPlayerRenderer(skin);
			if (renderer != null)
				renderer.addLayer(new BacktankArmorLayer(renderer));
		}
		for (EntityType<?> type : event.getEntityTypes()) {
			EntityRenderer<?, ?> renderer = event.getRenderer(type);
			if (renderer instanceof LivingEntityRenderer living && living.getModel() instanceof HumanoidModel)
				living.addLayer(new BacktankArmorLayer(living));
		}
	}
}
