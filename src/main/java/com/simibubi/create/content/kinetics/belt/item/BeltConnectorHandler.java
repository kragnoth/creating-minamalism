package com.simibubi.create.content.kinetics.belt.item;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BeltConnectorHandler (client): while holding a belt connector with a first shaft chosen, dust
 * particles trace where the belt would run to the shaft (or block) being looked at, green if it can connect and red
 * if not; with nothing targeted the first shaft sparkles. Same rules and colours as Create.
 * <p>
 * 26.1.2: {@link DustParticleOptions} takes a packed RGB colour.
 */
public class BeltConnectorHandler {

	private static final int VALID = rgb(.3f, .9f, .5f);
	private static final int INVALID = rgb(.9f, .3f, .5f);

	public static void tick() {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		Level level = mc.level;

		if (player == null || level == null)
			return;
		if (mc.screen != null)
			return;

		RandomSource random = level.getRandom();

		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack heldItem = player.getItemInHand(hand);

			if (!heldItem.is(AllItems.BELT_CONNECTOR.get()))
				continue;
			if (!heldItem.has(AllDataComponents.BELT_FIRST_SHAFT))
				continue;

			BlockPos first = heldItem.get(AllDataComponents.BELT_FIRST_SHAFT);
			if (first == null || !level.getBlockState(first)
				.hasProperty(BlockStateProperties.AXIS))
				continue;
			Axis axis = level.getBlockState(first)
				.getValue(BlockStateProperties.AXIS);

			HitResult rayTrace = mc.hitResult;
			if (!(rayTrace instanceof BlockHitResult blockHit) || rayTrace.getType() == HitResult.Type.MISS) {
				if (random.nextInt(50) == 0) {
					level.addParticle(new DustParticleOptions(VALID, 1), first.getX() + .5f + randomOffset(random, .25f),
						first.getY() + .5f + randomOffset(random, .25f), first.getZ() + .5f + randomOffset(random, .25f),
						0, 0, 0);
				}
				return;
			}

			BlockPos selected = blockHit.getBlockPos();

			if (level.getBlockState(selected)
				.canBeReplaced())
				return;
			if (!ShaftBlock.isShaft(level.getBlockState(selected)))
				selected = selected.relative(blockHit.getDirection());
			if (!selected.closerThan(first, AllConfigs.MAX_BELT_LENGTH.get()))
				return;

			boolean canConnect =
				BeltConnectorItem.validateAxis(level, selected) && BeltConnectorItem.canConnect(level, first, selected);

			Vec3 start = Vec3.atLowerCornerOf(first);
			Vec3 end = Vec3.atLowerCornerOf(selected);
			Vec3 actualDiff = end.subtract(start);
			end = end.subtract(axis.choose(actualDiff.x, 0, 0), axis.choose(0, actualDiff.y, 0),
				axis.choose(0, 0, actualDiff.z));
			Vec3 diff = end.subtract(start);

			double x = Math.abs(diff.x);
			double y = Math.abs(diff.y);
			double z = Math.abs(diff.z);
			float length = (float) Math.max(x, Math.max(y, z));
			Vec3 step = diff.normalize();

			int sames = ((x == y) ? 1 : 0) + ((y == z) ? 1 : 0) + ((z == x) ? 1 : 0);
			if (sames == 0) {
				List<Vec3> validDiffs = new ArrayList<>();
				for (int i = -1; i <= 1; i++)
					for (int j = -1; j <= 1; j++)
						for (int k = -1; k <= 1; k++) {
							if (axis.choose(i, j, k) != 0)
								continue;
							if (axis == Axis.Y && i != 0 && k != 0)
								continue;
							if (i == 0 && j == 0 && k == 0)
								continue;
							validDiffs.add(new Vec3(i, j, k));
						}
				Vec3 closestDiff = validDiffs.getFirst();
				double closest = Double.MAX_VALUE;
				for (Vec3 validDiff : validDiffs) {
					double distanceTo = step.distanceTo(validDiff);
					if (distanceTo < closest) {
						closest = distanceTo;
						closestDiff = validDiff;
					}
				}
				step = closestDiff;
			}

			if (axis == Axis.Y && step.x != 0 && step.z != 0)
				return;

			step = new Vec3(Math.signum(step.x), Math.signum(step.y), Math.signum(step.z));
			int color = canConnect ? VALID : INVALID;
			for (float f = 0; f < length; f += .0625f) {
				Vec3 position = start.add(step.scale(f));
				if (random.nextInt(10) == 0)
					level.addParticle(new DustParticleOptions(color, 1), position.x + .5f, position.y + .5f,
						position.z + .5f, 0, 0, 0);
			}

			return;
		}
	}

	private static float randomOffset(RandomSource random, float range) {
		return (random.nextFloat() - .5f) * 2 * range;
	}

	private static int rgb(float r, float g, float b) {
		return (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255);
	}

}
