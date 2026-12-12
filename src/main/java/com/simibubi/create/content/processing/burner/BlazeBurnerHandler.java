package com.simibubi.create.content.processing.burner;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity.FuelType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * Port of Create's BlazeBurnerHandler: a thrown egg thrown at a burner is eaten as a little fuel, and a splash of
 * water puts out lit burners next to where it lands.
 * <p>
 * Port change: Create's own {@code blaze_munch} sound is not ported; vanilla's generic eating sound plays instead.
 */
@EventBusSubscriber(modid = Create.ID)
public class BlazeBurnerHandler {

	@SubscribeEvent
	public static void onThrowableImpact(ProjectileImpactEvent event) {
		thrownEggsGetEatenByBurner(event);
		splashExtinguishesBurner(event);
	}

	public static void thrownEggsGetEatenByBurner(ProjectileImpactEvent event) {
		Projectile projectile = event.getProjectile();
		if (!(projectile instanceof ThrownEgg))
			return;

		if (event.getRayTraceResult()
			.getType() != HitResult.Type.BLOCK)
			return;

		BlockEntity blockEntity = projectile.level()
			.getBlockEntity(BlockPos.containing(event.getRayTraceResult()
				.getLocation()));
		if (!(blockEntity instanceof BlazeBurnerBlockEntity heater))
			return;

		event.setCanceled(true);
		projectile.setDeltaMovement(Vec3.ZERO);
		projectile.discard();

		Level world = projectile.level();
		if (world.isClientSide())
			return;

		if (!heater.isCreative()) {
			if (heater.activeFuel != FuelType.SPECIAL) {
				heater.activeFuel = FuelType.NORMAL;
				heater.remainingBurnTime =
					Mth.clamp(heater.remainingBurnTime + 80, 0, BlazeBurnerBlockEntity.MAX_HEAT_CAPACITY);
				heater.updateBlockState();
				heater.notifyUpdate();
			}
		}

		world.playSound(null, heater.getBlockPos(), SoundEvents.GENERIC_EAT.value(), SoundSource.BLOCKS, 1, 1);
	}

	public static void splashExtinguishesBurner(ProjectileImpactEvent event) {
		Projectile projectile = event.getProjectile();
		if (projectile.level()
			.isClientSide())
			return;
		if (!(projectile instanceof AbstractThrownPotion entity))
			return;

		if (event.getRayTraceResult()
			.getType() != HitResult.Type.BLOCK)
			return;

		ItemStack stack = entity.getItem();
		PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
		if (potionContents != null && potionContents.is(Potions.WATER) && !potionContents.hasEffects()) {
			BlockHitResult result = (BlockHitResult) event.getRayTraceResult();
			Level world = entity.level();
			Direction face = result.getDirection();
			BlockPos pos = result.getBlockPos()
				.relative(face);

			extinguishLitBurners(world, pos);
			extinguishLitBurners(world, pos.relative(face.getOpposite()));

			for (Direction face1 : Direction.Plane.HORIZONTAL) {
				extinguishLitBurners(world, pos.relative(face1));
			}
		}
	}

	private static void extinguishLitBurners(Level world, BlockPos pos) {
		BlockState state = world.getBlockState(pos);
		if (state.is(AllBlocks.LIT_BLAZE_BURNER.get())) {
			world.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
				2.6F + (world.getRandom().nextFloat() - world.getRandom().nextFloat()) * 0.8F);
			world.setBlockAndUpdate(pos, AllBlocks.BLAZE_BURNER.get()
				.defaultBlockState());
		}
	}

}
