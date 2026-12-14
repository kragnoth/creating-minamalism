package com.simibubi.create.content.kinetics.press;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's PressingBehaviour: a {@link BeltProcessingBehaviour} that belts and depots two blocks below call
 * into (Mode.BELT, via {@link BeltPressingCallbacks}), and that presses loose items on the ground one block below
 * (Mode.WORLD). Since phase J it is a real block entity behaviour again (registered in the press's
 * {@code addBehaviours}, with Create's {@link PressingBehaviourSpecifics}); before that the press polled the depot.
 * In basin mode (a basin two blocks below) the press head presses on the basin and applies its recipe
 * ({@link PressingBehaviourSpecifics#tryProcessInBasin}), which is how compacting works.
 * <p>
 * The cycle is Create's: 240 ticks, the item is pressed at the halfway point, speed sets
 * how fast the ticks advance. The client runs the same animation and waits at the halfway
 * point for the server's packet (which also carries the item particles).
 */
public class PressingBehaviour extends BeltProcessingBehaviour {

	public static final BehaviourType<PressingBehaviour> TYPE = new BehaviourType<>();

	public static final int CYCLE = 240;
	public static final int ENTITY_SCAN = 10;

	public List<ItemStack> particleItems = new ArrayList<>();

	public PressingBehaviourSpecifics specifics;
	public int prevRunningTicks;
	public int runningTicks;
	public boolean running;
	public boolean finished;
	public Mode mode;

	int entityScanCooldown;

	/** Create's PressingBehaviourSpecifics. */
	public interface PressingBehaviourSpecifics {
		public boolean tryProcessInBasin(boolean simulate);

		public boolean tryProcessOnBelt(TransportedItemStack input, @Nullable List<ItemStack> outputList,
			boolean simulate);

		public boolean tryProcessInWorld(ItemEntity itemEntity, boolean simulate);

		public boolean canProcessInBulk();

		public void onPressingCompleted();

		public int getParticleAmount();

		public float getKineticSpeed();
	}

	public <T extends SmartBlockEntity & PressingBehaviourSpecifics> PressingBehaviour(T be) {
		super(be);
		this.specifics = be;
		mode = Mode.WORLD;
		entityScanCooldown = ENTITY_SCAN;
		whenItemEnters((s, i) -> BeltPressingCallbacks.onItemReceived(s, i, this));
		whileItemHeld((s, i) -> BeltPressingCallbacks.whenItemHeld(s, i, this));
	}

	@Override
	public void read(ValueInput compound, boolean clientPacket) {
		running = compound.getBooleanOr("Running", false);
		int modeIndex = compound.getIntOr("Mode", 0);
		mode = Mode.values()[Mth.clamp(modeIndex, 0, Mode.values().length - 1)];
		finished = compound.getBooleanOr("Finished", false);
		prevRunningTicks = runningTicks = compound.getIntOr("Ticks", 0);
		super.read(compound, clientPacket);

		if (clientPacket) {
			compound.read("ParticleItems", ItemStack.CODEC.listOf())
				.ifPresent(particleItems::addAll);
			spawnParticles();
		}
	}

	@Override
	public void write(ValueOutput compound, boolean clientPacket) {
		compound.putBoolean("Running", running);
		compound.putInt("Mode", mode.ordinal());
		compound.putBoolean("Finished", finished);
		compound.putInt("Ticks", runningTicks);
		super.write(compound, clientPacket);

		if (clientPacket) {
			List<ItemStack> particles = particleItems.stream()
				.filter(s -> !s.isEmpty())
				.toList();
			if (!particles.isEmpty())
				compound.store("ParticleItems", ItemStack.CODEC.listOf(), particles);
			particleItems.clear();
		}
	}

	public float getRenderedHeadOffset(float partialTicks) {
		if (!running)
			return 0;
		int runningTicks = Math.abs(this.runningTicks);
		float ticks = Mth.lerp(partialTicks, prevRunningTicks, runningTicks);
		if (runningTicks < (CYCLE * 2) / 3)
			return (float) Mth.clamp(Math.pow(ticks / CYCLE * 2, 3), 0, 1);
		return Mth.clamp((CYCLE - ticks) / CYCLE * 3, 0, 1);
	}

	public void start(Mode mode) {
		this.mode = mode;
		running = true;
		prevRunningTicks = 0;
		runningTicks = 0;
		particleItems.clear();
		blockEntity.sendData();
	}

	public boolean inWorld() {
		return mode == Mode.WORLD;
	}

	public boolean onBasin() {
		return mode == Mode.BASIN;
	}

	/** Runs on both sides (SmartBlockEntities tick on both sides; the client animates the head). */
	@Override
	public void tick() {
		super.tick();
		Level level = getWorld();
		BlockPos worldPosition = getPos();

		if (!running || level == null) {
			if (level != null && !level.isClientSide())
				lookForWork(level, worldPosition);
			return;
		}

		if (level.isClientSide() && runningTicks == -CYCLE / 2) {
			prevRunningTicks = CYCLE / 2;
			return;
		}

		if (runningTicks == CYCLE / 2 && specifics.getKineticSpeed() != 0) {
			if (inWorld())
				applyInWorld();
			if (onBasin())
				applyOnBasin();
			// Mode.BELT: the belt / depot below applies the recipe (BeltPressingCallbacks.whenItemHeld)

			if (!level.isClientSide()) {
				playActivationSound(level, worldPosition);
				blockEntity.sendData();
			}
		}

		if (!level.isClientSide() && runningTicks > CYCLE) {
			finished = true;
			running = false;
			particleItems.clear();
			specifics.onPressingCompleted();
			blockEntity.sendData();
			return;
		}

		prevRunningTicks = runningTicks;
		runningTicks += getRunningTickSpeed();
		if (prevRunningTicks < CYCLE / 2 && runningTicks >= CYCLE / 2) {
			runningTicks = CYCLE / 2;
			// Pause the ticks until a packet is received
			if (level.isClientSide())
				runningTicks = -(CYCLE / 2);
		}
	}

	private void lookForWork(Level level, BlockPos worldPosition) {
		if (specifics.getKineticSpeed() == 0)
			return;

		if (entityScanCooldown > 0)
			entityScanCooldown--;
		if (entityScanCooldown > 0)
			return;
		entityScanCooldown = ENTITY_SCAN;

		// Create: a belt or depot below hands its items over itself (BeltPressingCallbacks)
		if (BlockEntityBehaviour.get(level, worldPosition.below(2), TransportedItemStackHandlerBehaviour.TYPE) != null)
			return;
		// ... and so does a basin (the operator base class starts basin mode)
		if (BasinBlock.isBasin(level, worldPosition.below(2)))
			return;

		for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class,
			new AABB(worldPosition.below()).deflate(.125f))) {
			if (!itemEntity.isAlive() || !itemEntity.onGround())
				continue;
			if (!specifics.tryProcessInWorld(itemEntity, true))
				continue;
			start(Mode.WORLD);
			return;
		}
	}

	private void playActivationSound(Level level, BlockPos pos) {
		// Create's AllSoundEvents.MECHANICAL_PRESS_ACTIVATION(_ON_BELT) are compounds of
		// these vanilla sounds.
		if (level.getBlockState(pos.below(2))
			.getSoundType(level, pos.below(2), null) == SoundType.WOOL) {
			level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, .75f, 1f);
			level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, .15f, .75f);
			return;
		}
		float pitch = .75f + (Math.abs(specifics.getKineticSpeed()) / 1024f);
		level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, .125f * .5f, pitch);
		level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, .5f * .5f, pitch);
	}

	protected void applyOnBasin() {
		Level level = getWorld();
		if (level == null || level.isClientSide())
			return;
		particleItems.clear();
		if (specifics.tryProcessInBasin(false))
			blockEntity.sendData();
	}

	protected void applyInWorld() {
		Level level = getWorld();
		BlockPos worldPosition = getPos();
		AABB bb = new AABB(worldPosition.below(1));
		boolean bulk = specifics.canProcessInBulk();

		particleItems.clear();

		if (level == null || level.isClientSide())
			return;

		for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, bb)) {
			if (!itemEntity.isAlive() || !itemEntity.onGround())
				continue;

			entityScanCooldown = 0;
			specifics.tryProcessInWorld(itemEntity, false);
			if (!bulk)
				break;
		}
	}

	public int getRunningTickSpeed() {
		float speed = specifics.getKineticSpeed();
		if (speed == 0)
			return 0;
		return (int) Mth.lerp(Mth.clamp(Math.abs(speed) / 512f, 0, 1), 1, 60);
	}

	protected void spawnParticles() {
		if (particleItems.isEmpty())
			return;

		BlockPos worldPosition = getPos();

		if (mode == Mode.BASIN)
			particleItems.forEach(stack -> makeCompactingParticleEffect(Vec3.atCenterOf(worldPosition.below(2)), stack));
		if (mode == Mode.BELT)
			particleItems.forEach(stack -> makePressingParticleEffect(Vec3.atCenterOf(worldPosition.below(2))
				.add(0, 8 / 16f, 0), stack));
		if (mode == Mode.WORLD)
			particleItems.forEach(stack -> makePressingParticleEffect(Vec3.atCenterOf(worldPosition.below(1))
				.add(0, -1 / 4f, 0), stack));

		particleItems.clear();
	}

	public void makePressingParticleEffect(Vec3 pos, ItemStack stack) {
		makePressingParticleEffect(pos, stack, specifics.getParticleAmount());
	}

	public void makePressingParticleEffect(Vec3 pos, ItemStack stack, int amount) {
		Level level = getWorld();
		if (level == null || !level.isClientSide() || stack.isEmpty())
			return;
		ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack));
		RandomSource random = level.getRandom();
		for (int i = 0; i < amount; i++) {
			Vec3 motion = offsetRandomly(random, .125f).multiply(1, 0, 1);
			motion = motion.add(0, amount != 1 ? 0.125f : 1 / 16f, 0);
			level.addParticle(particle, pos.x, pos.y - .25f, pos.z, motion.x, motion.y, motion.z);
		}
	}

	/** Create's compacting burst: 20 item particles thrown up out of the basin. */
	public void makeCompactingParticleEffect(Vec3 pos, ItemStack stack) {
		Level level = getWorld();
		if (level == null || !level.isClientSide() || stack.isEmpty())
			return;
		ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack));
		RandomSource random = level.getRandom();
		for (int i = 0; i < 20; i++) {
			Vec3 motion = offsetRandomly(random, .175f).multiply(1, 0, 1);
			level.addParticle(particle, pos.x, pos.y, pos.z, motion.x, motion.y + .25f, motion.z);
		}
	}

	/** Catnip VecHelper.offsetRandomly(Vec3.ZERO, r, radius). */
	static Vec3 offsetRandomly(RandomSource r, float radius) {
		return VecHelper.offsetRandomly(Vec3.ZERO, r, radius);
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	/** Head travel per mode, as in Create. */
	public enum Mode {
		WORLD(1), BELT(19f / 16f), BASIN(22f / 16f);

		public final float headOffset;

		Mode(float headOffset) {
			this.headOffset = headOffset;
		}
	}

}
