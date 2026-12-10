package com.simibubi.create.content.kinetics.press;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.content.logistics.depot.DepotBlockEntity;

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
 * Port of Create's PressingBehaviour. Create's version is a BeltProcessingBehaviour that
 * belts and depots call into; this port has no behaviour system or belts yet, so the press
 * looks at the block two below itself instead: a depot there (Create's Mode.BELT, the
 * depot being a one-slot belt) or loose items on the ground one block below (Mode.WORLD).
 * Basin compacting is not ported.
 * <p>
 * The cycle is Create's: 240 ticks, the item is pressed at the halfway point, speed sets
 * how fast the ticks advance. The client runs the same animation and waits at the halfway
 * point for the server's packet (which also carries the item particles).
 */
public class PressingBehaviour {

	public static final int CYCLE = 240;
	public static final int ENTITY_SCAN = 10;

	public List<ItemStack> particleItems = new ArrayList<>();

	private final MechanicalPressBlockEntity be;
	public int prevRunningTicks;
	public int runningTicks;
	public boolean running;
	public boolean finished;
	public Mode mode;

	int entityScanCooldown;

	public PressingBehaviour(MechanicalPressBlockEntity be) {
		this.be = be;
		mode = Mode.WORLD;
		entityScanCooldown = ENTITY_SCAN;
	}

	public void read(ValueInput compound, boolean clientPacket) {
		running = compound.getBooleanOr("Running", false);
		int modeIndex = compound.getIntOr("Mode", 0);
		mode = Mode.values()[Mth.clamp(modeIndex, 0, Mode.values().length - 1)];
		finished = compound.getBooleanOr("Finished", false);
		prevRunningTicks = runningTicks = compound.getIntOr("Ticks", 0);

		if (clientPacket) {
			compound.read("ParticleItems", ItemStack.CODEC.listOf())
				.ifPresent(particleItems::addAll);
			spawnParticles();
		}
	}

	public void write(ValueOutput compound, boolean clientPacket) {
		compound.putBoolean("Running", running);
		compound.putInt("Mode", mode.ordinal());
		compound.putBoolean("Finished", finished);
		compound.putInt("Ticks", runningTicks);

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
		be.sendData();
	}

	public boolean inWorld() {
		return mode == Mode.WORLD;
	}

	public boolean onDepot() {
		return mode == Mode.BELT;
	}

	/** Runs on both sides (the press block registers a client ticker for the animation). */
	public void tick() {
		Level level = be.getLevel();
		BlockPos worldPosition = be.getBlockPos();

		if (!running || level == null) {
			if (level != null && !level.isClientSide())
				lookForWork(level, worldPosition);
			return;
		}

		if (level.isClientSide() && runningTicks == -CYCLE / 2) {
			prevRunningTicks = CYCLE / 2;
			return;
		}

		if (runningTicks == CYCLE / 2 && be.getSpeed() != 0) {
			if (inWorld())
				applyInWorld();
			if (onDepot())
				applyOnDepot();

			if (!level.isClientSide()) {
				playActivationSound(level, worldPosition);
				be.sendData();
			}
		}

		if (!level.isClientSide() && runningTicks > CYCLE) {
			finished = true;
			running = false;
			particleItems.clear();
			entityScanCooldown = 0; // Create: the depot hands over the next item right away
			be.sendData();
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
		if (be.getSpeed() == 0)
			return;

		if (entityScanCooldown > 0)
			entityScanCooldown--;
		if (entityScanCooldown > 0)
			return;
		entityScanCooldown = ENTITY_SCAN;

		// Create: the depot below pushes its item to the press as soon as it arrives. Here the
		// press polls it with the entity scan (right after a cycle ends, then every 10 ticks).
		if (level.getBlockEntity(worldPosition.below(2)) instanceof DepotBlockEntity depot) {
			if (be.tryProcessOnDepot(depot, true))
				start(Mode.BELT);
			return;
		}

		for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class,
			new AABB(worldPosition.below()).deflate(.125f))) {
			if (!itemEntity.isAlive() || !itemEntity.onGround())
				continue;
			if (!be.tryProcessInWorld(itemEntity, true))
				continue;
			start(Mode.WORLD);
			return;
		}
	}

	private void playActivationSound(Level level, BlockPos pos) {
		// Create's AllSoundEvents.MECHANICAL_PRESS_ACTIVATION(_ON_BELT) are compounds of
		// these vanilla sounds.
		if (level.getBlockState(pos.below(2))
			.getSoundType() == SoundType.WOOL) {
			level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, .75f, 1f);
			level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, .15f, .75f);
			return;
		}
		float pitch = .75f + (Math.abs(be.getSpeed()) / 1024f);
		level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, .125f * .5f, pitch);
		level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, .5f * .5f, pitch);
	}

	protected void applyOnDepot() {
		Level level = be.getLevel();
		particleItems.clear();
		if (level == null || level.isClientSide())
			return;
		if (level.getBlockEntity(be.getBlockPos()
			.below(2)) instanceof DepotBlockEntity depot)
			be.tryProcessOnDepot(depot, false);
	}

	protected void applyInWorld() {
		Level level = be.getLevel();
		BlockPos worldPosition = be.getBlockPos();
		AABB bb = new AABB(worldPosition.below(1));
		boolean bulk = be.canProcessInBulk();

		particleItems.clear();

		if (level == null || level.isClientSide())
			return;

		for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, bb)) {
			if (!itemEntity.isAlive() || !itemEntity.onGround())
				continue;

			entityScanCooldown = 0;
			be.tryProcessInWorld(itemEntity, false);
			if (!bulk)
				break;
		}
	}

	public int getRunningTickSpeed() {
		float speed = be.getSpeed();
		if (speed == 0)
			return 0;
		return (int) Mth.lerp(Mth.clamp(Math.abs(speed) / 512f, 0, 1), 1, 60);
	}

	protected void spawnParticles() {
		if (particleItems.isEmpty())
			return;

		BlockPos worldPosition = be.getBlockPos();

		if (mode == Mode.BELT)
			particleItems.forEach(stack -> makePressingParticleEffect(Vec3.atCenterOf(worldPosition.below(2))
				.add(0, 8 / 16f, 0), stack));
		if (mode == Mode.WORLD)
			particleItems.forEach(stack -> makePressingParticleEffect(Vec3.atCenterOf(worldPosition.below(1))
				.add(0, -1 / 4f, 0), stack));

		particleItems.clear();
	}

	public void makePressingParticleEffect(Vec3 pos, ItemStack stack) {
		makePressingParticleEffect(pos, stack, be.getParticleAmount());
	}

	public void makePressingParticleEffect(Vec3 pos, ItemStack stack, int amount) {
		Level level = be.getLevel();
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

	/** Catnip VecHelper.offsetRandomly(Vec3.ZERO, r, radius). */
	static Vec3 offsetRandomly(RandomSource r, float radius) {
		return new Vec3((r.nextFloat() - .5f) * 2 * radius, (r.nextFloat() - .5f) * 2 * radius,
			(r.nextFloat() - .5f) * 2 * radius);
	}

	/** Head travel per mode, as in Create (BASIN kept for when the basin is ported). */
	public enum Mode {
		WORLD(1), BELT(19f / 16f), BASIN(22f / 16f);

		public final float headOffset;

		Mode(float headOffset) {
			this.headOffset = headOffset;
		}
	}

}
