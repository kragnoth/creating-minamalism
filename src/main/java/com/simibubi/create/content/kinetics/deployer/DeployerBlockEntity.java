package com.simibubi.create.content.kinetics.deployer;

import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItem;
import com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe;
import com.simibubi.create.content.kinetics.base.IRotate.StressImpact;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.lib.animation.LerpedFloat;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.AllBlockEntityTypes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Port of Create's DeployerBlockEntity: a fake player that uses / punches with its held item on the block two
 * blocks in front, driven by rotation; filter slot, redstone lock, overflow items, fist bumps.
 * <p>
 * 26.1.2 / port changes:
 * <ul>
 * <li>Item capability on the transfer API ({@link DeployerItemHandler}, {@code Capabilities.Item.BLOCK}).</li>
 * <li>Save data through {@code ValueOutput} / {@code ValueInput}; keys and formats as in Create (enums by name,
 * owner as an int-array UUID, the fake player's inventory as Create's slot list, which is buffered as
 * {@code ItemStackWithSlot}s until the fake player exists).</li>
 * <li>The fake player is discarded (inventory and overflow dropped) in {@link #preRemoveSideEffects}, which
 * replaces Create's {@code DeployerBlock.onRemove}.</li>
 * <li>Recipe search: {@link ItemApplicationInput} instead of a {@code RecipeWrapper} around an
 * {@code ItemStackHandler}; client / server lookup through {@link CreateRecipeAccess}; "_manual_only" recipes are
 * skipped as with Create's {@code CAN_BE_AUTOMATED}.</li>
 * <li>Not ported: advancements, virtual (ponder) rendering, {@code writeSafe} (schematics), render bounding box (the
 * renderer is task D2), Flywheel.</li>
 * </ul>
 */
public class DeployerBlockEntity extends KineticBlockEntity implements Clearable {

	protected State state;
	protected Mode mode;
	protected ItemStack heldItem;
	@Nullable
	protected DeployerFakePlayer player;
	protected int timer;
	protected float reach;
	protected boolean fistBump = false;
	protected List<ItemStack> overflowItems = new ArrayList<>();
	protected FilteringBehaviour filtering;
	protected boolean redstoneLocked;
	@Nullable
	protected UUID owner;
	@Nullable
	private ResourceHandler<ItemResource> invHandler;
	@Nullable
	private List<ItemStackWithSlot> deferredInventoryList;

	private final LerpedFloat animatedOffset;

	public BeltProcessingBehaviour processingBehaviour;

	enum State {
		WAITING, EXPANDING, RETRACTING, DUMPING;
	}

	enum Mode {
		PUNCH, USE
	}

	public DeployerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		this.state = State.WAITING;
		mode = Mode.USE;
		heldItem = ItemStack.EMPTY;
		redstoneLocked = false;
		animatedOffset = LerpedFloat.linear()
			.startWithValue(0);
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.Item.BLOCK, AllBlockEntityTypes.DEPLOYER.get(), (be, context) -> {
			if (be.invHandler == null)
				be.initHandler();
			return be.invHandler;
		});
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		filtering = new FilteringBehaviour(this, new DeployerFilterSlot());
		behaviours.add(filtering);
		processingBehaviour =
			new BeltProcessingBehaviour(this).whenItemEnters((s, i) -> BeltDeployerCallbacks.onItemReceived(s, i, this))
				.whileItemHeld((s, i) -> BeltDeployerCallbacks.whenItemHeld(s, i, this));
		behaviours.add(processingBehaviour);
	}

	@Override
	public void initialize() {
		super.initialize();
		initHandler();
	}

	private void initHandler() {
		if (invHandler != null)
			return;
		if (level instanceof ServerLevel sLevel) {
			player = new DeployerFakePlayer(sLevel, owner);
			if (deferredInventoryList != null) {
				loadInventory(player.getInventory(), deferredInventoryList);
				deferredInventoryList = null;
				heldItem = player.getMainHandItem();
				sendData();
			}
			Vec3 initialPos = VecHelper.getCenterOf(worldPosition.relative(getBlockState().getValue(FACING)));
			player.setPos(initialPos.x, initialPos.y, initialPos.z);
		}
		invHandler = createHandler();
	}

	/** Inventory.load for a buffered slot list (Create kept the raw ListTag). */
	private static void loadInventory(Inventory inventory, List<ItemStackWithSlot> slots) {
		inventory.clearContent();
		for (ItemStackWithSlot slot : slots)
			if (slot.isValidInContainer(inventory.getContainerSize()))
				inventory.setItem(slot.slot(), slot.stack());
	}

	protected void onExtract(ItemStack stack) {
		if (player == null)
			return;
		player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
		sendData();
		setChanged();
	}

	protected int getTimerSpeed() {
		return (int) (getSpeed() == 0 ? 0 : Mth.clamp(Math.abs(getSpeed() * 2), 8, 512));
	}

	@Override
	public void tick() {
		super.tick();

		if (getSpeed() == 0)
			return;
		if (!level.isClientSide() && player != null && player.blockBreakingProgress != null) {
			if (level.isEmptyBlock(player.blockBreakingProgress.getKey())) {
				level.destroyBlockProgress(player.getId(), player.blockBreakingProgress.getKey(), -1);
				player.blockBreakingProgress = null;
			}
		}
		if (timer > 0) {
			timer -= getTimerSpeed();
			return;
		}
		if (level.isClientSide())
			return;
		if (player == null)
			return;

		ItemStack stack = player.getMainHandItem();
		if (state == State.WAITING) {
			if (!overflowItems.isEmpty()) {
				timer = getTimerSpeed() * 10;
				return;
			}

			boolean changed = false;
			Inventory inventory = player.getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				if (overflowItems.size() > 10)
					break;
				ItemStack item = inventory.getItem(i);
				if (item.isEmpty())
					continue;
				if (item != stack || !filtering.test(item)) {
					overflowItems.add(item);
					inventory.setItem(i, ItemStack.EMPTY);
					changed = true;
				}
			}

			if (changed) {
				sendData();
				timer = getTimerSpeed() * 10;
				return;
			}

			Direction facing = getBlockState().getValue(FACING);
			if (mode == Mode.USE
				&& !DeployerHandler.shouldActivate(stack, level, worldPosition.relative(facing, 2), facing)) {
				timer = getTimerSpeed() * 10;
				return;
			}

			// Check for advancement conditions
			if (mode == Mode.PUNCH && !fistBump && startFistBump(facing))
				return;
			if (redstoneLocked)
				return;

			start();
			return;
		}

		if (state == State.EXPANDING) {
			if (fistBump)
				triggerFistBump();
			activate();

			state = State.RETRACTING;
			timer = 1000;
			sendData();
			return;
		}

		if (state == State.RETRACTING) {
			state = State.WAITING;
			timer = 500;
			sendData();
			return;
		}

	}

	protected void start() {
		state = State.EXPANDING;
		Vec3 movementVector = getMovementVector();
		Vec3 rayOrigin = VecHelper.getCenterOf(worldPosition)
			.add(movementVector.scale(3 / 2f));
		Vec3 rayTarget = VecHelper.getCenterOf(worldPosition)
			.add(movementVector.scale(5 / 2f));
		ClipContext rayTraceContext = new ClipContext(rayOrigin, rayTarget, Block.OUTLINE, Fluid.NONE, player);
		BlockHitResult result = level.clip(rayTraceContext);
		reach = (float) (.5f + Math.min(result.getLocation()
			.subtract(rayOrigin)
			.length(), .75f));
		timer = 1000;
		sendData();
	}

	public boolean startFistBump(Direction facing) {
		int i = 0;
		DeployerBlockEntity partner = null;

		for (i = 2; i < 5; i++) {
			BlockPos otherDeployer = worldPosition.relative(facing, i);
			if (!level.isLoaded(otherDeployer))
				return false;
			BlockEntity other = level.getBlockEntity(otherDeployer);
			if (other instanceof DeployerBlockEntity dpe) {
				partner = dpe;
				break;
			}
		}

		if (partner == null)
			return false;

		if (level.getBlockState(partner.getBlockPos())
			.getValue(FACING)
			.getOpposite() != facing || partner.mode != Mode.PUNCH)
			return false;
		if (partner.getSpeed() == 0)
			return false;

		for (DeployerBlockEntity be : Arrays.asList(this, partner)) {
			be.fistBump = true;
			be.reach = ((i - 2)) * .5f;
			be.timer = 1000;
			be.state = State.EXPANDING;
			be.sendData();
		}

		return true;
	}

	public void triggerFistBump() {
		int i = 0;
		DeployerBlockEntity deployerBlockEntity = null;
		for (i = 2; i < 5; i++) {
			BlockPos pos = worldPosition.relative(getBlockState().getValue(FACING), i);
			if (!level.isLoaded(pos))
				return;
			if (level.getBlockEntity(pos) instanceof DeployerBlockEntity dpe) {
				deployerBlockEntity = dpe;
				break;
			}
		}

		if (deployerBlockEntity == null)
			return;
		if (!deployerBlockEntity.fistBump || deployerBlockEntity.state != State.EXPANDING)
			return;
		if (deployerBlockEntity.timer > 0)
			return;

		fistBump = false;
		deployerBlockEntity.fistBump = false;
		deployerBlockEntity.state = State.RETRACTING;
		deployerBlockEntity.timer = 1000;
		deployerBlockEntity.sendData();

		BlockPos soundLocation = BlockPos.containing(Vec3.atCenterOf(worldPosition)
			.add(Vec3.atCenterOf(deployerBlockEntity.getBlockPos()))
			.scale(.5f));
		level.playSound(null, soundLocation, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.BLOCKS, .75f, .75f);
	}

	protected void activate() {
		Vec3 movementVector = getMovementVector();
		Direction direction = getBlockState().getValue(FACING);
		Vec3 center = VecHelper.getCenterOf(worldPosition);
		BlockPos clickedPos = worldPosition.relative(direction, 2);
		player.setXRot(direction == Direction.UP ? -90 : direction == Direction.DOWN ? 90 : 0);
		player.setYRot(direction.toYRot());

		if (direction == Direction.DOWN
			&& BlockEntityBehaviour.get(level, clickedPos, TransportedItemStackHandlerBehaviour.TYPE) != null)
			return; // Belt processing handled in BeltDeployerCallbacks

		DeployerHandler.activate(player, center, clickedPos, movementVector, mode);
		if (player != null) {
			int count = heldItem.getCount();
			heldItem = player.getMainHandItem();
			if (count != heldItem.getCount())
				setChanged();
		}
	}

	protected Vec3 getMovementVector() {
		if (!getBlockState().is(AllBlocks.DEPLOYER.get()))
			return Vec3.ZERO;
		return Vec3.atLowerCornerOf(getBlockState().getValue(FACING)
			.getUnitVec3i());
	}

	/** Create's NBTHelper.readEnum: by name, the first constant if missing or unknown. */
	private static <E extends Enum<E>> E readEnum(ValueInput input, String key, Class<E> type) {
		E[] values = type.getEnumConstants();
		return input.getString(key)
			.map(name -> {
				try {
					return Enum.valueOf(type, name.toUpperCase(Locale.ROOT));
				} catch (IllegalArgumentException e) {
					return values[0];
				}
			})
			.orElse(values[0]);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		state = readEnum(compound, "State", State.class);
		mode = readEnum(compound, "Mode", Mode.class);
		timer = compound.getIntOr("Timer", 0);
		redstoneLocked = compound.getBooleanOr("Powered", false);
		owner = compound.read("Owner", UUIDUtil.CODEC)
			.orElse(null);

		List<ItemStackWithSlot> inventory = new ArrayList<>();
		compound.listOrEmpty("Inventory", ItemStackWithSlot.CODEC)
			.forEach(inventory::add);
		deferredInventoryList = inventory;
		overflowItems = new ArrayList<>();
		compound.listOrEmpty("Overflow", ItemStack.CODEC)
			.forEach(overflowItems::add);
		compound.read("HeldItem", ItemStack.OPTIONAL_CODEC)
			.ifPresent(stack -> heldItem = stack);
		super.read(compound, clientPacket);

		if (!clientPacket)
			return;
		fistBump = compound.getBooleanOr("Fistbump", false);
		reach = compound.getFloatOr("Reach", 0);
		compound.read("Particle", ItemStack.OPTIONAL_CODEC)
			.ifPresent(particleStack -> SandPaperItem.spawnParticles(VecHelper.getCenterOf(worldPosition)
				.add(getMovementVector().scale(reach + 1)), particleStack, this.level));
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		compound.putString("Mode", mode.name());
		compound.putString("State", state.name());
		compound.putInt("Timer", timer);
		compound.putBoolean("Powered", redstoneLocked);
		if (owner != null)
			compound.store("Owner", UUIDUtil.CODEC, owner);

		if (player != null) {
			player.getInventory()
				.save(compound.list("Inventory", ItemStackWithSlot.CODEC));
			compound.store("HeldItem", ItemStack.OPTIONAL_CODEC, player.getMainHandItem());
			ValueOutput.TypedOutputList<ItemStack> overflow = compound.list("Overflow", ItemStack.CODEC);
			overflowItems.stream()
				.filter(stack -> !stack.isEmpty())
				.forEach(overflow::add);
		} else if (deferredInventoryList != null) {
			ValueOutput.TypedOutputList<ItemStackWithSlot> inventory =
				compound.list("Inventory", ItemStackWithSlot.CODEC);
			deferredInventoryList.forEach(inventory::add);
		}

		super.write(compound, clientPacket);

		if (!clientPacket)
			return;
		compound.putBoolean("Fistbump", fistBump);
		compound.putFloat("Reach", reach);
		if (player == null)
			return;
		if (player.spawnedItemEffects != null) {
			compound.store("Particle", ItemStack.OPTIONAL_CODEC, player.spawnedItemEffects);
			player.spawnedItemEffects = null;
		}
	}

	private ResourceHandler<ItemResource> createHandler() {
		return new DeployerItemHandler(this);
	}

	public void redstoneUpdate() {
		if (level.isClientSide())
			return;
		boolean blockPowered = level.hasNeighborSignal(worldPosition);
		if (blockPowered == redstoneLocked)
			return;
		redstoneLocked = blockPowered;
		sendData();
	}

	/** Create's getHandPose (client); used by the renderer (D2). */
	public AllPartialModels.Partial getHandPose() {
		return mode == Mode.PUNCH ? AllPartialModels.DEPLOYER_HAND_PUNCHING
			: heldItem.isEmpty() ? AllPartialModels.DEPLOYER_HAND_POINTING : AllPartialModels.DEPLOYER_HAND_HOLDING;
	}

	/** Create's DeployerBlock.onRemove (not moved, block changed): drop the fake player's items. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
		discardPlayer();
		super.preRemoveSideEffects(pos, oldState);
	}

	public void discardPlayer() {
		if (player == null)
			return;
		player.getInventory()
			.dropAll();
		overflowItems.forEach(itemstack -> player.drop(itemstack, true, false));
		player.discard();
		player = null;
	}

	@Override
	public void invalidate() {
		super.invalidate();
		if (invHandler != null)
			invalidateCapabilities();
	}

	@Override
	public void clearContent() {
		filtering.setFilter(ItemStack.EMPTY);
	}

	public void changeMode() {
		mode = mode == Mode.PUNCH ? Mode.USE : Mode.PUNCH;
		setChanged();
		sendData();
	}

	@Override
	public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (super.addToTooltip(tooltip, isPlayerSneaking))
			return true;
		if (getSpeed() == 0)
			return false;
		if (overflowItems.isEmpty())
			return false;
		TooltipHelper.addHint(tooltip, "hint.full_deployer");
		return true;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateLang.translate("tooltip.deployer.header")
			.forGoggles(tooltip);

		CreateLang.translate("tooltip.deployer." + (mode == Mode.USE ? "using" : "punching"))
			.style(ChatFormatting.YELLOW)
			.forGoggles(tooltip);

		if (!heldItem.isEmpty())
			CreateLang.translate("tooltip.deployer.contains", heldItem.getItemName()
					.getString(), heldItem.getCount())
				.style(ChatFormatting.GREEN)
				.forGoggles(tooltip);

		float stressAtBase = calculateStressApplied();
		if (StressImpact.isEnabled() && !Mth.equal(stressAtBase, 0)) {
			tooltip.add(CommonComponents.EMPTY);
			addStressImpactStats(tooltip, stressAtBase);
		}

		return true;
	}

	/** Create's getHandOffset (client); used by the renderer (D2). No virtual / ponder mode in the port. */
	public float getHandOffset(float partialTicks) {
		float progress = 0;
		int timerSpeed = getTimerSpeed();
		AllPartialModels.Partial handPose = getHandPose();

		if (state == State.EXPANDING) {
			progress = 1 - (timer - partialTicks * timerSpeed) / 1000f;
			if (fistBump)
				progress *= progress;
		}
		if (state == State.RETRACTING)
			progress = (timer - partialTicks * timerSpeed) / 1000f;
		float handLength = handPose == AllPartialModels.DEPLOYER_HAND_POINTING ? 0
			: handPose == AllPartialModels.DEPLOYER_HAND_HOLDING ? 4 / 16f : 3 / 16f;
		float distance = Math.min(Mth.clamp(progress, 0, 1) * (reach + handLength), 21 / 16f);

		return distance;
	}

	public void setAnimatedOffset(float offset) {
		animatedOffset.setValue(offset);
	}

	@Nullable
	public RecipeHolder<? extends Recipe<? extends RecipeInput>> getRecipe(ItemStack stack) {
		if (player == null || level == null)
			return null;

		ItemStack heldItemMainhand = player.getMainHandItem();
		if (heldItemMainhand.getItem() instanceof SandPaperItem) {
			SingleRecipeInput single = new SingleRecipeInput(stack);
			Optional<RecipeHolder<SandPaperPolishingRecipe>> polishingRecipe = CreateRecipeAccess.byType(level,
					AllRecipeTypes.SANDPAPER_POLISHING.<SandPaperPolishingRecipe>type())
				.stream()
				.filter(DeployerBlockEntity::canBeAutomated)
				.filter(h -> h.value()
					.matches(single, level))
				.findFirst();
			if (polishingRecipe.isPresent())
				return polishingRecipe.get();
		}

		ItemApplicationInput input = new ItemApplicationInput(stack, heldItemMainhand);
		DeployerRecipeSearchEvent event = new DeployerRecipeSearchEvent(this, input);

		event.addRecipe(() -> SequencedAssemblyRecipe.getRecipeHolder(level, stack,
				AllRecipeTypes.DEPLOYING.getType(), DeployerApplicationRecipe.class)
			.filter(h -> h.value()
				.matches(input, level)), 100);
		event.addRecipe(() -> findApplication(AllRecipeTypes.DEPLOYING.<DeployerApplicationRecipe>type(), input), 50);
		event.addRecipe(() -> findApplication(AllRecipeTypes.ITEM_APPLICATION.<ManualApplicationRecipe>type(), input),
			50);

		NeoForge.EVENT_BUS.post(event);
		return event.getRecipe();
	}

	private <R extends ItemApplicationRecipe> Optional<RecipeHolder<R>> findApplication(
		net.minecraft.world.item.crafting.RecipeType<R> type, ItemApplicationInput input) {
		return CreateRecipeAccess.byType(level, type)
			.stream()
			.filter(DeployerBlockEntity::canBeAutomated)
			.filter(h -> h.value()
				.matches(input, level))
			.findFirst();
	}

	/** Create's AllRecipeTypes.CAN_BE_AUTOMATED: recipes whose id ends in "_manual_only" are skipped. */
	private static boolean canBeAutomated(RecipeHolder<?> holder) {
		return !holder.id()
			.identifier()
			.getPath()
			.endsWith("_manual_only");
	}

	@Nullable
	public DeployerFakePlayer getPlayer() {
		return player;
	}

}
