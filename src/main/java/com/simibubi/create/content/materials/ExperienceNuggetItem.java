package com.simibubi.create.content.materials;

import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's ExperienceNuggetItem ("Nugget of Experience", dropped by crushed ores): right-click turns it into
 * experience, 3 points per nugget; the whole stack unless sneaking (then one), thrown as orbs in front of the player.
 * 26.1.2: {@code use} returns an {@link InteractionResult}; the unused first orb position of Create is dropped.
 */
public class ExperienceNuggetItem extends Item {

	public ExperienceNuggetItem(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack itemInHand = player.getItemInHand(hand);
		if (level.isClientSide()) {
			level.playSound(player, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, .5f,
				1);
			return InteractionResult.CONSUME;
		}

		int amountUsed = player.isShiftKeyDown() ? 1 : itemInHand.getCount();
		int total = Mth.ceil(3f * amountUsed);
		int maxOrbs = amountUsed == 1 ? 1 : 5;
		int valuePer = Math.max(1, 1 + total / maxOrbs);

		for (int i = 0; i < maxOrbs; i++) {
			int value = Math.min(valuePer, total - i * valuePer);
			if (value == 0)
				continue;

			Vec3 offset = VecHelper.offsetRandomly(Vec3.ZERO, level.getRandom(), 1)
				.normalize();
			Vec3 look = player.getLookAngle();
			Vec3 motion = look.scale(0.2)
				.add(0, 0.2, 0)
				.add(offset.scale(.1));
			Vec3 cross = look.cross(VecHelper.rotate(new Vec3(-.75f, 0, 0), -player.getYRot(), Axis.Y));

			Vec3 global = player.getEyePosition()
				.add(look.scale(.5f))
				.add(cross);
			ExperienceOrb xp = new ExperienceOrb(level, global.x, global.y, global.z, value);
			xp.setDeltaMovement(motion);
			level.addFreshEntity(xp);
		}

		itemInHand.shrink(amountUsed);
		return InteractionResult.SUCCESS;
	}

}
