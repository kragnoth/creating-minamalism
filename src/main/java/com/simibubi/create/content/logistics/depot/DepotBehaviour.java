package com.simibubi.create.content.logistics.depot;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Port of Create's DepotBehaviour: the held {@link TransportedItemStack} (slides to the centre), incoming stacks
 * (merging depots), an 8 slot processing output buffer, and the hand-off to a {@link BeltProcessingBehaviour} two
 * blocks above (press, later deployer / saw). Exposes {@link TransportedItemStackHandlerBehaviour} (fans, processors)
 * and {@link DirectBeltInputBehaviour} (items landing on it, later belts / chutes / funnels).
 * <p>
 * 26.1.2: the output buffer is a transfer API {@link ItemStacksResourceHandler}; the item capability is
 * {@link DepotItemHandler}. Create's DEPOT_SLIDE / DEPOT_PLOP play the vanilla sounds they wrap. A pulling belt
 * funnel above takes outputs and the held item. Not ported: the ejector / mounted variants.
 */
public class DepotBehaviour extends BlockEntityBehaviour implements Clearable {

	public static final BehaviourType<DepotBehaviour> TYPE = new BehaviourType<>();

	@Nullable TransportedItemStack heldItem;
	List<TransportedItemStack> incoming;
	OutputBuffer processingOutputBuffer;
	public DepotItemHandler itemHandler;
	TransportedItemStackHandlerBehaviour transportedHandler;
	Supplier<Integer> maxStackSize;
	Supplier<Boolean> canAcceptItems;
	Predicate<Direction> canFunnelsPullFrom;
	Consumer<ItemStack> onHeldInserted;
	Predicate<ItemStack> acceptedItems;
	boolean allowMerge;

	public DepotBehaviour(SmartBlockEntity be) {
		super(be);
		maxStackSize =
			() -> getHeldItemStack().isEmpty() ? Item.ABSOLUTE_MAX_STACK_SIZE : getHeldItemStack().getMaxStackSize();
		canAcceptItems = () -> true;
		canFunnelsPullFrom = $ -> true;
		acceptedItems = $ -> true;
		onHeldInserted = $ -> {
		};
		incoming = new ArrayList<>();
		itemHandler = new DepotItemHandler(this);
		processingOutputBuffer = new OutputBuffer(8);
	}

	/** Create: an ItemStackHandler(8) that notifies the block entity on change. */
	public class OutputBuffer extends ItemStacksResourceHandler {
		public OutputBuffer(int size) {
			super(size);
		}

		public ItemStack getStackInSlot(int slot) {
			return stacks.get(slot);
		}

		public void setStackInSlot(int slot, ItemStack stack) {
			set(slot, ItemResource.of(stack), stack.isEmpty() ? 0 : stack.getCount());
		}

		/** Takes up to {@code amount} from the slot, outside any transaction. */
		public ItemStack extractItem(int slot, int amount) {
			ItemStack stack = stacks.get(slot);
			if (stack.isEmpty())
				return ItemStack.EMPTY;
			ItemStack taken = stack.copyWithCount(Math.min(amount, stack.getCount()));
			setStackInSlot(slot, stack.copyWithCount(stack.getCount() - taken.getCount()));
			return taken;
		}

		public int getSlots() {
			return size();
		}

		public void clear() {
			for (int i = 0; i < size(); i++)
				stacks.set(i, ItemStack.EMPTY);
		}

		@Override
		protected void onContentsChanged(int index, ItemStack previousContents) {
			blockEntity.notifyUpdate();
		}
	}

	public void enableMerging() {
		allowMerge = true;
	}

	public DepotBehaviour withCallback(Consumer<ItemStack> changeListener) {
		onHeldInserted = changeListener;
		return this;
	}

	public DepotBehaviour onlyAccepts(Predicate<ItemStack> filter) {
		acceptedItems = filter;
		return this;
	}

	/** Runs on both sides (the depot ticks on the client for the slide-in animation). */
	@Override
	public void tick() {
		super.tick();

		Level world = blockEntity.getLevel();

		for (Iterator<TransportedItemStack> iterator = incoming.iterator(); iterator.hasNext(); ) {
			TransportedItemStack ts = iterator.next();
			if (!tick(ts))
				continue;
			if (world.isClientSide())
				continue;
			if (heldItem == null) {
				heldItem = ts;
			} else {
				if (!canItemStackAmountsStack(heldItem.stack, ts.stack)) {
					Vec3 vec = Vec3.atCenterOf(blockEntity.getBlockPos());
					Containers.dropItemStack(blockEntity.getLevel(), vec.x, vec.y + .5f, vec.z, ts.stack);
				} else {
					heldItem.stack.grow(ts.stack.getCount());
				}
			}
			iterator.remove();
			blockEntity.notifyUpdate();
		}

		if (heldItem == null)
			return;
		if (!tick(heldItem))
			return;

		BlockPos pos = blockEntity.getBlockPos();

		if (world.isClientSide())
			return;
		if (handleBeltFunnelOutput())
			return;

		BeltProcessingBehaviour processingBehaviour =
			BlockEntityBehaviour.get(world, pos.above(2), BeltProcessingBehaviour.TYPE);
		if (processingBehaviour == null)
			return;
		if (!heldItem.locked && BeltProcessingBehaviour.isBlocked(world, pos))
			return;

		ItemStack previousItem = heldItem.stack;
		boolean wasLocked = heldItem.locked;
		ProcessingResult result = wasLocked ? processingBehaviour.handleHeldItem(heldItem, transportedHandler)
			: processingBehaviour.handleReceivedItem(heldItem, transportedHandler);
		if (heldItem == null || result == ProcessingResult.REMOVE) {
			heldItem = null;
			blockEntity.sendData();
			return;
		}

		heldItem.locked = result == ProcessingResult.HOLD;
		if (heldItem.locked != wasLocked || !ItemStack.matches(previousItem, heldItem.stack))
			blockEntity.sendData();
	}

	/** Create: a pulling belt funnel above takes the outputs first, then the held item. */
	private boolean handleBeltFunnelOutput() {
		BlockState funnel = getWorld().getBlockState(getPos().above());
		Direction funnelFacing = AbstractFunnelBlock.getFunnelFacing(funnel);
		if (funnelFacing == null || !canFunnelsPullFrom.test(funnelFacing.getOpposite()))
			return false;
		DirectBeltInputBehaviour input = blockEntity.getBehaviour(DirectBeltInputBehaviour.TYPE);
		if (input == null)
			return false;

		for (int slot = 0; slot < processingOutputBuffer.getSlots(); slot++) {
			ItemStack previousItem = processingOutputBuffer.getStackInSlot(slot);
			if (previousItem.isEmpty())
				continue;
			ItemStack afterInsert = input.tryExportingToBeltFunnel(previousItem, null, false);
			if (afterInsert == null)
				return false;
			if (previousItem.getCount() != afterInsert.getCount()) {
				processingOutputBuffer.setStackInSlot(slot, afterInsert);
				blockEntity.notifyUpdate();
				return true;
			}
		}

		ItemStack previousItem = heldItem.stack;
		ItemStack afterInsert = input.tryExportingToBeltFunnel(previousItem, null, false);
		if (afterInsert == null)
			return false;
		if (previousItem.getCount() != afterInsert.getCount()) {
			if (afterInsert.isEmpty())
				heldItem = null;
			else
				heldItem.stack = afterInsert;
			blockEntity.notifyUpdate();
			return true;
		}

		return false;
	}

	protected boolean tick(TransportedItemStack heldItem) {
		heldItem.prevBeltPosition = heldItem.beltPosition;
		heldItem.prevSideOffset = heldItem.sideOffset;
		float diff = .5f - heldItem.beltPosition;
		if (diff > 1 / 512f) {
			if (diff > 1 / 32f && !BeltHelper.isItemUpright(heldItem.stack))
				heldItem.angle += 1;
			heldItem.beltPosition += diff / 4f;
		}
		return diff < 1 / 16f;
	}

	@Override
	public void clearContent() {
		processingOutputBuffer.clear();
		incoming.clear();
		heldItem = null;
	}

	@Override
	public void destroy() {
		super.destroy();
		Level level = getWorld();
		BlockPos pos = getPos();
		for (int i = 0; i < processingOutputBuffer.getSlots(); i++)
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), processingOutputBuffer.getStackInSlot(i)
				.copy());
		for (TransportedItemStack transportedItemStack : incoming)
			Block.popResource(level, pos, transportedItemStack.stack);
		if (!getHeldItemStack().isEmpty())
			Block.popResource(level, pos, getHeldItemStack());
	}

	@Override
	public void unload() {
		if (itemHandler != null)
			blockEntity.invalidateCapabilities();
	}

	@Override
	public void write(ValueOutput compound, boolean clientPacket) {
		if (heldItem != null)
			heldItem.write(compound.child("HeldItem"));
		processingOutputBuffer.serialize(compound.child("OutputBuffer"));
		if (canMergeItems() && !incoming.isEmpty()) {
			ValueOutput.ValueOutputList list = compound.childrenList("Incoming");
			for (TransportedItemStack stack : incoming)
				stack.write(list.addChild());
		}
	}

	@Override
	public void read(ValueInput compound, boolean clientPacket) {
		heldItem = null;
		compound.child("HeldItem")
			.ifPresent(c -> {
				TransportedItemStack read = TransportedItemStack.read(c);
				if (!read.stack.isEmpty())
					heldItem = read;
			});
		processingOutputBuffer.clear();
		processingOutputBuffer.deserialize(compound.childOrEmpty("OutputBuffer"));
		if (canMergeItems()) {
			incoming = new ArrayList<>();
			for (ValueInput c : compound.childrenListOrEmpty("Incoming")) {
				TransportedItemStack read = TransportedItemStack.read(c);
				if (!read.stack.isEmpty())
					incoming.add(read);
			}
		}
	}

	public void addSubBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(new DirectBeltInputBehaviour(blockEntity).allowingBeltFunnels()
			.setInsertionHandler(this::tryInsertingFromSide)
			.considerOccupiedWhen(this::isOccupied));
		transportedHandler = new TransportedItemStackHandlerBehaviour(blockEntity, this::applyToAllItems)
			.withStackPlacement(this::getWorldPositionOf);
		behaviours.add(transportedHandler);
	}

	public ItemStack getHeldItemStack() {
		return heldItem == null ? ItemStack.EMPTY : heldItem.stack;
	}

	public @Nullable TransportedItemStack getHeldItem() {
		return heldItem;
	}

	public boolean canMergeItems() {
		return allowMerge;
	}

	public int getPresentStackSize() {
		int cumulativeStackSize = 0;
		cumulativeStackSize += getHeldItemStack().getCount();
		for (int slot = 0; slot < processingOutputBuffer.getSlots(); slot++)
			cumulativeStackSize += processingOutputBuffer.getStackInSlot(slot)
				.getCount();
		return cumulativeStackSize;
	}

	public int getRemainingSpace(ItemStack toInsert) {
		int cumulativeStackSize = getPresentStackSize();
		for (TransportedItemStack transportedItemStack : incoming)
			cumulativeStackSize += transportedItemStack.stack.getCount();

		int depotSlotMaxStackSize = maxStackSize.get() == 0 ? Item.ABSOLUTE_MAX_STACK_SIZE : maxStackSize.get();
		int itemMaxStackSize = toInsert.getMaxStackSize();
		return Math.min(depotSlotMaxStackSize, itemMaxStackSize) - cumulativeStackSize;
	}

	public ItemStack insert(TransportedItemStack heldItem, boolean simulate) {
		return insert(heldItem, simulate, true);
	}

	/** Port: {@code effects} false skips the sound and insert callback (transfer API transactions add them on commit). */
	ItemStack insert(TransportedItemStack heldItem, boolean simulate, boolean effects) {
		if (!canAcceptItems.get())
			return heldItem.stack;
		if (!acceptedItems.test(heldItem.stack))
			return heldItem.stack;

		if (canMergeItems()) {
			int remainingSpace = getRemainingSpace(heldItem.stack);
			ItemStack inserted = heldItem.stack;
			if (remainingSpace <= 0)
				return inserted;
			if (this.heldItem != null && !canItemStackAmountsStack(this.heldItem.stack, inserted))
				return inserted;

			ItemStack returned = ItemStack.EMPTY;
			if (remainingSpace < inserted.getCount()) {
				returned = heldItem.stack.copyWithCount(inserted.getCount() - remainingSpace);
				if (!simulate) {
					TransportedItemStack copy = heldItem.copy();
					copy.stack.setCount(remainingSpace);
					if (this.heldItem != null)
						incoming.add(copy);
					else
						this.heldItem = copy;
				}
			} else {
				if (!simulate) {
					if (this.heldItem != null)
						incoming.add(heldItem);
					else
						this.heldItem = heldItem;
				}
			}
			return returned;
		}

		ItemStack returned = ItemStack.EMPTY;
		int maxCount = heldItem.stack.getMaxStackSize();
		boolean stackTooLarge = maxCount < heldItem.stack.getCount();
		if (stackTooLarge)
			returned = heldItem.stack.copyWithCount(heldItem.stack.getCount() - maxCount);

		if (simulate)
			return returned;

		if (effects && this.isEmpty())
			playInsertSound(heldItem.insertedFrom);

		if (stackTooLarge) {
			heldItem = heldItem.copy();
			heldItem.stack.setCount(maxCount);
		}

		this.heldItem = heldItem;
		if (effects)
			onHeldInserted.accept(heldItem.stack);
		return returned;
	}

	/** Create: AllSoundEvents.DEPOT_SLIDE (sand break .125, 1.5) / DEPOT_PLOP (item frame add .25, 1.25). */
	void playInsertSound(Direction insertedFrom) {
		Level level = getWorld();
		if (level == null || level.isClientSide())
			return;
		if (insertedFrom.getAxis()
			.isHorizontal())
			level.playSound(null, getPos(), SoundEvents.SAND_BREAK, SoundSource.BLOCKS, .125f, 1.5f);
		else
			level.playSound(null, getPos(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .25f, 1.25f);
	}

	public void setHeldItem(@Nullable TransportedItemStack heldItem) {
		this.heldItem = heldItem;
	}

	public void removeHeldItem() {
		this.heldItem = null;
	}

	public void setCenteredHeldItem(TransportedItemStack heldItem) {
		this.heldItem = heldItem;
		this.heldItem.beltPosition = 0.5f;
		this.heldItem.prevBeltPosition = 0.5f;
	}

	private boolean isOccupied(Direction side) {
		if (!getHeldItemStack().isEmpty() && !canMergeItems())
			return true;
		if (!isOutputEmpty() && !canMergeItems())
			return true;
		if (!canAcceptItems.get())
			return true;
		return false;
	}

	private ItemStack tryInsertingFromSide(TransportedItemStack transportedStack, Direction side, boolean simulate) {
		ItemStack inserted = transportedStack.stack;

		if (isOccupied(side))
			return inserted;

		int size = transportedStack.stack.getCount();
		transportedStack = transportedStack.copy();
		transportedStack.beltPosition = side.getAxis()
			.isVertical() ? .5f : 0;
		transportedStack.insertedFrom = side;
		transportedStack.prevSideOffset = transportedStack.sideOffset;
		transportedStack.prevBeltPosition = transportedStack.beltPosition;
		ItemStack remainder = insert(transportedStack, simulate);
		if (remainder.getCount() != size)
			blockEntity.notifyUpdate();

		return remainder;
	}

	private void applyToAllItems(float maxDistanceFromCentre,
		Function<TransportedItemStack, @Nullable TransportedResult> processFunction) {
		if (heldItem == null)
			return;
		if (.5f - heldItem.beltPosition > maxDistanceFromCentre)
			return;

		boolean dirty = false;
		TransportedItemStack transportedItemStack = heldItem;
		ItemStack stackBefore = transportedItemStack.stack.copy();
		TransportedResult result = processFunction.apply(transportedItemStack);
		if (result == null || result.didntChangeFrom(stackBefore))
			return;

		dirty = true;
		heldItem = null;
		if (result.hasHeldOutput())
			setCenteredHeldItem(result.getHeldOutput());

		for (TransportedItemStack added : result.getOutputs()) {
			if (getHeldItemStack().isEmpty()) {
				setCenteredHeldItem(added);
				continue;
			}
			ItemStack remainder = ItemUtil.insertItemReturnRemaining(processingOutputBuffer, added.stack, false, null);
			Vec3 vec = Vec3.atCenterOf(blockEntity.getBlockPos());
			Containers.dropItemStack(blockEntity.getLevel(), vec.x, vec.y + .5f, vec.z, remainder);
		}

		if (dirty)
			blockEntity.notifyUpdate();
	}

	public boolean isEmpty() {
		return heldItem == null && isOutputEmpty();
	}

	public boolean isOutputEmpty() {
		for (int i = 0; i < processingOutputBuffer.getSlots(); i++)
			if (!processingOutputBuffer.getStackInSlot(i)
				.isEmpty())
				return false;
		return true;
	}

	public OutputBuffer getProcessingOutputBuffer() {
		return processingOutputBuffer;
	}

	private Vec3 getWorldPositionOf(TransportedItemStack transported) {
		return Vec3.atCenterOf(blockEntity.getBlockPos());
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	public boolean isItemValid(ItemStack stack) {
		return acceptedItems.test(stack);
	}

	/** Catnip ItemHelper.canItemStackAmountsStack. */
	static boolean canItemStackAmountsStack(ItemStack a, ItemStack b) {
		return ItemHelper.canItemStackAmountsStack(a, b);
	}
}
