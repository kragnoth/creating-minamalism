package com.simibubi.create.foundation.blockEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.api.event.BlockEntityBehaviourEvent;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Port of Create's SmartBlockEntity: one-time initialisation, ticking (plus Create's lazy tick), the read/write split,
 * client syncing via {@link #sendData()}, and (phase J) Create's behaviour container: {@link #addBehaviours},
 * {@link #getBehaviour}, behaviours ticked / saved / synced / destroyed with the block entity, and
 * {@link BlockEntityBehaviourEvent} for addons.
 * <p>
 * 26.1.2 changes: NBT read/write became {@link ValueInput} / {@link ValueOutput}. Sync packets are built from
 * {@link #getUpdateTag}, which runs {@link #write} with clientPacket = true; disk saves use false. Create's
 * {@code IBE.onRemove -> destroy()} is driven by {@link #preRemoveSideEffects}; {@code remove()} / {@code invalidate()}
 * by {@link #setRemoved()} as in Create.
 * <p>
 * Ticks on both sides through the default {@code IBE} ticker, as in Create: guard server-only work (inventory,
 * recipes, {@code sendData} / {@code setChanged}, drops) with {@code level.isClientSide()}. Not ported: virtual
 * (ponder) mode, advancement behaviours, schematic item requirements, menus.
 */
public abstract class SmartBlockEntity extends BlockEntity {

	private final Map<BehaviourType<?>, BlockEntityBehaviour> behaviours = new Reference2ObjectArrayMap<>();
	private boolean initialized = false;
	private boolean firstNbtRead = true;
	/** True while building the client sync tag, so {@link #write} sees clientPacket = true as in Create. */
	private boolean writingClientPacket = false;
	protected int lazyTickRate;
	protected int lazyTickCounter;
	private boolean chunkUnloaded;

	public SmartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		setLazyTickRate(10);

		ArrayList<BlockEntityBehaviour> list = new ArrayList<>();
		addBehaviours(list);
		list.forEach(b -> behaviours.put(b.getType(), b));
	}

	public abstract void addBehaviours(List<BlockEntityBehaviour> behaviours);

	/**
	 * Gets called just before reading block entity data for behaviours. Register
	 * anything here that depends on your custom BE data.
	 */
	public void addBehavioursDeferred(List<BlockEntityBehaviour> behaviours) {}

	public void setLazyTickRate(int slowTickRate) {
		this.lazyTickRate = slowTickRate;
		this.lazyTickCounter = slowTickRate;
	}

	/** Called every {@code lazyTickRate} ticks. */
	public void lazyTick() {}

	/** Called once on the first tick after the block entity is in the level. */
	public void initialize() {
		if (firstNbtRead) {
			firstNbtRead = false;
			NeoForge.EVENT_BUS.post(new BlockEntityBehaviourEvent(this, behaviours));
		}

		forEachBehaviour(BlockEntityBehaviour::initialize);
		lazyTick();
	}

	/** Tick, driven by {@link com.simibubi.create.foundation.block.IBE#getTicker}. */
	public void tick() {
		if (!initialized && hasLevel()) {
			initialize();
			initialized = true;
		}

		if (lazyTickCounter-- <= 0) {
			lazyTickCounter = lazyTickRate;
			lazyTick();
		}

		forEachBehaviour(BlockEntityBehaviour::tick);
	}

	/**
	 * Hook only these in future subclasses of STE
	 */
	protected void write(ValueOutput output, boolean clientPacket) {
		forEachBehaviour(tb -> tb.write(output, clientPacket));
	}

	/**
	 * Hook only these in future subclasses of STE
	 */
	protected void read(ValueInput input, boolean clientPacket) {
		if (firstNbtRead) {
			firstNbtRead = false;
			ArrayList<BlockEntityBehaviour> list = new ArrayList<>();
			addBehavioursDeferred(list);
			list.forEach(b -> behaviours.put(b.getType(), b));
			NeoForge.EVENT_BUS.post(new BlockEntityBehaviourEvent(this, behaviours));
		}
		forEachBehaviour(tb -> tb.read(input, clientPacket));
	}

	@Override
	protected final void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		write(output, writingClientPacket);
	}

	@Override
	protected final void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		read(input, level != null && level.isClientSide());
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		writingClientPacket = true;
		try {
			return saveWithoutMetadata(registries);
		} finally {
			writingClientPacket = false;
		}
	}

	public void sendData() {
		if (level == null || level.isClientSide())
			return;
		setChanged();
		BlockState state = getBlockState();
		level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
	}

	/** Create: SyncedBlockEntity.notifyUpdate. */
	public void notifyUpdate() {
		setChanged();
		sendData();
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		chunkUnloaded = true;
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		if (!chunkUnloaded)
			remove();
		invalidate();
	}

	/**
	 * Block destroyed or Chunk unloaded. Usually invalidates capabilities
	 */
	public void invalidate() {
		forEachBehaviour(BlockEntityBehaviour::unload);
	}

	/**
	 * Block destroyed or picked up by a contraption. Usually detaches kinetics
	 */
	public void remove() {}

	/**
	 * Block destroyed or replaced (Create: requires the block to call IBE::onRemove; here driven by
	 * {@link #preRemoveSideEffects}).
	 */
	public void destroy() {
		forEachBehaviour(BlockEntityBehaviour::destroy);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		destroy();
	}

	@SuppressWarnings("unchecked")
	public <T extends BlockEntityBehaviour> @Nullable T getBehaviour(BehaviourType<T> type) {
		return (T) behaviours.get(type);
	}

	public void forEachBehaviour(Consumer<BlockEntityBehaviour> action) {
		getAllBehaviours().forEach(action);
	}

	public Collection<BlockEntityBehaviour> getAllBehaviours() {
		return behaviours.values();
	}

	public void attachBehaviourLate(BlockEntityBehaviour behaviour) {
		behaviours.put(behaviour.getType(), behaviour);
		behaviour.blockEntity = this;
		behaviour.initialize();
	}

	public void removeBehaviour(BehaviourType<?> type) {
		BlockEntityBehaviour remove = behaviours.remove(type);
		if (remove != null) {
			remove.unload();
		}
	}

	public boolean isChunkUnloaded() {
		return chunkUnloaded;
	}

	public boolean canPlayerUse(Player player) {
		if (level != null && level.getBlockEntity(worldPosition) == this) {
			return player.isWithinBlockInteractionRange(worldPosition, 8);
		}

		return false;
	}

	@SuppressWarnings("deprecation")
	public void refreshBlockState() {
		if (level != null)
			setBlockState(level.getBlockState(getBlockPos()));
	}

}
