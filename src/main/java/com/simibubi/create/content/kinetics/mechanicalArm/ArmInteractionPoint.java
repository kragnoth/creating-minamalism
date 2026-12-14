package com.simibubi.create.content.kinetics.mechanicalArm;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's ArmInteractionPoint. 26.1.2 / port changes: item access on the transfer API
 * ({@code ResourceHandler<ItemResource>}, {@link ItemHelper#insertItemStacked}); NBT with codecs; no contraption
 * {@code transformPos}; types come from {@link ArmInteractionPointType}'s id map.
 */
public class ArmInteractionPoint {

	protected final ArmInteractionPointType type;
	protected Level level;
	protected final BlockPos pos;
	protected Mode mode = Mode.DEPOSIT;

	protected BlockState cachedState;
	protected BlockCapabilityCache<ResourceHandler<ItemResource>, @Nullable Direction> cachedHandler;
	protected ArmAngleTarget cachedAngles;

	public ArmInteractionPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
		this.type = type;
		this.level = level;
		this.pos = pos;
		this.cachedState = state;
	}

	public ArmInteractionPointType getType() {
		return type;
	}

	public Level getLevel() {
		return level;
	}

	public void setLevel(Level level) {
		this.level = level;
	}

	public BlockPos getPos() {
		return pos;
	}

	public Mode getMode() {
		return mode;
	}

	public void cycleMode() {
		mode = mode == Mode.DEPOSIT ? Mode.TAKE : Mode.DEPOSIT;
	}

	protected Vec3 getInteractionPositionVector() {
		return VecHelper.getCenterOf(pos);
	}

	protected Direction getInteractionDirection() {
		return Direction.DOWN;
	}

	public ArmAngleTarget getTargetAngles(BlockPos armPos, boolean ceiling) {
		if (cachedAngles == null)
			cachedAngles =
				new ArmAngleTarget(armPos, getInteractionPositionVector(), getInteractionDirection(), ceiling);

		return cachedAngles;
	}

	public void updateCachedState() {
		cachedState = level.getBlockState(pos);
	}

	public boolean isValid() {
		updateCachedState();
		return type.canCreatePoint(level, pos, cachedState);
	}

	public void keepAlive() {
	}

	@Nullable
	protected ResourceHandler<ItemResource> getHandler(ArmBlockEntity armBlockEntity) {
		if (cachedHandler == null && level instanceof ServerLevel serverLevel) {
			BlockEntity be = level.getBlockEntity(pos);
			if (be == null)
				return null;
			cachedHandler = BlockCapabilityCache.create(Capabilities.Item.BLOCK, serverLevel, pos, Direction.UP,
				() -> !armBlockEntity.isRemoved(), () -> cachedHandler = null);
		}
		return cachedHandler == null ? null : cachedHandler.getCapability();
	}

	public ItemStack insert(ArmBlockEntity armBlockEntity, ItemStack stack, boolean simulate) {
		ResourceHandler<ItemResource> handler = getHandler(armBlockEntity);
		if (handler == null)
			return stack;
		return ItemHelper.insertItemStacked(handler, stack, simulate);
	}

	public ItemStack extract(ArmBlockEntity armBlockEntity, int slot, int amount, boolean simulate) {
		return extractFrom(getHandler(armBlockEntity), slot, amount, simulate);
	}

	/** Create's {@code handler.extractItem(slot, amount, simulate)} on the transfer API. */
	public static ItemStack extractFrom(@Nullable ResourceHandler<ItemResource> handler, int slot, int amount,
		boolean simulate) {
		if (handler == null || slot < 0 || slot >= handler.size())
			return ItemStack.EMPTY;
		ItemResource resource = handler.getResource(slot);
		int inSlot = handler.getAmountAsInt(slot);
		if (resource.isEmpty() || inSlot <= 0)
			return ItemStack.EMPTY;
		try (Transaction tx = Transaction.open(null)) {
			int taken = handler.extract(slot, resource, Math.min(amount, inSlot), tx);
			if (taken <= 0)
				return ItemStack.EMPTY;
			if (!simulate)
				tx.commit();
			return resource.toStack(taken);
		}
	}

	public ItemStack extract(ArmBlockEntity armBlockEntity, int slot, boolean simulate) {
		return extract(armBlockEntity, slot, Item.ABSOLUTE_MAX_STACK_SIZE, simulate);
	}

	public int getSlotCount(ArmBlockEntity armBlockEntity) {
		ResourceHandler<ItemResource> handler = getHandler(armBlockEntity);
		if (handler == null)
			return 0;
		return handler.size();
	}

	protected void serialize(CompoundTag nbt, BlockPos anchor) {
		nbt.putString("Mode", mode.name());
	}

	protected void deserialize(CompoundTag nbt, BlockPos anchor) {
		String name = nbt.getStringOr("Mode", "");
		mode = Mode.DEPOSIT;
		for (Mode value : Mode.values())
			if (value.name().equals(name))
				mode = value;
	}

	public final CompoundTag serialize(BlockPos anchor) {
		Identifier key = ArmInteractionPointType.getId(type);
		if (key == null)
			throw new IllegalArgumentException("Could not get id for ArmInteractionPointType " + type + "!");

		CompoundTag nbt = new CompoundTag();
		nbt.putString("Type", key.toString());
		nbt.store("Pos", BlockPos.CODEC, pos.subtract(anchor));
		serialize(nbt, anchor);
		return nbt;
	}

	@Nullable
	public static ArmInteractionPoint deserialize(CompoundTag nbt, Level level, BlockPos anchor) {
		Identifier id = Identifier.tryParse(nbt.getStringOr("Type", ""));
		if (id == null)
			return null;
		ArmInteractionPointType type = ArmInteractionPointType.get(id);
		if (type == null)
			return null;
		BlockPos relative = nbt.read("Pos", BlockPos.CODEC).orElse(null);
		if (relative == null)
			return null;
		BlockPos pos = relative.offset(anchor);
		BlockState state = level.getBlockState(pos);
		if (!type.canCreatePoint(level, pos, state))
			return null;
		ArmInteractionPoint point = type.createPoint(level, pos, state);
		if (point == null)
			return null;
		point.deserialize(nbt, anchor);
		return point;
	}

	public static boolean isInteractable(Level level, BlockPos pos, BlockState state) {
		return ArmInteractionPointType.getPrimaryType(level, pos, state) != null;
	}

	@Nullable
	public static ArmInteractionPoint create(Level level, BlockPos pos, BlockState state) {
		ArmInteractionPointType type = ArmInteractionPointType.getPrimaryType(level, pos, state);
		if (type == null)
			return null;
		return type.createPoint(level, pos, state);
	}

	public enum Mode {
		DEPOSIT("mechanical_arm.deposit_to", 0xDDC166),
		TAKE("mechanical_arm.extract_from", 0x7FCDE0);

		private final String translationKey;
		private final int color;

		Mode(String translationKey, int color) {
			this.translationKey = translationKey;
			this.color = color;
		}

		public String getTranslationKey() {
			return translationKey;
		}

		public int getColor() {
			return color;
		}
	}

	/** Create: rotates / mirrors the saved position (relative to the arm) with the contraption. */
	public static void transformPos(CompoundTag nbt, StructureTransform transform) {
		nbt.read("Pos", BlockPos.CODEC)
			.ifPresent(pos -> nbt.store("Pos", BlockPos.CODEC, transform.applyWithoutOffset(pos)));
	}

}
