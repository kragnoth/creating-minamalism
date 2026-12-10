package com.simibubi.create.foundation.blockEntity.behaviour.fluid;

import java.util.function.Consumer;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.animation.LerpedFloat;
import com.simibubi.create.foundation.lib.animation.LerpedFloat.Chaser;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's SmartFluidTankBehaviour on NeoForge's transfer API: a block entity's fluid tanks (one or more
 * segments of equal capacity), exposed as one {@link Tanks} handler (index = tank) for
 * {@code Capabilities.Fluid.BLOCK}. Each segment keeps a smoothed fill level for rendering; changes sync to the
 * client at most every {@value #SYNC_RATE} ticks. Same save keys as Create ({@code <Type>Tanks} list of
 * {@code TankContent} / {@code Level}).
 * <p>
 * 26.1.2 / port changes: Create's {@code SmartFluidTank}s + {@code CombinedTankWrapper} are one
 * {@link FluidStacksResourceHandler}; "enforce variety" (a fluid only ever fills the tank already holding it) and
 * the insertion / extraction switches are checks in {@link Tanks#insert} / {@link Tanks#extract};
 * {@link Tanks#forceInsert} / {@link Tanks#forceExtract} bypass the switches (Create's {@code forceFill}).
 */
public class SmartFluidTankBehaviour extends BlockEntityBehaviour {

	public static final BehaviourType<SmartFluidTankBehaviour> TYPE = new BehaviourType<>(),
		INPUT = new BehaviourType<>("Input"), OUTPUT = new BehaviourType<>("Output");

	private static final int SYNC_RATE = 8;

	protected int syncCooldown;
	protected boolean queuedSync;
	protected TankSegment[] tanks;
	protected Tanks handler;
	protected boolean extractionAllowed;
	protected boolean insertionAllowed;
	protected Runnable fluidUpdateCallback;

	private final BehaviourType<SmartFluidTankBehaviour> behaviourType;

	public static SmartFluidTankBehaviour single(SmartBlockEntity be, int capacity) {
		return new SmartFluidTankBehaviour(TYPE, be, 1, capacity, false);
	}

	public SmartFluidTankBehaviour(BehaviourType<SmartFluidTankBehaviour> type, SmartBlockEntity be, int tanks,
		int tankCapacity, boolean enforceVariety) {
		super(be);
		insertionAllowed = true;
		extractionAllowed = true;
		behaviourType = type;
		handler = new Tanks(tanks, tankCapacity, enforceVariety);
		this.tanks = new TankSegment[tanks];
		for (int i = 0; i < tanks; i++)
			this.tanks[i] = new TankSegment(i);
		fluidUpdateCallback = () -> {
		};
	}

	public SmartFluidTankBehaviour whenFluidUpdates(Runnable fluidUpdateCallback) {
		this.fluidUpdateCallback = fluidUpdateCallback;
		return this;
	}

	public SmartFluidTankBehaviour allowInsertion() {
		insertionAllowed = true;
		return this;
	}

	public SmartFluidTankBehaviour allowExtraction() {
		extractionAllowed = true;
		return this;
	}

	public SmartFluidTankBehaviour forbidInsertion() {
		insertionAllowed = false;
		return this;
	}

	public SmartFluidTankBehaviour forbidExtraction() {
		extractionAllowed = false;
		return this;
	}

	@Override
	public void initialize() {
		super.initialize();
		if (getWorld().isClientSide())
			return;
		forEach(ts -> {
			ts.fluidLevel.forceNextSync();
			ts.onFluidStackChanged();
		});
	}

	@Override
	public void tick() {
		super.tick();

		if (syncCooldown > 0) {
			syncCooldown--;
			if (syncCooldown == 0 && queuedSync)
				updateFluids();
		}

		forEach(ts -> ts.getFluidLevel()
			.tickChaser());
	}

	public void sendDataImmediately() {
		syncCooldown = 0;
		queuedSync = false;
		updateFluids();
	}

	public void sendDataLazily() {
		if (syncCooldown > 0) {
			queuedSync = true;
			return;
		}
		updateFluids();
		queuedSync = false;
		syncCooldown = SYNC_RATE;
	}

	protected void updateFluids() {
		fluidUpdateCallback.run();
		blockEntity.sendData();
		blockEntity.setChanged();
	}

	@Override
	public void unload() {
		super.unload();
		blockEntity.getLevel()
			.invalidateCapabilities(getPos());
	}

	public TankSegment getPrimaryTank() {
		return tanks[0];
	}

	public TankSegment[] getTanks() {
		return tanks;
	}

	public boolean isEmpty() {
		for (int i = 0; i < handler.size(); i++)
			if (handler.getAmountAsLong(i) > 0)
				return false;
		return true;
	}

	public void forEach(Consumer<TankSegment> action) {
		for (TankSegment tankSegment : tanks)
			action.accept(tankSegment);
	}

	/** The handler to expose as {@code Capabilities.Fluid.BLOCK} (Create's {@code getCapability()}). */
	public Tanks getCapability() {
		return handler;
	}

	@Override
	public void write(ValueOutput nbt, boolean clientPacket) {
		super.write(nbt, clientPacket);
		ValueOutput.ValueOutputList tanksNBT = nbt.childrenList(getType().getName() + "Tanks");
		forEach(ts -> ts.write(tanksNBT.addChild()));
	}

	@Override
	public void read(ValueInput nbt, boolean clientPacket) {
		super.read(nbt, clientPacket);
		int index = 0;
		for (ValueInput c : nbt.childrenListOrEmpty(getType().getName() + "Tanks")) {
			if (index >= tanks.length)
				break;
			tanks[index++].read(c, clientPacket);
		}
	}

	@Override
	public BehaviourType<?> getType() {
		return behaviourType;
	}

	/** All tanks of this behaviour, one index per tank. */
	public class Tanks extends FluidStacksResourceHandler {

		private final boolean enforceVariety;
		private boolean bypass;

		public Tanks(int size, int capacity, boolean enforceVariety) {
			super(size, capacity);
			this.enforceVariety = enforceVariety;
		}

		public int getCapacity() {
			return capacity;
		}

		public FluidStack getFluid(int index) {
			return stacks.get(index);
		}

		/** Overwrites a tank (sync / internal use). */
		public void setFluid(int index, FluidStack stack) {
			set(index, FluidResource.of(stack), stack.getAmount());
		}

		/** Overwrites a tank without change callbacks (loading saved / synced data). */
		void loadFluid(int index, FluidStack stack) {
			stacks.set(index, stack);
		}

		@Override
		public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (!insertionAllowed && !bypass)
				return 0;
			if (enforceVariety && !resource.isEmpty()) {
				for (int i = 0; i < size(); i++) {
					if (i == index)
						continue;
					if (resource.matches(stacks.get(i)))
						return 0;
				}
			}
			return super.insert(index, resource, amount, transaction);
		}

		@Override
		public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
			if (!extractionAllowed && !bypass)
				return 0;
			return super.extract(index, resource, amount, transaction);
		}

		/** Insert ignoring {@link #forbidInsertion()} (machine outputs). */
		public int forceInsert(FluidResource resource, int amount, TransactionContext transaction) {
			bypass = true;
			try {
				int inserted = 0;
				for (int i = 0; i < size() && inserted < amount; i++)
					inserted += insert(i, resource, amount - inserted, transaction);
				return inserted;
			} finally {
				bypass = false;
			}
		}

		/** Extract ignoring {@link #forbidExtraction()} (machine inputs). */
		public int forceExtract(int index, FluidResource resource, int amount, TransactionContext transaction) {
			bypass = true;
			try {
				return extract(index, resource, amount, transaction);
			} finally {
				bypass = false;
			}
		}

		@Override
		protected void onContentsChanged(int index, FluidStack previousContents) {
			super.onContentsChanged(index, previousContents);
			tanks[index].onFluidStackChanged();
		}
	}

	public class TankSegment {

		protected final int index;
		protected LerpedFloat fluidLevel;
		protected FluidStack renderedFluid;

		public TankSegment(int index) {
			this.index = index;
			fluidLevel = LerpedFloat.linear()
				.startWithValue(0)
				.chase(0, .25, Chaser.EXP);
			renderedFluid = FluidStack.EMPTY;
		}

		public FluidStack getFluid() {
			return handler.getFluid(index);
		}

		public int getCapacity() {
			return handler.getCapacity();
		}

		public void onFluidStackChanged() {
			if (!blockEntity.hasLevel())
				return;
			fluidLevel.chase(getFluid().getAmount() / (float) getCapacity(), .25, Chaser.EXP);
			if (!getWorld().isClientSide())
				sendDataLazily();
		}

		public FluidStack getRenderedFluid() {
			return renderedFluid;
		}

		public LerpedFloat getFluidLevel() {
			return fluidLevel;
		}

		public float getTotalUnits(float partialTicks) {
			return fluidLevel.getValue(partialTicks) * getCapacity();
		}

		void write(ValueOutput compound) {
			compound.store("TankContent", FluidStack.OPTIONAL_CODEC, getFluid());
			fluidLevel.write(compound.child("Level"));
		}

		void read(ValueInput compound, boolean clientPacket) {
			FluidStack stack = compound.read("TankContent", FluidStack.OPTIONAL_CODEC)
				.orElse(FluidStack.EMPTY);
			handler.loadFluid(index, stack);
			fluidLevel.read(compound.childOrEmpty("Level"), clientPacket);
			if (!stack.isEmpty())
				renderedFluid = stack;
		}

		public boolean isEmpty(float partialTicks) {
			if (getRenderedFluid().isEmpty())
				return true;
			return getTotalUnits(partialTicks) < 1;
		}
	}

}
