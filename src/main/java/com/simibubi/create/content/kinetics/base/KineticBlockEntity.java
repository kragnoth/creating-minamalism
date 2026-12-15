package com.simibubi.create.content.kinetics.base;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.IRotate.SpeedLevel;
import com.simibubi.create.content.kinetics.base.IRotate.StressImpact;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.kinetics.slip.GearSlipping;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity.SequenceContext;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.config.CClient;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's KineticBlockEntity, including the stress network
 * ({@link KineticNetwork} via {@link Create#TORQUE_PROPAGATOR}).
 * <p>
 * Goggle tooltips and rotation indicator particles ({@link KineticEffectHandler}) since phase I.
 * Not ported yet: sound scapes, the sequenced gearshift context and Flywheel visual updates. The overstress colour flash
 * is not ported either (26.1.2 block model submits take no colour); the overstress
 * smoke/cloud puff is.
 */
public class KineticBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, IHaveHoveringInformation {

	public @Nullable Long network;
	public @Nullable BlockPos source;
	public boolean networkDirty;
	/** Create's KineticEffectHandler (rotation indicator particles). */
	public final KineticEffectHandler effects;
	public boolean updateSpeed;
	public int preventSpeedUpdate;
	/** Create: set when a contraption puts this block back ({@link #warnOfMovement}); read() then keeps moved state. */
	protected boolean wasMoved;

	protected float speed;
	/** Create: turn angle / distance context from a sequenced gearshift or valve handle (read by contraptions). */
	public @Nullable SequenceContext sequenceContext;
	protected float capacity;
	protected float stress;
	protected boolean overStressed;

	private int flickerTally;
	private int networkSize;
	private int validationCountdown;
	protected float lastStressApplied;
	protected float lastCapacityProvided;

	// Gear tooth skipping (not in Create), set by GearSlipping through the network. When the feature is off
	// or the network is not slipping these stay 1 / false and nothing below behaves differently from Create.
	/** Fraction of the theoretical speed this block actually turns at (1 = full speed). */
	protected float slipFactor = 1;
	/** True for the blocks on either side of the slipping gear mesh (smoke and grinding come from here). */
	protected boolean slipEmitter;
	/** True while this block's network is slipping instead of overstressed. */
	protected boolean networkSlipping;
	/** Effective speed before the last slip change, until updateFromNetwork announces the change. */
	private @Nullable Float speedBeforeSlipChange;

	public KineticBlockEntity(BlockEntityType<?> typeIn, BlockPos pos, BlockState state) {
		super(typeIn, pos, state);
		effects = new KineticEffectHandler(this);
		updateSpeed = true;
	}

	@Override
	public void initialize() {
		if (hasNetwork() && !level.isClientSide()) {
			KineticNetwork network = getOrCreateNetwork();
			if (!network.initialized)
				network.initFromTE(capacity, stress, networkSize);
			network.addSilently(this, lastCapacityProvided, lastStressApplied);
		}

		super.initialize();
	}

	@Override
	public void tick() {
		if (!level.isClientSide() && needsSpeedUpdate())
			attachKinetics();

		super.tick();
		effects.tick();

		preventSpeedUpdate = 0;

		if (level.isClientSide())
			return;

		if (validationCountdown-- <= 0) {
			validationCountdown = AllConfigs.kineticValidationFrequency();
			validateKinetics();
		}

		if (getFlickerScore() > 0)
			flickerTally = getFlickerScore() - 1;

		if (slipEmitter)
			GearSlipping.tickEmitter(this);

		if (networkDirty) {
			if (hasNetwork())
				getOrCreateNetwork().updateNetwork();
			networkDirty = false;
		}
	}

	private void validateKinetics() {
		if (hasSource()) {
			if (!hasNetwork()) {
				removeSource();
				return;
			}

			if (!level.isLoaded(source))
				return;

			BlockEntity blockEntity = level.getBlockEntity(source);
			KineticBlockEntity sourceBE =
				blockEntity instanceof KineticBlockEntity ? (KineticBlockEntity) blockEntity : null;
			if (sourceBE == null || sourceBE.speed == 0) {
				removeSource();
				detachKinetics();
				return;
			}

			return;
		}

		if (speed != 0) {
			if (getGeneratedSpeed() == 0)
				speed = 0;
		}
	}

	public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
		networkDirty = false;
		this.capacity = maxStress;
		this.stress = currentStress;
		this.networkSize = networkSize;
		// A slipping network is not overstressed: it runs slowed down past the slipping mesh instead.
		boolean overStressed = maxStress < currentStress && StressImpact.isEnabled() && !networkSlipping;
		setChanged();

		if (overStressed != this.overStressed || speedBeforeSlipChange != null) {
			float prevSpeed = speedBeforeSlipChange != null ? speedBeforeSlipChange : getSpeed();
			speedBeforeSlipChange = null;
			this.overStressed = overStressed;
			onSpeedChanged(prevSpeed);
			sendData();
		}
	}

	/**
	 * Gear tooth skipping state, applied by {@link GearSlipping} just before {@link #updateFromNetwork}, which
	 * then announces any speed change (onSpeedChanged + sendData) exactly like an overstress change.
	 */
	public void setSlipState(float factor, boolean emitter, boolean slipping) {
		if (factor == slipFactor && emitter == slipEmitter && slipping == networkSlipping)
			return;
		if (speedBeforeSlipChange == null)
			speedBeforeSlipChange = getSpeed();
		slipFactor = factor;
		slipEmitter = emitter;
		networkSlipping = slipping;
	}

	/** Fraction of theoretical speed this block turns at; below 1 only past a slipping gear mesh. */
	public float getSlipFactor() {
		return slipFactor;
	}

	/** True while this block's network is overloaded but slipping instead of stopping. */
	public boolean isNetworkSlipping() {
		return networkSlipping;
	}

	public boolean isSlipEmitter() {
		return slipEmitter;
	}

	protected Block getStressConfigKey() {
		return getBlockState().getBlock();
	}

	public float calculateStressApplied() {
		float impact = (float) BlockStressValues.getImpact(getStressConfigKey());
		this.lastStressApplied = impact;
		return impact;
	}

	public float calculateAddedStressCapacity() {
		float capacity = (float) BlockStressValues.getCapacity(getStressConfigKey());
		this.lastCapacityProvided = capacity;
		return capacity;
	}

	public void onSpeedChanged(float previousSpeed) {
		boolean fromOrToZero = (previousSpeed == 0) != (getSpeed() == 0);
		boolean directionSwap = !fromOrToZero && Math.signum(previousSpeed) != Math.signum(getSpeed());
		if (fromOrToZero || directionSwap)
			flickerTally = getFlickerScore() + 5;
		setChanged();
	}

	/**
	 * 26.1.2 replacement for Create's {@code IBE.onRemove -> remove()} path. Called on the
	 * server when the block is replaced by a different block.
	 */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null && !level.isClientSide()) {
			if (hasNetwork())
				getOrCreateNetwork().remove(this);
			detachKinetics();
		}
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		compound.putFloat("Speed", speed);
		if (sequenceContext != null && (!clientPacket || syncSequenceContext()))
			compound.store("Sequence", SequenceContext.CODEC, sequenceContext);

		if (needsSpeedUpdate())
			compound.putBoolean("NeedsSpeedUpdate", true);

		if (hasSource())
			compound.store("Source", BlockPos.CODEC, source);

		if (hasNetwork()) {
			ValueOutput networkTag = compound.child("Network");
			networkTag.putLong("Id", this.network);
			networkTag.putFloat("Stress", stress);
			networkTag.putFloat("Capacity", capacity);
			networkTag.putInt("Size", networkSize);

			if (lastStressApplied != 0)
				networkTag.putFloat("AddedStress", lastStressApplied);
			if (lastCapacityProvided != 0)
				networkTag.putFloat("AddedCapacity", lastCapacityProvided);
			if (networkSlipping)
				networkTag.putBoolean("Slipping", true);
		}
		if (slipFactor != 1)
			compound.putFloat("SlipFactor", slipFactor);
		if (slipEmitter)
			compound.putBoolean("SlipEmitter", true);

		super.write(compound, clientPacket);
	}

	public boolean needsSpeedUpdate() {
		return updateSpeed;
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		boolean overStressedBefore = overStressed;
		clearKineticInformation();

		// Create: DO NOT READ kinetic information when placed after movement (C1a)
		if (wasMoved) {
			super.read(compound, clientPacket);
			return;
		}

		speed = compound.getFloatOr("Speed", 0);
		sequenceContext = compound.read("Sequence", SequenceContext.CODEC)
			.orElse(null);
		source = compound.read("Source", BlockPos.CODEC)
			.orElse(null);

		compound.child("Network")
			.ifPresent(networkTag -> {
				network = networkTag.getLong("Id")
					.orElse(null);
				stress = networkTag.getFloatOr("Stress", 0);
				capacity = networkTag.getFloatOr("Capacity", 0);
				networkSize = networkTag.getIntOr("Size", 0);
				lastStressApplied = networkTag.getFloatOr("AddedStress", 0);
				lastCapacityProvided = networkTag.getFloatOr("AddedCapacity", 0);
				networkSlipping = networkTag.getBooleanOr("Slipping", false);
				overStressed = capacity < stress && StressImpact.isEnabled() && !networkSlipping;
			});
		slipFactor = compound.getFloatOr("SlipFactor", 1);
		slipEmitter = compound.getBooleanOr("SlipEmitter", false);

		super.read(compound, clientPacket);

		if (clientPacket && overStressedBefore != overStressed && speed != 0)
			spawnOverStressedEffect();
	}

	/**
	 * Create's KineticEffectHandler puff: smoke when the network becomes overstressed,
	 * a small cloud when it recovers. Spawned straight from the client update packet.
	 */
	protected void spawnOverStressedEffect() {
		if (level == null || !level.isClientSide())
			return;
		boolean overstressed = isOverStressed();
		ParticleOptions particle = overstressed ? ParticleTypes.SMOKE : ParticleTypes.CLOUD;
		float maxMotion = overstressed ? 0.2f : 0.075f;
		int amount = overstressed ? 5 : 2;
		RandomSource r = level.getRandom();
		Vec3 position = Vec3.atCenterOf(worldPosition);
		for (int i = 0; i < amount; i++) {
			double mx = (r.nextFloat() - .5f) * 2 * maxMotion;
			double my = (r.nextFloat() - .5f) * 2 * maxMotion;
			double mz = (r.nextFloat() - .5f) * 2 * maxMotion;
			level.addParticle(particle, position.x, position.y, position.z, mx, my, mz);
		}
	}

	public float getGeneratedSpeed() {
		return 0;
	}

	public boolean isSource() {
		return getGeneratedSpeed() != 0;
	}

	/**
	 * Effective speed: 0 when overstressed (Create), scaled by {@link #getSlipFactor()} past a slipping gear
	 * mesh (gear tooth skipping). Use this for how fast a machine works; propagation and stress use
	 * {@link #getTheoreticalSpeed()}, which slipping never changes.
	 */
	public float getSpeed() {
		if (overStressed || (level != null && level.tickRateManager()
			.isFrozen()))
			return 0;
		return getTheoreticalSpeed() * slipFactor;
	}

	public float getTheoreticalSpeed() {
		return speed;
	}

	public void setSpeed(float speed) {
		this.speed = speed;
	}

	public boolean hasSource() {
		return source != null;
	}

	public void setSource(BlockPos source) {
		this.source = source;
		if (level == null || level.isClientSide())
			return;

		BlockEntity blockEntity = level.getBlockEntity(source);
		if (!(blockEntity instanceof KineticBlockEntity sourceBE)) {
			removeSource();
			return;
		}

		setNetwork(sourceBE.network);
		copySequenceContextFrom(sourceBE);
	}

	protected void copySequenceContextFrom(KineticBlockEntity sourceBE) {
		sequenceContext = sourceBE.sequenceContext;
	}

	public void removeSource() {
		float prevSpeed = getSpeed();

		speed = 0;
		source = null;
		setNetwork(null);
		sequenceContext = null;

		onSpeedChanged(prevSpeed);
	}

	public void setNetwork(@Nullable Long networkIn) {
		if (Objects.equals(network, networkIn))
			return;
		if (network != null)
			getOrCreateNetwork().remove(this);

		network = networkIn;
		setChanged();

		if (networkIn == null)
			return;

		network = networkIn;
		KineticNetwork network = getOrCreateNetwork();
		network.initialized = true;
		network.add(this);
	}

	public KineticNetwork getOrCreateNetwork() {
		return Create.TORQUE_PROPAGATOR.getOrCreateNetworkFor(this);
	}

	public int getNetworkSize() {
		return networkSize;
	}

	public float getNetworkStress() {
		return stress;
	}

	public float getNetworkCapacity() {
		return capacity;
	}

	public boolean hasNetwork() {
		return network != null;
	}

	public void attachKinetics() {
		updateSpeed = false;
		RotationPropagator.handleAdded(level, worldPosition, this);
	}

	public void detachKinetics() {
		RotationPropagator.handleRemoved(level, worldPosition, this);
	}

	public boolean isSpeedRequirementFulfilled() {
		BlockState state = getBlockState();
		if (!(getBlockState().getBlock() instanceof IRotate def))
			return true;
		SpeedLevel minimumRequiredSpeedLevel = def.getMinimumRequiredSpeedLevel();
		return Math.abs(getSpeed()) >= minimumRequiredSpeedLevel.getSpeedValue();
	}

	public static void switchToBlockState(Level world, BlockPos pos, BlockState state) {
		if (world.isClientSide())
			return;

		BlockEntity blockEntity = world.getBlockEntity(pos);
		BlockState currentState = world.getBlockState(pos);
		boolean isKinetic = blockEntity instanceof KineticBlockEntity;

		if (currentState == state)
			return;
		if (blockEntity == null || !isKinetic) {
			world.setBlock(pos, state, Block.UPDATE_ALL);
			return;
		}

		KineticBlockEntity kineticBlockEntity = (KineticBlockEntity) blockEntity;
		if (state.getBlock() instanceof KineticBlock kineticBlock
			&& !kineticBlock.areStatesKineticallyEquivalent(currentState, state)) {
			if (kineticBlockEntity.hasNetwork())
				kineticBlockEntity.getOrCreateNetwork()
					.remove(kineticBlockEntity);
			kineticBlockEntity.detachKinetics();
			kineticBlockEntity.removeSource();
		}

		if (blockEntity instanceof GeneratingKineticBlockEntity generatingBlockEntity)
			generatingBlockEntity.reActivateSource = true;

		world.setBlock(pos, state, Block.UPDATE_ALL);
	}

	/** Create: called when a contraption (or schematic) places this block entity's block again. */
	public void warnOfMovement() {
		wasMoved = true;
	}

	public void clearKineticInformation() {
		speed = 0;
		source = null;
		network = null;
		overStressed = false;
		slipFactor = 1;
		slipEmitter = false;
		networkSlipping = false;
		stress = 0;
		capacity = 0;
		lastStressApplied = 0;
		lastCapacityProvided = 0;
	}

	public int getFlickerScore() {
		return flickerTally;
	}

	public static float convertToDirection(float axisSpeed, Direction d) {
		return d.getAxisDirection() == AxisDirection.POSITIVE ? axisSpeed : -axisSpeed;
	}

	public static float convertToLinear(float speed) {
		return speed / 512f;
	}

	public static float convertToAngular(float speed) {
		// speed (rpm) * 360 (revolution->deg) / 60 (min->sec) / 20 (sec->tick)
		// rpm -> deg/tick
		return speed * 360f / 60f / 20f;
	}

	public boolean isOverStressed() {
		return overStressed;
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	// Goggles (Create: KineticBlockEntity.addToTooltip / addToGoggleTooltip / addStressImpactStats)

	@Override
	public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean notFastEnough = !isSpeedRequirementFulfilled() && getSpeed() != 0;

		if (overStressed && CClient.enableOverstressedTooltip()) {
			CreateLang.translate("gui.stressometer.overstressed")
				.style(ChatFormatting.GOLD)
				.forGoggles(tooltip);
			Component hint = CreateLang.translateDirect("gui.contraptions.network_overstressed");
			for (Component component : TooltipHelper.cutTextComponent(hint))
				CreateLang.builder()
					.add(component)
					.forGoggles(tooltip);
			return true;
		}

		if (notFastEnough) {
			CreateLang.translate("tooltip.speedRequirement")
				.style(ChatFormatting.GOLD)
				.forGoggles(tooltip);
			Component hint = CreateLang.translateDirect("gui.contraptions.not_fast_enough", getBlockState().getBlock()
				.getName());
			for (Component component : TooltipHelper.cutTextComponent(hint))
				CreateLang.builder()
					.add(component)
					.forGoggles(tooltip);
			return true;
		}

		return false;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (!StressImpact.isEnabled())
			return false;
		float stressAtBase = calculateStressApplied();
		if (Mth.equal(stressAtBase, 0))
			return false;

		CreateLang.translate("gui.goggles.kinetic_stats")
			.forGoggles(tooltip);

		addStressImpactStats(tooltip, stressAtBase);

		return true;
	}

	protected void addStressImpactStats(List<Component> tooltip, float stressAtBase) {
		CreateLang.translate("tooltip.stressImpact")
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip);

		float stressTotal = stressAtBase * Math.abs(getTheoreticalSpeed());

		CreateLang.number(stressTotal)
			.translate("generic.unit.stress")
			.style(ChatFormatting.AQUA)
			.space()
			.add(CreateLang.translate("gui.goggles.at_current_speed")
				.style(ChatFormatting.DARK_GRAY))
			.forGoggles(tooltip, 1);
	}

	// Custom Propagation

	/**
	 * Specify ratio of transferred rotation from this kinetic component to a
	 * specific other.
	 *
	 * @return factor of rotation speed from this BE to other. 0 if no rotation is
	 * transferred, or the standard rules apply (integrated shafts/cogs)
	 */
	public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo, BlockPos diff,
									 boolean connectedViaAxes, boolean connectedViaCogs) {
		return 0;
	}

	/**
	 * Specify additional locations the rotation propagator should look for
	 * potentially connected components. Neighbour list contains offset positions in
	 * all 6 directions by default.
	 */
	public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
		if (!canPropagateDiagonally(block, state))
			return neighbours;

		Axis axis = block.getRotationAxis(state);
		BlockPos.betweenClosedStream(new BlockPos(-1, -1, -1), new BlockPos(1, 1, 1))
			.forEach(offset -> {
				if (axis.choose(offset.getX(), offset.getY(), offset.getZ()) != 0)
					return;
				if (offset.distSqr(BlockPos.ZERO) != 2)
					return;
				neighbours.add(worldPosition.offset(offset));
			});
		return neighbours;
	}

	/**
	 * Specify whether this component can propagate speed to the other in any
	 * circumstance. Shaft and cogwheel connections are already handled by internal
	 * logic.
	 */
	public boolean isCustomConnection(KineticBlockEntity other, BlockState state, BlockState otherState) {
		return false;
	}

	protected boolean canPropagateDiagonally(IRotate block, BlockState state) {
		return ICogWheel.isSmallCog(state);
	}

	public int getRotationAngleOffset(Axis axis) {
		return 0;
	}

	protected boolean syncSequenceContext() {
		return false;
	}

}
