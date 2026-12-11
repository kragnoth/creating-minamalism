package com.simibubi.create.content.kinetics.mixer;

import java.util.Optional;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.item.SmartInventory;
import com.simibubi.create.foundation.lib.data.Couple;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's MechanicalMixerBlockEntity: on a matching basin recipe the head lowers (20 ticks), mixes for a
 * time set by speed and the recipe's duration, applies the recipe, and rises again (to tick 40), or stays down and
 * carries on while the recipe still matches. Runs mixing recipes and, if {@code allowShapelessInMixer}, shapeless
 * crafting recipes with more than one ingredient that the press would not compact (2x2 / 3x3 of one item).
 * <p>
 * Port changes: the client runs only the animation half of the tick ({@link #clientTick}), as the port's press does;
 * no potion brewing (potions not ported), no advancement, no fluid particles yet; Create's "mixing" sound is played
 * as its two vanilla parts.
 */
public class MechanicalMixerBlockEntity extends BasinOperatingBlockEntity {

	private static final Object shapelessOrMixingRecipesKey = new Object();

	public int runningTicks;
	public int processingTicks;
	public boolean running;

	public MechanicalMixerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public float getRenderedHeadOffset(float partialTicks) {
		int localTick;
		float offset = 0;
		if (running) {
			if (runningTicks < 20) {
				localTick = runningTicks;
				float num = (localTick + partialTicks) / 20f;
				num = ((2 - Mth.cos((float) (num * Math.PI))) / 2);
				offset = num - .5f;
			} else if (runningTicks <= 20) {
				offset = 1;
			} else {
				localTick = 40 - runningTicks;
				float num = (localTick - partialTicks) / 20f;
				num = ((2 - Mth.cos((float) (num * Math.PI))) / 2);
				offset = num - .5f;
			}
		}
		return offset + 7 / 16f;
	}

	public float getRenderedHeadRotationSpeed(float partialTicks) {
		float speed = getSpeed();
		if (running) {
			if (runningTicks < 15)
				return speed;
			if (runningTicks <= 20)
				return speed * 2;
			return speed;
		}
		return speed / 2;
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		running = compound.getBooleanOr("Running", false);
		runningTicks = compound.getIntOr("Ticks", 0);
		super.read(compound, clientPacket);

		if (clientPacket && hasLevel())
			getBasin().ifPresent(be -> be.setAreFluidsMoving(running && runningTicks <= 20));
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		compound.putBoolean("Running", running);
		compound.putInt("Ticks", runningTicks);
		super.write(compound, clientPacket);
	}

	@Override
	public void tick() {
		super.tick();
		tickMixing();
	}

	/** Client half of Create's tick: the head animation, spill particles and sound. */
	public void clientTick() {
		tickMixing();
		tickAudio();
	}

	private void tickMixing() {
		if (runningTicks >= 40) {
			running = false;
			runningTicks = 0;
			basinChecker.scheduleUpdate();
			return;
		}

		float speed = Math.abs(getSpeed());
		if (running && level != null) {
			if (level.isClientSide() && runningTicks == 20)
				renderParticles();

			if (getSpeed() == 0 || !isSpeedRequirementFulfilled()) {
				if (runningTicks < 20)
					runningTicks = 40 - runningTicks;
				else if (runningTicks == 20)
					runningTicks++;
			}

			if (!level.isClientSide() && runningTicks == 20) {
				if (processingTicks < 0) {
					float recipeSpeed = 1;
					if (currentRecipe instanceof StandardProcessingRecipe<?> processing) {
						int t = processing.getProcessingDuration();
						if (t != 0)
							recipeSpeed = t / 100f;
					}

					processingTicks = Math.max((Mth.log2((int) (512 / speed))) * Mth.ceil(recipeSpeed * 15) + 1, 1);

					Optional<BasinBlockEntity> basin = getBasin();
					if (basin.isPresent()) {
						Couple<SmartFluidTankBehaviour> tanks = basin.get()
							.getTanks();
						if (!tanks.getFirst()
							.isEmpty()
							|| !tanks.getSecond()
								.isEmpty())
							level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT,
								SoundSource.BLOCKS, .75f, speed < 65 ? .75f : 1.5f);
					}

				} else {
					processingTicks--;
					if (processingTicks == 0) {
						runningTicks++;
						processingTicks = -1;
						applyBasinRecipe();
						sendData();
					}
				}
			}

			if (runningTicks != 20)
				runningTicks++;
		}
	}

	/** Create's tickAudio: the mixing sound while the head is down (every other tick when slow). */
	private void tickAudio() {
		if (level == null || runningTicks != 20)
			return;
		boolean slow = Math.abs(getSpeed()) < 65;
		if (slow && level.getGameTime() % 2 == 0)
			return;
		// Create's AllSoundEvents.MIXING is these two vanilla sounds
		level.playLocalSound(worldPosition, SoundEvents.GILDED_BLACKSTONE_BREAK, SoundSource.BLOCKS, .125f * .75f, .5f,
			true);
		level.playLocalSound(worldPosition, SoundEvents.NETHERRACK_BREAK, SoundSource.BLOCKS, .125f * .75f, .5f, true);
	}

	public void renderParticles() {
		Optional<BasinBlockEntity> basin = getBasin();
		if (basin.isEmpty() || level == null)
			return;

		for (SmartInventory inv : basin.get()
			.getInvs()) {
			for (int slot = 0; slot < inv.getSlots(); slot++) {
				ItemStack stackInSlot = inv.getStackInSlot(slot);
				if (stackInSlot.isEmpty())
					continue;
				spillParticle(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stackInSlot)));
			}
		}
	}

	protected void spillParticle(ParticleOptions data) {
		float angle = level.getRandom()
			.nextFloat() * 360;
		Vec3 offset = new Vec3(0, 0, 0.25f);
		offset = VecHelper.rotate(offset, angle, Axis.Y);
		Vec3 target = VecHelper.rotate(offset, getSpeed() > 0 ? 25 : -25, Axis.Y)
			.add(0, .25f, 0);
		Vec3 center = offset.add(VecHelper.getCenterOf(worldPosition));
		target = VecHelper.offsetRandomly(target.subtract(offset), level.getRandom(), 1 / 128f);
		level.addParticle(data, center.x, center.y - 1.75f, center.z, target.x, target.y, target.z);
	}

	@Override
	protected boolean matchStaticFilters(RecipeHolder<? extends Recipe<?>> recipe) {
		Recipe<?> r = recipe.value();
		if (r.getType() == AllRecipeTypes.MIXING.getType())
			return true;
		return r instanceof CraftingRecipe && !(r instanceof ShapedRecipe) && AllConfigs.ALLOW_SHAPELESS_IN_MIXER.get()
			&& BasinRecipe.ingredientsOf(r)
				.size() > 1
			&& !canCompress(r) && !shouldIgnoreInAutomation(recipe);
	}

	/**
	 * Create's MechanicalPressBlockEntity.canCompress: a 2x2 or 3x3 grid of one ingredient is left to the press
	 * (compacting).
	 */
	public static boolean canCompress(Recipe<?> recipe) {
		if (!(recipe instanceof CraftingRecipe))
			return false;
		var ingredients = BasinRecipe.ingredientsOf(recipe);
		int size = ingredients.size();
		if (size != 4 && size != 9)
			return false;
		Ingredient first = ingredients.get(0);
		for (Ingredient ingredient : ingredients)
			if (!ingredient.equals(first))
				return false;
		return true;
	}

	/** Create's AllRecipeTypes.shouldIgnoreInAutomation: recipes whose id ends in "_manual_only". */
	public static boolean shouldIgnoreInAutomation(RecipeHolder<?> recipe) {
		return recipe.id()
			.identifier()
			.getPath()
			.endsWith("_manual_only");
	}

	@Override
	public void startProcessingBasin() {
		if (running && runningTicks <= 20)
			return;
		super.startProcessingBasin();
		running = true;
		runningTicks = 0;
	}

	@Override
	public boolean continueWithPreviousRecipe() {
		runningTicks = 20;
		return true;
	}

	@Override
	protected void onBasinRemoved() {
		if (!running)
			return;
		runningTicks = 40;
		running = false;
	}

	@Override
	protected Object getRecipeCacheKey() {
		return shapelessOrMixingRecipesKey;
	}

	@Override
	protected boolean isRunning() {
		return running;
	}

}
