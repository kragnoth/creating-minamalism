package com.simibubi.create.foundation.blockEntity.behaviour.filtering;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.CClient;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's FilteringBehaviour (same API for what is ported): a ghost-item filter slot on a block entity. The
 * player sets it by right-clicking the slot's value box with an item (an empty hand clears it) and, where the slot
 * shows a count ({@link #showCount()}), holds right-click on it for the amount board. Block entities test items and
 * fluids against it with {@link #test(ItemStack)} / {@link #test(FluidStack)}. The basin uses it as its recipe filter
 * ({@link #forRecipes()}): only recipes whose result passes the filter run.
 * <p>
 * Saved as {@code Filter} / {@code FilterAmount} / {@code UpTo}, as in Create (the stack through
 * {@code ItemStack.OPTIONAL_CODEC} instead of {@code saveOptional}).
 * <p>
 * List / attribute filter items: refunded when replaced, consumed when applied and dropped when the block goes (as in
 * Create). Not ported: the package filter, the schematic requirement ({@code getRequiredItems}), the clipboard (not
 * ported), and the deny sound (Create's own sound event) is a vanilla note-block thud.
 */
public class FilteringBehaviour extends BlockEntityBehaviour implements ValueSettingsBehaviour {

	public static final BehaviourType<FilteringBehaviour> TYPE = new BehaviourType<>();

	public MutableComponent customLabel;
	ValueBoxTransform slotPositioning;
	boolean showCount;

	protected FilterItemStack filter;
	public int count;
	public boolean upTo;
	private Predicate<ItemStack> predicate;
	private Consumer<ItemStack> callback;
	private Supplier<Boolean> isActive;
	private Supplier<Boolean> showCountPredicate;

	boolean recipeFilter;
	boolean fluidFilter;

	public FilteringBehaviour(SmartBlockEntity be, ValueBoxTransform slot) {
		super(be);
		filter = FilterItemStack.empty();
		slotPositioning = slot;
		showCount = false;
		callback = stack -> {
		};
		predicate = stack -> true;
		isActive = () -> true;
		count = Item.ABSOLUTE_MAX_STACK_SIZE;
		showCountPredicate = () -> showCount;
		recipeFilter = false;
		fluidFilter = false;
		upTo = true;
	}

	@Override
	public void write(ValueOutput nbt, boolean clientPacket) {
		nbt.store("Filter", ItemStack.OPTIONAL_CODEC, getFilter());
		nbt.putInt("FilterAmount", count);
		nbt.putBoolean("UpTo", upTo);
		super.write(nbt, clientPacket);
	}

	@Override
	public void read(ValueInput nbt, boolean clientPacket) {
		filter = FilterItemStack.of(nbt.read("Filter", ItemStack.OPTIONAL_CODEC)
			.orElse(ItemStack.EMPTY));
		count = nbt.getIntOr("FilterAmount", 0);
		upTo = nbt.getBooleanOr("UpTo", false);

		// Migrate from previous behaviour
		if (count == 0) {
			upTo = true;
			count = getMaxStackSize();
		}

		super.read(nbt, clientPacket);
	}

	public FilteringBehaviour withCallback(Consumer<ItemStack> filterCallback) {
		callback = filterCallback;
		return this;
	}

	public FilteringBehaviour withPredicate(Predicate<ItemStack> filterPredicate) {
		predicate = filterPredicate;
		return this;
	}

	public FilteringBehaviour forRecipes() {
		recipeFilter = true;
		return this;
	}

	public FilteringBehaviour forFluids() {
		fluidFilter = true;
		return this;
	}

	public FilteringBehaviour onlyActiveWhen(Supplier<Boolean> condition) {
		isActive = condition;
		return this;
	}

	public FilteringBehaviour showCountWhen(Supplier<Boolean> condition) {
		showCountPredicate = condition;
		return this;
	}

	public FilteringBehaviour showCount() {
		showCount = true;
		return this;
	}

	public boolean setFilter(Direction face, ItemStack stack) {
		return setFilter(stack);
	}

	public void setLabel(MutableComponent label) {
		this.customLabel = label;
	}

	public boolean setFilter(ItemStack stack) {
		ItemStack filter = stack.copy();
		if (!filter.isEmpty() && !predicate.test(filter))
			return false;
		this.filter = FilterItemStack.of(filter);
		if (!upTo && !stack.isEmpty())
			count = Math.min(count, stack.getMaxStackSize());
		callback.accept(filter);
		blockEntity.setChanged();
		blockEntity.sendData();
		return true;
	}

	@Override
	public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
		if (getValueSettings().equals(settings))
			return;
		count = Mth.clamp(settings.value(), 1, getMaxStackSize());
		upTo = settings.row() == 0;
		blockEntity.setChanged();
		blockEntity.sendData();
		playFeedbackSound(this);
	}

	@Override
	public ValueSettings getValueSettings() {
		return new ValueSettings(upTo ? 0 : 1, count == 0 ? getMaxStackSize() : count);
	}

	@Override
	public void destroy() {
		if (filter.isFilterItem()) {
			Vec3 pos = VecHelper.getCenterOf(getPos());
			Level world = getWorld();
			world.addFreshEntity(new ItemEntity(world, pos.x, pos.y, pos.z, getFilter().copy()));
		}
		super.destroy();
	}

	public int getMaxStackSize() {
		return getMaxStackSize(getFilter());
	}

	public int getMaxStackSize(Direction face) {
		return getMaxStackSize(getFilter(face));
	}

	public int getMaxStackSize(ItemStack filter) {
		if (filter.isEmpty())
			return Item.ABSOLUTE_MAX_STACK_SIZE;
		return filter.getMaxStackSize();
	}

	public ItemStack getFilter(Direction side) {
		return getFilter();
	}

	public ItemStack getFilter() {
		return filter.item();
	}

	public boolean isCountVisible() {
		return showCountPredicate.get() && getMaxStackSize() > 1;
	}

	public boolean test(ItemStack stack) {
		return !isActive() || filter.test(blockEntity.getLevel(), stack);
	}

	public boolean test(FluidStack stack) {
		return !isActive() || filter.test(blockEntity.getLevel(), stack);
	}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

	@Override
	public boolean testHit(Vec3 hit) {
		BlockState state = blockEntity.getBlockState();
		Vec3 localHit = hit.subtract(Vec3.atLowerCornerOf(blockEntity.getBlockPos()));
		return slotPositioning.testHit(getWorld(), getPos(), state, localHit);
	}

	public int getAmount() {
		return count;
	}

	public boolean anyAmount() {
		return count == 0;
	}

	@Override
	public boolean acceptsValueSettings() {
		return isCountVisible();
	}

	@Override
	public boolean isActive() {
		return isActive.get();
	}

	@Override
	public ValueBoxTransform getSlotPositioning() {
		return slotPositioning;
	}

	@Override
	public ValueSettingsBoard createBoard(Player player, BlockHitResult hitResult) {
		int maxAmount = getMaxStackSize(hitResult.getDirection());
		return new ValueSettingsBoard(CreateLang.translateDirect("logistics.filter.extracted_amount"), maxAmount, 16,
			CreateLang.translatedOptions("logistics.filter", "up_to", "exactly"),
			new ValueSettingsFormatter(this::formatValue));
	}

	public MutableComponent formatValue(ValueSettings value) {
		if (value.row() == 0 && value.value() == getMaxStackSize())
			return CreateLang.translateDirect("logistics.filter.any_amount_short");
		return Component.literal(((value.row() == 0) ? "\u2264" : "=") + Math.max(1, value.value()));
	}

	/** Right-click on the slot: the held item becomes the filter (an empty hand clears it). Server side only. */
	@Override
	public void onShortInteract(Player player, InteractionHand hand, Direction side, BlockHitResult hitResult) {
		Level level = getWorld();
		BlockPos pos = getPos();
		ItemStack itemInHand = player.getItemInHand(hand);
		ItemStack toApply = itemInHand.copy();

		if (!canShortInteract(toApply))
			return;
		if (level.isClientSide())
			return;

		// Create: a list / attribute filter in the slot goes back to the player (in creative, only if they lack one)
		ItemStack current = getFilter(side);
		if (current.getItem() instanceof FilterItem) {
			if (!player.isCreative() || !player.getInventory()
				.contains(stack -> ItemStack.isSameItemSameComponents(stack, current)))
				player.getInventory()
					.placeItemBackInInventory(current.copy());
		}

		if (toApply.getItem() instanceof FilterItem)
			toApply.setCount(1);

		if (!setFilter(side, toApply)) {
			player.sendOverlayMessage(CreateLang.translateDirect("logistics.filter.invalid_item"));
			level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, .5f,
				.5f);
			return;
		}

		if (!player.isCreative() && toApply.getItem() instanceof FilterItem) {
			if (itemInHand.getCount() == 1)
				player.setItemInHand(hand, ItemStack.EMPTY);
			else
				itemInHand.shrink(1);
		}

		level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .25f, .1f);
	}

	public boolean canShortInteract(ItemStack toApply) {
		if (toApply.getItem() instanceof WrenchItem || toApply.is(Tags.Items.TOOLS_WRENCH))
			return false;
		if (toApply.is(AllItems.MECHANICAL_ARM.get()))
			return false;
		return true;
	}

	public MutableComponent getLabel() {
		if (customLabel != null)
			return customLabel;
		return CreateLang.translateDirect(
			recipeFilter ? "logistics.recipe_filter" : fluidFilter ? "logistics.fluid_filter" : "logistics.filter");
	}

	public MutableComponent getTip() {
		return CreateLang
			.translateDirect(filter.isEmpty() ? "logistics.filter.click_to_set" : "logistics.filter.click_to_replace");
	}

	public MutableComponent getAmountTip() {
		return CreateLang.translateDirect("logistics.filter.hold_to_set_amount");
	}

	public MutableComponent getCountLabelForValueBox() {
		return Component.literal(isCountVisible() ? upTo && getMaxStackSize() == count ? "*" : String.valueOf(count) : "");
	}

	public boolean isRecipeFilter() {
		return recipeFilter;
	}

	@Override
	public int netId() {
		return 1;
	}

	public float getRenderDistance() {
		return CClient.filterItemRenderDistance();
	}
}
