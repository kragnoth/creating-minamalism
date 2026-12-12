package com.simibubi.create.content.kinetics.fan.processing;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.Create;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.gauge.GaugeBlockEntity;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.foundation.recipe.RecipeApplier;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.content.processing.burner.LitBlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.LitBlazeBurnerBlock.FlameType;
import com.simibubi.create.foundation.damageTypes.CreateDamageSources;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Port of Create's AllFanProcessingTypes: blasting (lava), haunting (soul fire / soul campfire), smoking (fire /
 * campfire) and splashing (water), registered in {@code create:fan_processing_type} with Create's ids and
 * priorities.
 * <p>
 * Port changes: vanilla recipes are looked up through the server's
 * recipe manager (26.1.2: recipes are server-only); horse haunting uses vanilla's {@code convertTo}; fan damage
 * uses Create's datapack damage types {@code create:fan_fire} / {@code create:fan_lava}.
 */
public class AllFanProcessingTypes {

	public static final DeferredRegister<FanProcessingType> REGISTER =
		DeferredRegister.create(CreateRegistries.FAN_PROCESSING_TYPE, Create.ID);

	public static final DeferredHolder<FanProcessingType, BlastingType> BLASTING = REGISTER.register("blasting", BlastingType::new);
	public static final DeferredHolder<FanProcessingType, HauntingType> HAUNTING = REGISTER.register("haunting", HauntingType::new);
	public static final DeferredHolder<FanProcessingType, SmokingType> SMOKING = REGISTER.register("smoking", SmokingType::new);
	public static final DeferredHolder<FanProcessingType, SplashingType> SPLASHING = REGISTER.register("splashing", SplashingType::new);

	// Create's AllBlockTags / AllFluidTags catalysts
	public static final TagKey<Block> BLASTING_BLOCKS = blockTag("fan_processing_catalysts/blasting");
	public static final TagKey<Block> HAUNTING_BLOCKS = blockTag("fan_processing_catalysts/haunting");
	public static final TagKey<Block> SMOKING_BLOCKS = blockTag("fan_processing_catalysts/smoking");
	public static final TagKey<Block> SPLASHING_BLOCKS = blockTag("fan_processing_catalysts/splashing");
	public static final TagKey<Fluid> BLASTING_FLUIDS = fluidTag("fan_processing_catalysts/blasting");
	public static final TagKey<Fluid> HAUNTING_FLUIDS = fluidTag("fan_processing_catalysts/haunting");
	public static final TagKey<Fluid> SMOKING_FLUIDS = fluidTag("fan_processing_catalysts/smoking");
	public static final TagKey<Fluid> SPLASHING_FLUIDS = fluidTag("fan_processing_catalysts/splashing");

	public static final ResourceKey<DamageType> FAN_FIRE = ResourceKey.create(Registries.DAMAGE_TYPE, Create.asResource("fan_fire"));
	public static final ResourceKey<DamageType> FAN_LAVA = ResourceKey.create(Registries.DAMAGE_TYPE, Create.asResource("fan_lava"));

	private static TagKey<Block> blockTag(String path) {
		return TagKey.create(Registries.BLOCK, Create.asResource(path));
	}

	private static TagKey<Fluid> fluidTag(String path) {
		return TagKey.create(Registries.FLUID, Create.asResource(path));
	}

	/** Create's AllFanProcessingTypes.parseLegacy: old upper-case names, then registry ids. */
	public static @Nullable FanProcessingType parseLegacy(String str) {
		return switch (str) {
			case "BLASTING" -> BLASTING.get();
			case "HAUNTING" -> HAUNTING.get();
			case "SMOKING" -> SMOKING.get();
			case "SPLASHING" -> SPLASHING.get();
			default -> FanProcessingType.parse(str);
		};
	}

	static DamageSource damage(Level level, ResourceKey<DamageType> key) {
		return new DamageSource(level.registryAccess()
			.lookupOrThrow(Registries.DAMAGE_TYPE)
			.getOrThrow(key), null, null);
	}

	/** Create's AllRecipeTypes.CAN_BE_AUTOMATED. */
	static boolean canBeAutomated(RecipeHolder<?> holder) {
		return !holder.id()
			.identifier()
			.getPath()
			.endsWith("_manual_only");
	}

	static <T extends AbstractCookingRecipe> Optional<RecipeHolder<T>> vanilla(RecipeType<T> type, ItemStack stack,
		Level level) {
		if (!(level instanceof ServerLevel serverLevel))
			return Optional.empty();
		return serverLevel.recipeAccess()
			.getRecipeFor(type, new SingleRecipeInput(stack), level)
			.filter(AllFanProcessingTypes::canBeAutomated);
	}

	static <R extends ProcessingRecipe<SingleRecipeInput, ?>> Optional<R> create(RecipeType<R> type, ItemStack stack,
		Level level) {
		SingleRecipeInput input = new SingleRecipeInput(stack);
		return CreateRecipeAccess.<SingleRecipeInput, R>byType(level, type)
			.stream()
			.filter(AllFanProcessingTypes::canBeAutomated)
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.findFirst();
	}

	static Vec3 offsetRandomly(RandomSource r, float radius) {
		return VecHelper.offsetRandomly(Vec3.ZERO, r, radius);
	}

	static boolean isUnlitCampfire(BlockState blockState) {
		return blockState.is(BlockTags.CAMPFIRES) && blockState.hasProperty(CampfireBlock.LIT)
			&& !blockState.getValue(CampfireBlock.LIT);
	}

	public static class BlastingType implements FanProcessingType {
		@Override
		public boolean isValidAt(Level level, BlockPos pos) {
			FluidState fluidState = level.getFluidState(pos);
			if (fluidState.is(BLASTING_FLUIDS))
				return true;
			BlockState blockState = level.getBlockState(pos);
			if (!blockState.is(BLASTING_BLOCKS))
				return false;
			return !blockState.hasProperty(BlazeBurnerBlock.HEAT_LEVEL)
				|| blockState.getValue(BlazeBurnerBlock.HEAT_LEVEL)
					.isAtLeast(HeatLevel.FADING);
		}

		@Override
		public int getPriority() {
			return 100;
		}

		@Override
		public boolean canProcess(ItemStack stack, Level level) {
			if (vanilla(RecipeType.SMELTING, stack, level).isPresent())
				return true;
			if (vanilla(RecipeType.BLASTING, stack, level).isPresent())
				return true;
			// Create: anything not fire resistant burns up (26.1.2: DAMAGE_RESISTANT replaced FIRE_RESISTANT)
			return !stack.has(DataComponents.DAMAGE_RESISTANT);
		}

		@Override
		public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
			Optional<? extends RecipeHolder<? extends AbstractCookingRecipe>> smokingRecipe =
				vanilla(RecipeType.SMOKING, stack, level);
			Optional<? extends RecipeHolder<? extends AbstractCookingRecipe>> smeltingRecipe =
				vanilla(RecipeType.SMELTING, stack, level);
			if (smeltingRecipe.isEmpty())
				smeltingRecipe = vanilla(RecipeType.BLASTING, stack, level);

			if (smeltingRecipe.isPresent()) {
				SingleRecipeInput input = new SingleRecipeInput(stack.copyWithCount(1));
				if (smokingRecipe.isEmpty() || !ItemStack.isSameItem(smokingRecipe.get()
					.value()
					.assemble(input),
					smeltingRecipe.get()
						.value()
						.assemble(input)))
					return RecipeApplier.applyRecipeOn(level, stack, smeltingRecipe.get()
						.value());
			}

			return Collections.emptyList();
		}

		@Override
		public void spawnProcessingParticles(Level level, Vec3 pos) {
			if (level.getRandom()
				.nextInt(8) != 0)
				return;
			level.addParticle(ParticleTypes.LARGE_SMOKE, pos.x, pos.y + .25f, pos.z, 0, 1 / 16f, 0);
		}

		@Override
		public void morphAirFlow(AirFlowParticleAccess particleAccess, RandomSource random) {
			particleAccess.setColor(GaugeBlockEntity.mixColors(0xFF4400, 0xFF8855, random.nextFloat()));
			particleAccess.setAlpha(.5f);
			if (random.nextFloat() < 1 / 32f)
				particleAccess.spawnExtraParticle(ParticleTypes.FLAME, .25f);
			if (random.nextFloat() < 1 / 16f)
				particleAccess.spawnExtraParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LAVA.defaultBlockState()), .25f);
		}

		@Override
		public void affectEntity(Entity entity, Level level) {
			if (level.isClientSide())
				return;
			if (!entity.fireImmune()) {
				entity.igniteForSeconds(10);
				CreateDamageSources.hurt(entity, damage(level, FAN_LAVA), 4);
			}
		}
	}

	public static class HauntingType implements FanProcessingType {
		@Override
		public boolean isValidAt(Level level, BlockPos pos) {
			FluidState fluidState = level.getFluidState(pos);
			if (fluidState.is(HAUNTING_FLUIDS))
				return true;
			BlockState blockState = level.getBlockState(pos);
			if (!blockState.is(HAUNTING_BLOCKS) || isUnlitCampfire(blockState))
				return false;
			return !blockState.hasProperty(LitBlazeBurnerBlock.FLAME_TYPE)
				|| blockState.getValue(LitBlazeBurnerBlock.FLAME_TYPE) == FlameType.SOUL;
		}

		@Override
		public int getPriority() {
			return 300;
		}

		@Override
		public boolean canProcess(ItemStack stack, Level level) {
			return create(AllRecipeTypes.HAUNTING.<HauntingRecipe>type(), stack, level).isPresent();
		}

		@Override
		public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
			return create(AllRecipeTypes.HAUNTING.<HauntingRecipe>type(), stack, level)
				.map(r -> RecipeApplier.applyRecipeOn(level, stack, r, true))
				.orElse(null);
		}

		@Override
		public void spawnProcessingParticles(Level level, Vec3 pos) {
			RandomSource random = level.getRandom();
			if (random.nextInt(8) != 0)
				return;
			pos = pos.add(offsetRandomly(random, 1).multiply(1, 0.05f, 1)
				.normalize()
				.scale(0.15f));
			level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + .45f, pos.z, 0, 0, 0);
			if (random.nextInt(2) == 0)
				level.addParticle(ParticleTypes.SMOKE, pos.x, pos.y + .25f, pos.z, 0, 0, 0);
		}

		@Override
		public void morphAirFlow(AirFlowParticleAccess particleAccess, RandomSource random) {
			particleAccess.setColor(GaugeBlockEntity.mixColors(0x0, 0x126568, random.nextFloat()));
			particleAccess.setAlpha(1f);
			if (random.nextFloat() < 1 / 128f)
				particleAccess.spawnExtraParticle(ParticleTypes.SOUL_FIRE_FLAME, .125f);
			if (random.nextFloat() < 1 / 32f)
				particleAccess.spawnExtraParticle(ParticleTypes.SMOKE, .125f);
		}

		@Override
		public void affectEntity(Entity entity, Level level) {
			if (level.isClientSide()) {
				if (entity instanceof Horse) {
					RandomSource random = level.getRandom();
					Vec3 p = entity.position();
					Vec3 v = p.add(0, 0.5f, 0)
						.add(offsetRandomly(random, 1).multiply(1, 0.2f, 1)
							.normalize()
							.scale(1f));
					level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, v.x, v.y, v.z, 0, 0.1f, 0);
					if (random.nextInt(3) == 0)
						level.addParticle(ParticleTypes.LARGE_SMOKE, p.x, p.y + .5f, p.z, (random.nextFloat() - .5f) * .5f,
							0.1f, (random.nextFloat() - .5f) * .5f);
				}
				return;
			}

			if (entity instanceof LivingEntity livingEntity) {
				livingEntity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
				livingEntity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 1, false, false));
			}
			if (entity instanceof Horse horse && level instanceof ServerLevel serverLevel) {
				int progress = horse.getPersistentData()
					.getIntOr("CreateHaunting", 0);
				if (progress < 100) {
					if (progress % 10 == 0)
						level.playSound(null, entity.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 1f,
							1.5f * progress / 100f);
					horse.getPersistentData()
						.putInt("CreateHaunting", progress + 1);
					return;
				}

				level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.NEUTRAL,
					1.25f, 0.65f);
				ItemStack armor = horse.getItemBySlot(EquipmentSlot.BODY);
				if (!armor.isEmpty()) {
					horse.spawnAtLocation(serverLevel, armor.copy());
					horse.setItemSlot(EquipmentSlot.BODY, ItemStack.EMPTY);
				}
				// 26.1.2: vanilla conversion keeps name, age, health etc. (Create copied the horse's NBT)
				horse.convertTo(EntityType.SKELETON_HORSE, ConversionParams.single(horse, false, false), skeleton -> {});
			}
		}
	}

	public static class SmokingType implements FanProcessingType {
		@Override
		public boolean isValidAt(Level level, BlockPos pos) {
			FluidState fluidState = level.getFluidState(pos);
			if (fluidState.is(SMOKING_FLUIDS))
				return true;
			BlockState blockState = level.getBlockState(pos);
			if (!blockState.is(SMOKING_BLOCKS) || isUnlitCampfire(blockState))
				return false;
			if (blockState.hasProperty(LitBlazeBurnerBlock.FLAME_TYPE)
				&& blockState.getValue(LitBlazeBurnerBlock.FLAME_TYPE) != FlameType.REGULAR)
				return false;
			return !blockState.hasProperty(BlazeBurnerBlock.HEAT_LEVEL)
				|| blockState.getValue(BlazeBurnerBlock.HEAT_LEVEL) == HeatLevel.SMOULDERING;
		}

		@Override
		public int getPriority() {
			return 200;
		}

		@Override
		public boolean canProcess(ItemStack stack, Level level) {
			return vanilla(RecipeType.SMOKING, stack, level).isPresent();
		}

		@Override
		public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
			return vanilla(RecipeType.SMOKING, stack, level).map(RecipeHolder::value)
				.map(r -> RecipeApplier.applyRecipeOn(level, stack, r))
				.orElse(null);
		}

		@Override
		public void spawnProcessingParticles(Level level, Vec3 pos) {
			if (level.getRandom()
				.nextInt(8) != 0)
				return;
			level.addParticle(ParticleTypes.POOF, pos.x, pos.y + .25f, pos.z, 0, 1 / 16f, 0);
		}

		@Override
		public void morphAirFlow(AirFlowParticleAccess particleAccess, RandomSource random) {
			particleAccess.setColor(GaugeBlockEntity.mixColors(0x0, 0x555555, random.nextFloat()));
			particleAccess.setAlpha(1f);
			if (random.nextFloat() < 1 / 32f)
				particleAccess.spawnExtraParticle(ParticleTypes.SMOKE, .125f);
			if (random.nextFloat() < 1 / 32f)
				particleAccess.spawnExtraParticle(ParticleTypes.LARGE_SMOKE, .125f);
		}

		@Override
		public void affectEntity(Entity entity, Level level) {
			if (level.isClientSide())
				return;
			if (!entity.fireImmune()) {
				entity.igniteForSeconds(2);
				CreateDamageSources.hurt(entity, damage(level, FAN_FIRE), 2);
			}
		}
	}

	public static class SplashingType implements FanProcessingType {
		@Override
		public boolean isValidAt(Level level, BlockPos pos) {
			FluidState fluidState = level.getFluidState(pos);
			if (fluidState.is(SPLASHING_FLUIDS))
				return true;
			return level.getBlockState(pos)
				.is(SPLASHING_BLOCKS);
		}

		@Override
		public int getPriority() {
			return 400;
		}

		@Override
		public boolean canProcess(ItemStack stack, Level level) {
			return create(AllRecipeTypes.SPLASHING.<SplashingRecipe>type(), stack, level).isPresent();
		}

		@Override
		public @Nullable List<ItemStack> process(ItemStack stack, Level level) {
			return create(AllRecipeTypes.SPLASHING.<SplashingRecipe>type(), stack, level)
				.map(r -> RecipeApplier.applyRecipeOn(level, stack, r, true))
				.orElse(null);
		}

		@Override
		public void spawnProcessingParticles(Level level, Vec3 pos) {
			RandomSource random = level.getRandom();
			if (random.nextInt(8) != 0)
				return;
			level.addParticle(new DustParticleOptions(0x0055FF, 1), pos.x + (random.nextFloat() - .5f) * .5f, pos.y + .5f,
				pos.z + (random.nextFloat() - .5f) * .5f, 0, 1 / 8f, 0);
			level.addParticle(ParticleTypes.SPIT, pos.x + (random.nextFloat() - .5f) * .5f, pos.y + .5f,
				pos.z + (random.nextFloat() - .5f) * .5f, 0, 1 / 8f, 0);
		}

		@Override
		public void morphAirFlow(AirFlowParticleAccess particleAccess, RandomSource random) {
			particleAccess.setColor(GaugeBlockEntity.mixColors(0x4499FF, 0x2277FF, random.nextFloat()));
			particleAccess.setAlpha(1f);
			if (random.nextFloat() < 1 / 32f)
				particleAccess.spawnExtraParticle(ParticleTypes.BUBBLE, .125f);
			if (random.nextFloat() < 1 / 32f)
				particleAccess.spawnExtraParticle(ParticleTypes.BUBBLE_POP, .125f);
		}

		@Override
		public void affectEntity(Entity entity, Level level) {
			if (level.isClientSide())
				return;
			if (entity instanceof EnderMan || entity.getType() == EntityType.SNOW_GOLEM
				|| entity.getType() == EntityType.BLAZE)
				CreateDamageSources.hurt(entity, entity.damageSources()
					.drown(), 2);
			if (entity.isOnFire()) {
				entity.clearFire();
				level.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.NEUTRAL,
					0.7F, 1.6F + (level.getRandom()
						.nextFloat()
						- level.getRandom()
							.nextFloat())
						* 0.4F);
			}
		}
	}

}
