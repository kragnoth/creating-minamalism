package com.simibubi.create.content.processing.sequenced;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;

import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Port of Create's SequencedAssemblyRecipe. The transitional item carries a
 * {@link SequencedAssembly} component (recipe id, step, progress); each step is an
 * ordinary processing recipe (deploying, pressing, ...) that is looked up through
 * {@link #getRecipe}.
 */
public class SequencedAssemblyRecipe implements Recipe<RecipeInput> {

	public static final MapCodec<SequencedAssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Ingredient.CODEC.fieldOf("ingredient").forGetter(SequencedAssemblyRecipe::getIngredient),
		ProcessingOutput.CODEC.fieldOf("transitional_item").forGetter(r -> r.transitionalItem),
		SequencedRecipe.CODEC.listOf().fieldOf("sequence").forGetter(SequencedAssemblyRecipe::getSequence),
		ProcessingOutput.CODEC.listOf().fieldOf("results").forGetter(r -> r.resultPool),
		ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("loops", 1).forGetter(SequencedAssemblyRecipe::getLoops)
	).apply(i, SequencedAssemblyRecipe::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, SequencedAssemblyRecipe> STREAM_CODEC = StreamCodec.composite(
		Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
		ProcessingOutput.STREAM_CODEC, r -> r.transitionalItem,
		SequencedRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()), SequencedAssemblyRecipe::getSequence,
		ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.resultPool,
		ByteBufCodecs.VAR_INT, r -> r.loops,
		SequencedAssemblyRecipe::new);

	public static final RecipeSerializer<SequencedAssemblyRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	protected final Ingredient ingredient;
	protected final List<SequencedRecipe<?>> sequence;
	protected final int loops;
	protected final ProcessingOutput transitionalItem;
	public final List<ProcessingOutput> resultPool;

	public SequencedAssemblyRecipe(Ingredient ingredient, ProcessingOutput transitionalItem,
		List<SequencedRecipe<?>> sequence, List<ProcessingOutput> results, int loops) {
		this.ingredient = ingredient;
		this.transitionalItem = transitionalItem;
		this.sequence = new ArrayList<>(sequence);
		this.resultPool = new ArrayList<>(results);
		this.loops = loops;
		for (int j = 0; j < this.sequence.size(); j++)
			this.sequence.get(j)
				.initFromSequencedAssembly(this, j == 0);
	}

	/**
	 * Finds the processing step that applies next to {@code item}, if it is (or starts) a
	 * sequenced assembly whose next step is of {@code type}. The returned recipe is primed
	 * so its first result becomes the advanced transitional item (or the final roll).
	 */
	public static <R extends ProcessingRecipe<?, ?>> Optional<R> getRecipe(Level level, ItemStack item,
		RecipeType<?> type, Class<R> recipeClass) {
		return getRecipeHolder(level, item, type, recipeClass).map(RecipeHolder::value);
	}

	/**
	 * Create's {@code getRecipe(Level, ItemStack, RecipeType, Class)}: the next step's recipe wrapped in a holder
	 * with the sequenced assembly's id (the deployer's recipe search works on holders).
	 */
	public static <R extends ProcessingRecipe<?, ?>> Optional<RecipeHolder<R>> getRecipeHolder(Level level,
		ItemStack item, RecipeType<?> type, Class<R> recipeClass) {
		for (RecipeHolder<SequencedAssemblyRecipe> holder : CreateRecipeAccess.byType(level,
			AllRecipeTypes.SEQUENCED_ASSEMBLY.<SequencedAssemblyRecipe>type())) {
			SequencedAssemblyRecipe assembly = holder.value();
			Identifier id = holder.id()
				.identifier();
			if (!assembly.appliesTo(id, item))
				continue;
			ProcessingRecipe<?, ?> recipe = assembly.getNextRecipe(item)
				.getRecipe();
			if (recipe.getType() != type || !recipeClass.isInstance(recipe))
				continue;
			recipe.enforceNextResult(() -> assembly.advance(id, item, level.getRandom()));
			return Optional.of(new RecipeHolder<>(holder.id(), recipeClass.cast(recipe)));
		}
		return Optional.empty();
	}

	private ItemStack advance(Identifier id, ItemStack input, RandomSource random) {
		int step = getStep(input);
		if ((step + 1) / sequence.size() >= loops)
			return rollResult(random);

		ItemStack advancedItem = getTransitionalItem().copyWithCount(1);
		advancedItem.set(AllDataComponents.SEQUENCED_ASSEMBLY.get(),
			new SequencedAssembly(id, step + 1, (step + 1f) / (sequence.size() * loops)));
		return advancedItem;
	}

	public int getLoops() {
		return loops;
	}

	private ItemStack rollResult(RandomSource random) {
		float totalWeight = 0;
		for (ProcessingOutput entry : resultPool)
			totalWeight += entry.getChance();
		float number = random.nextFloat() * totalWeight;
		for (ProcessingOutput entry : resultPool) {
			number -= entry.getChance();
			if (number < 0)
				return entry.getStack()
					.copy();
		}
		return ItemStack.EMPTY;
	}

	private boolean appliesTo(Identifier id, ItemStack input) {
		// First, check if the item is already in the middle of a sequenced assembly recipe
		SequencedAssembly assembly = input.get(AllDataComponents.SEQUENCED_ASSEMBLY.get());
		if (assembly != null)
			return getTransitionalItemType() == input.getItem() && assembly.id()
				.equals(id);
		// Else it must be the first step in a new sequenced assembly recipe
		return ingredient.test(input);
	}

	private SequencedRecipe<?> getNextRecipe(ItemStack input) {
		return sequence.get(getStep(input) % sequence.size());
	}

	private int getStep(ItemStack input) {
		SequencedAssembly assembly = input.get(AllDataComponents.SEQUENCED_ASSEMBLY.get());
		return assembly == null ? 0 : assembly.step();
	}

	/** Create's tooltip lines (progress and upcoming steps), for ItemTooltipEvent. */
	public void appendTooltip(ItemStack stack, List<Component> tooltip) {
		int length = sequence.size();
		int step = getStep(stack);
		int total = length * loops;
		tooltip.add(CommonComponents.EMPTY);
		tooltip.add(Component.translatable("create.recipe.sequenced_assembly")
			.withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("create.recipe.assembly.progress", step, total)
			.withStyle(ChatFormatting.DARK_GRAY));
		int remaining = total - step;
		for (int i = 0; i < length; i++) {
			if (i >= remaining)
				break;
			SequencedRecipe<?> sequencedRecipe = sequence.get((i + step) % length);
			Component textComponent = sequencedRecipe.getAsAssemblyRecipe()
				.getDescriptionForAssembly();
			if (i == 0)
				tooltip.add(Component.translatable("create.recipe.assembly.next", textComponent)
					.withStyle(ChatFormatting.AQUA));
			else
				tooltip.add(Component.literal("-> ")
					.append(textComponent)
					.withStyle(ChatFormatting.DARK_AQUA));
		}
	}

	@Override
	public boolean matches(RecipeInput inv, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(RecipeInput input) {
		return ItemStack.EMPTY;
	}

	public float getOutputChance() {
		float totalWeight = 0;
		for (ProcessingOutput entry : resultPool)
			totalWeight += entry.getChance();
		return resultPool.getFirst()
			.getChance() / totalWeight;
	}

	@Override
	public RecipeSerializer<SequencedAssemblyRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<SequencedAssemblyRecipe> getType() {
		return AllRecipeTypes.SEQUENCED_ASSEMBLY.type();
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "processing";
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_MISC;
	}

	public Ingredient getIngredient() {
		return ingredient;
	}

	public List<SequencedRecipe<?>> getSequence() {
		return sequence;
	}

	public ItemStack getTransitionalItem() {
		return transitionalItem.getStack();
	}

	public Item getTransitionalItemType() {
		return transitionalItem.getItem();
	}

	public record SequencedAssembly(Identifier id, int step, float progress) {
		public static final Codec<SequencedAssembly> CODEC = RecordCodecBuilder.create(i -> i.group(
			Identifier.CODEC.fieldOf("id").forGetter(SequencedAssembly::id),
			Codec.INT.fieldOf("step").forGetter(SequencedAssembly::step),
			Codec.FLOAT.fieldOf("progress").forGetter(SequencedAssembly::progress)
		).apply(i, SequencedAssembly::new));

		public static final StreamCodec<ByteBuf, SequencedAssembly> STREAM_CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC, SequencedAssembly::id,
			ByteBufCodecs.INT, SequencedAssembly::step,
			ByteBufCodecs.FLOAT, SequencedAssembly::progress,
			SequencedAssembly::new);
	}
}
