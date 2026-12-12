package com.simibubi.create.content.processing.burner;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.data.datamaps.BlazeBurnerFluidFuel;
import com.simibubi.create.api.data.datamaps.BlazeBurnerFuel;
import com.simibubi.create.api.registry.CreateDataMaps;
import com.simibubi.create.Create;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.animation.LerpedFloat;
import com.simibubi.create.foundation.lib.animation.LerpedFloat.Chaser;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

/**
 * Port of Create's BlazeBurnerBlockEntity: the burner's fuel and burn time, which set the block's heat level (the
 * {@code blaze} state the basin above reads), and the client head animation.
 * <p>
 * Port changes for 26.1.2: saved with {@code ValueOutput} / {@code ValueInput} under Create's keys
 * ({@code fuelLevel}, {@code burnTimeRemaining}, {@code isCreative}, {@code Goggles}); the animation always ticks
 * here (no Flywheel visual); fuel values come from the level's vanilla {@code FuelValues} (furnace fuels) plus
 * Create's item tags {@code create:blaze_burner_fuel/regular} and {@code .../special} as fallbacks. Superheated and
 * regular burner fuel come from Create's item data maps first (the blaze cake is superheated), then the tags. Not ported: stock
 * keeper / train hat (logistics and trains do not exist yet), the contraption (virtual) paths, the fluid-tank-above
 * check (only a basin counts as a valid block above).
 * <p>
 * <b>Liquid fuel</b> (port addition from the "Liquid Burner" addon, see {@code licenses/LiquidBurner-NOTICE.md}): the
 * burner has a 1000 mB fluid tank (any side, {@code Capabilities.Fluid.BLOCK}) that takes fluids from the fluid tags
 * {@code create:blaze_burner_fuel/regular} (1600 ticks of kindled heat), {@code /special} (1000 ticks of seething
 * heat) and fluids with a {@code create:blaze_burner_fuel} fluid data map entry ({@link BlazeBurnerFluidFuel}, custom
 * burn and superheat times; lava is 20000 ticks). A full tank is burnt at once, with the addon's rules: a lower fuel
 * type is refused, special fuel only when the last special fuel has 20 ticks or less left, same-type fuel only if it
 * fits under 10000 ticks. The tank is checked on the tick after it changes and again when the burner runs dry; a
 * refused full tank waits.
 * <p>
 * <b>Hooks kept for addons and mixins</b> (Create's names): fields {@code activeFuel}, {@code remainingBurnTime};
 * methods {@code tick}, {@code updateBlockState}, {@code playSound}, {@code getHeatLevelFromBlock},
 * {@code spawnParticleBurst(boolean)}, {@code tryUpdateFuel}; in {@code tick} the literal
 * {@code MAX_HEAT_CAPACITY / 2} (5000) fallback and the two server-side {@code updateBlockState()} calls in their
 * original order. The liquid code is only added as calls to new methods around them; do not reorder or inline these.
 */
public class BlazeBurnerBlockEntity extends SmartBlockEntity {

	public static final int MAX_HEAT_CAPACITY = 10000;
	public static final int INSERTION_THRESHOLD = 500;
	/** Port addition: how much fluid makes one burn (the tank size). */
	public static final int FLUID_FUEL_AMOUNT = 1000;

	public static final TagKey<Item> FUEL_REGULAR =
		TagKey.create(Registries.ITEM, Create.asResource("blaze_burner_fuel/regular"));
	public static final TagKey<Item> FUEL_SPECIAL =
		TagKey.create(Registries.ITEM, Create.asResource("blaze_burner_fuel/special"));

	/** Port addition (Liquid Burner): fuel fluid tags {@code create:blaze_burner_fuel/special} and {@code /regular}. */
	public static final TagKey<Fluid> FLUID_FUEL_SPECIAL =
		TagKey.create(Registries.FLUID, Create.asResource("blaze_burner_fuel/special"));
	public static final TagKey<Fluid> FLUID_FUEL_REGULAR =
		TagKey.create(Registries.FLUID, Create.asResource("blaze_burner_fuel/regular"));

	public LerpedFloat headAnimation;
	public boolean isCreative;
	public boolean goggles;

	protected FuelType activeFuel;
	protected int remainingBurnTime;
	protected LerpedFloat headAngle;

	/** Liquid fuel: the burn time to carry on with when superheated fluid fuel runs out (0 = Create's default). */
	protected int fallbackBurnTime;
	protected final FuelTank fluidTank = new FuelTank(this);
	protected boolean fluidChanged;

	public BlazeBurnerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		activeFuel = FuelType.NONE;
		remainingBurnTime = 0;
		headAnimation = LerpedFloat.linear();
		headAngle = LerpedFloat.angular();
		isCreative = false;
		goggles = false;

		headAngle.startWithValue((AngleHelper.horizontalAngle(state.getOptionalValue(BlazeBurnerBlock.FACING)
			.orElse(Direction.SOUTH)) + 180) % 360);
	}

	public FuelType getActiveFuel() {
		return activeFuel;
	}

	public int getRemainingBurnTime() {
		return remainingBurnTime;
	}

	public boolean isCreative() {
		return isCreative;
	}

	@Override
	public void tick() {
		super.tick();

		if (level.isClientSide()) {
			tickAnimation();
			spawnParticles(getHeatLevelFromBlock(), 1);
			return;
		}

		if (isCreative)
			return;

		if (fluidChanged) {
			fluidChanged = false;
			tryConsumeLiquid();
		}

		if (remainingBurnTime > 0)
			remainingBurnTime--;

		if (activeFuel == FuelType.NORMAL)
			updateBlockState();
		if (remainingBurnTime > 0)
			return;

		if (activeFuel == FuelType.SPECIAL) {
			activeFuel = FuelType.NORMAL;
			remainingBurnTime = MAX_HEAT_CAPACITY / 2;
			remainingBurnTime = getFallbackBurnTime(remainingBurnTime);
		} else
			activeFuel = FuelType.NONE;

		if (remainingBurnTime <= 0)
			tryConsumeLiquid();
		updateBlockState();
	}

	/** The head turns to look at the player while idle, and settles onto the basin above when working. */
	void tickAnimation() {
		boolean active = getHeatLevelFromBlock().isAtLeast(HeatLevel.FADING) && isValidBlockAbove();

		if (!active) {
			float target = 0;
			LocalPlayer player = Minecraft.getInstance().player;
			if (player != null && !player.isInvisible()) {
				double dx = player.getX() - (getBlockPos().getX() + 0.5);
				double dz = player.getZ() - (getBlockPos().getZ() + 0.5);
				target = AngleHelper.deg(-Mth.atan2(dz, dx)) - 90;
			}
			target = headAngle.getValue() + AngleHelper.getShortestAngleDiff(headAngle.getValue(), target);
			headAngle.chase(target, .25f, Chaser.exp(5));
			headAngle.tickChaser();
		} else {
			headAngle.chase((AngleHelper.horizontalAngle(getBlockState().getOptionalValue(BlazeBurnerBlock.FACING)
				.orElse(Direction.SOUTH)) + 180) % 360, .125f, Chaser.EXP);
			headAngle.tickChaser();
		}

		headAnimation.chase(active ? 1 : 0, .25f, Chaser.exp(.25f));
		headAnimation.tickChaser();
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	protected void write(ValueOutput output, boolean clientPacket) {
		if (!isCreative) {
			output.putInt("fuelLevel", activeFuel.ordinal());
			output.putInt("burnTimeRemaining", remainingBurnTime);
			output.putInt("fallbackBurnTime", fallbackBurnTime);
		} else
			output.putBoolean("isCreative", true);
		if (goggles)
			output.putBoolean("Goggles", true);
		fluidTank.serialize(output.child("tank"));
		super.write(output, clientPacket);
	}

	@Override
	protected void read(ValueInput input, boolean clientPacket) {
		FuelType[] fuels = FuelType.values();
		activeFuel = fuels[Mth.clamp(input.getIntOr("fuelLevel", 0), 0, fuels.length - 1)];
		remainingBurnTime = input.getIntOr("burnTimeRemaining", 0);
		fallbackBurnTime = input.getIntOr("fallbackBurnTime", 0);
		fluidTank.deserialize(input.childOrEmpty("tank"));
		isCreative = input.getBooleanOr("isCreative", false);
		goggles = input.getBooleanOr("Goggles", false);
		super.read(input, clientPacket);
	}

	public HeatLevel getHeatLevelFromBlock() {
		return BlazeBurnerBlock.getHeatLevelOf(getBlockState());
	}

	public void updateBlockState() {
		setBlockHeat(getHeatLevel());
	}

	protected void setBlockHeat(HeatLevel heat) {
		HeatLevel inBlockState = getHeatLevelFromBlock();
		if (inBlockState == heat)
			return;
		level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, heat));
		notifyUpdate();
	}

	/**
	 * @return true if the burner updated its burn time and an item should be consumed
	 */
	protected boolean tryUpdateFuel(ItemStack itemStack, boolean forceOverflow, boolean simulate) {
		if (isCreative)
			return false;

		FuelType newFuel = FuelType.NONE;
		int newBurnTime = 0;

		Holder<Item> holder = itemStack.getItem()
			.builtInRegistryHolder();
		BlazeBurnerFuel superheatedFuel = holder.getData(CreateDataMaps.SUPERHEATED_BLAZE_BURNER_FUELS);
		BlazeBurnerFuel normalFuel = holder.getData(CreateDataMaps.REGULAR_BLAZE_BURNER_FUELS);

		// Create keeps tag fallbacks for packs that still use the old tags
		if (superheatedFuel != null) {
			newBurnTime = superheatedFuel.burnTime();
			newFuel = FuelType.SPECIAL;
		} else if (normalFuel != null) {
			newBurnTime = normalFuel.burnTime();
			newFuel = FuelType.NORMAL;
		} else if (itemStack.is(FUEL_SPECIAL)) {
			newBurnTime = 3200;
			newFuel = FuelType.SPECIAL;
		} else {
			newBurnTime = level.fuelValues()
				.burnDuration(itemStack);
			if (newBurnTime > 0) {
				newFuel = FuelType.NORMAL;
			} else if (itemStack.is(FUEL_REGULAR)) {
				newBurnTime = 1600; // Same as coal
				newFuel = FuelType.NORMAL;
			}
		}

		if (newFuel == FuelType.NONE)
			return false;
		if (newFuel.ordinal() < activeFuel.ordinal())
			return false;

		if (newFuel == activeFuel) {
			if (remainingBurnTime <= INSERTION_THRESHOLD) {
				newBurnTime += remainingBurnTime;
			} else if (forceOverflow && newFuel == FuelType.NORMAL) {
				if (remainingBurnTime < MAX_HEAT_CAPACITY) {
					newBurnTime = Math.min(remainingBurnTime + newBurnTime, MAX_HEAT_CAPACITY);
				} else {
					newBurnTime = remainingBurnTime;
				}
			} else {
				return false;
			}
		}

		if (simulate)
			return true;

		activeFuel = newFuel;
		remainingBurnTime = newBurnTime;

		if (level.isClientSide()) {
			spawnParticleBurst(activeFuel == FuelType.SPECIAL);
			return true;
		}

		HeatLevel prev = getHeatLevelFromBlock();
		playSound();
		updateBlockState();

		if (prev != getHeatLevelFromBlock())
			level.playSound(null, worldPosition, SoundEvents.BLAZE_AMBIENT, SoundSource.BLOCKS,
				.125f + level.getRandom().nextFloat() * .125f, 1.15f - level.getRandom().nextFloat() * .25f);

		return true;
	}

	protected void applyCreativeFuel() {
		activeFuel = FuelType.NONE;
		remainingBurnTime = 0;
		isCreative = true;

		HeatLevel next = getHeatLevelFromBlock().nextActiveLevel();

		if (level.isClientSide()) {
			spawnParticleBurst(next.isAtLeast(HeatLevel.SEETHING));
			return;
		}

		playSound();
		if (next == HeatLevel.FADING)
			next = next.nextActiveLevel();
		setBlockHeat(next);
	}

	public boolean isCreativeFuel(ItemStack stack) {
		return stack.is(AllItems.CREATIVE_BLAZE_CAKE.get());
	}

	/** Create also accepts a fluid tank here; only the basin exists in the port so far. */
	public boolean isValidBlockAbove() {
		return BasinBlock.isBasin(level, worldPosition.above());
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.Fluid.BLOCK, AllBlockEntityTypes.HEATER.get(),
			(be, context) -> be.fluidTank);
	}

	public ResourceHandler<FluidResource> getFluidTank() {
		return fluidTank;
	}

	/** The liquid fuel entry for a fluid: its data map entry, else its tag (special 1000 ticks, regular 1600). */
	public static @Nullable BlazeBurnerFluidFuel getFluidFuel(FluidResource resource) {
		if (resource.isEmpty())
			return null;
		Holder<Fluid> holder = resource.typeHolder();
		BlazeBurnerFluidFuel mapped = holder.getData(CreateDataMaps.BLAZE_BURNER_FLUID_FUEL);
		if (mapped != null)
			return mapped;
		if (holder.is(FLUID_FUEL_SPECIAL))
			return new BlazeBurnerFluidFuel(BlazeBurnerFluidFuel.DEFAULT_BURN_TIME, 1000);
		if (holder.is(FLUID_FUEL_REGULAR))
			return new BlazeBurnerFluidFuel(1600, 0);
		return null;
	}

	/** After special fuel runs out: the fluid's own regular burn time if it had one, else {@code defaultTime}. */
	protected int getFallbackBurnTime(int defaultTime) {
		int fallback = fallbackBurnTime;
		fallbackBurnTime = 0;
		return fallback > 0 ? fallback : defaultTime;
	}

	/** Burns the tank when it is full (1000 mB), with the addon's rules. Server only (the result is synced). */
	protected void tryConsumeLiquid() {
		if (level == null || level.isClientSide() || isCreative)
			return;
		if (fluidTank.getAmountAsInt(0) < FLUID_FUEL_AMOUNT)
			return;
		BlazeBurnerFluidFuel fuel = getFluidFuel(fluidTank.getResource(0));
		if (fuel == null)
			return;

		boolean special = fuel.superheatTime() > 0;
		FuelType newFuel = special ? FuelType.SPECIAL : FuelType.NORMAL;
		int newBurnTime = special ? fuel.superheatTime() : fuel.burnTime();
		if (newBurnTime <= 0)
			return;

		if (newFuel.ordinal() < activeFuel.ordinal())
			return;
		if (activeFuel == FuelType.SPECIAL && remainingBurnTime > 20)
			return;
		if (newFuel == activeFuel) {
			if (remainingBurnTime + newBurnTime > MAX_HEAT_CAPACITY)
				return;
			newBurnTime = Mth.clamp(remainingBurnTime + newBurnTime, 0, MAX_HEAT_CAPACITY);
		}

		activeFuel = newFuel;
		remainingBurnTime = newBurnTime;
		fallbackBurnTime = special ? fuel.burnTime() : 0;

		HeatLevel prev = getHeatLevelFromBlock();
		playSound();
		updateBlockState();
		if (prev != getHeatLevelFromBlock())
			level.playSound(null, worldPosition, SoundEvents.BLAZE_AMBIENT, SoundSource.BLOCKS,
				.125f + level.getRandom().nextFloat() * .125f, 1.15f - level.getRandom().nextFloat() * .25f);

		fluidTank.set(0, FluidResource.EMPTY, 0);
		notifyUpdate();
	}

	/** The burner's fuel tank: one 1000 mB tank that only takes fuel fluids and burns itself when it fills up. */
	protected static class FuelTank extends FluidStacksResourceHandler {
		private final BlazeBurnerBlockEntity burner;

		protected FuelTank(BlazeBurnerBlockEntity burner) {
			super(1, FLUID_FUEL_AMOUNT);
			this.burner = burner;
		}

		@Override
		public boolean isValid(int index, FluidResource resource) {
			return getFluidFuel(resource) != null;
		}

		@Override
		protected void onContentsChanged(int index, FluidStack previousContents) {
			super.onContentsChanged(index, previousContents);
			// Burn it on the next tick, not inside the transaction that is filling the tank
			burner.fluidChanged = true;
			burner.setChanged();
		}
	}

	protected void playSound() {
		level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS,
			.125f + level.getRandom().nextFloat() * .125f, .75f - level.getRandom().nextFloat() * .25f);
	}

	protected HeatLevel getHeatLevel() {
		HeatLevel level = HeatLevel.SMOULDERING;
		switch (activeFuel) {
			case SPECIAL -> level = HeatLevel.SEETHING;
			case NORMAL -> {
				boolean lowPercent = (double) remainingBurnTime / MAX_HEAT_CAPACITY < 0.0125;
				level = lowPercent ? HeatLevel.FADING : HeatLevel.KINDLED;
			}
			default -> {
			}
		}
		return level;
	}

	protected void spawnParticles(HeatLevel heatLevel, double burstMult) {
		if (level == null)
			return;
		if (heatLevel == HeatLevel.NONE)
			return;

		RandomSource r = level.getRandom();

		Vec3 c = VecHelper.getCenterOf(worldPosition);
		Vec3 v = c.add(VecHelper.offsetRandomly(Vec3.ZERO, r, .125f)
			.multiply(1, 0, 1));

		if (r.nextInt(4) != 0)
			return;

		boolean empty = level.getBlockState(worldPosition.above())
			.getCollisionShape(level, worldPosition.above())
			.isEmpty();

		if (empty || r.nextInt(8) == 0)
			level.addParticle(ParticleTypes.LARGE_SMOKE, v.x, v.y, v.z, 0, 0, 0);

		double yMotion = empty ? .0625f : r.nextDouble() * .0125f;
		Vec3 v2 = c.add(VecHelper.offsetRandomly(Vec3.ZERO, r, .5f)
			.multiply(1, .25f, 1)
			.normalize()
			.scale((empty ? .25f : .5) + r.nextDouble() * .125f))
			.add(0, .5, 0);

		if (heatLevel.isAtLeast(HeatLevel.SEETHING)) {
			level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, v2.x, v2.y, v2.z, 0, yMotion, 0);
		} else if (heatLevel.isAtLeast(HeatLevel.FADING)) {
			level.addParticle(ParticleTypes.FLAME, v2.x, v2.y, v2.z, 0, yMotion, 0);
		}
	}

	public void spawnParticleBurst(boolean soulFlame) {
		Vec3 c = VecHelper.getCenterOf(worldPosition);
		RandomSource r = level.getRandom();
		for (int i = 0; i < 20; i++) {
			Vec3 offset = VecHelper.offsetRandomly(Vec3.ZERO, r, .5f)
				.multiply(1, .25f, 1)
				.normalize();
			Vec3 v = c.add(offset.scale(.5 + r.nextDouble() * .125f))
				.add(0, .125, 0);
			Vec3 m = offset.scale(1 / 32f);

			level.addParticle(soulFlame ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, v.x, v.y, v.z, m.x, m.y,
				m.z);
		}
	}

	public enum FuelType {
		NONE, NORMAL, SPECIAL
	}

}
