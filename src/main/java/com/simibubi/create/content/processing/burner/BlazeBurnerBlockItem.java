package com.simibubi.create.content.processing.burner;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BlazeBurnerBlockItem: both the empty burner (which captures a blaze) and the burner with a blaze
 * in it. Placing the empty one gives an unlit burner, the filled one a smouldering burner.
 * <p>
 * Port changes for 26.1.2: {@code interactLivingEntity} returns {@code InteractionResult}; the description id comes
 * from the item properties (the filled burner uses the block's name), so it is not overridden. Capturing a blaze
 * out of a mob spawner reads the spawner through its public {@code save} (the potential spawns are private in
 * 26.1.2); capturing a blaze entity works as in Create.
 */
public class BlazeBurnerBlockItem extends BlockItem {

	/** Entities the empty burner can capture (Create's {@code create:blaze_burner_capturable}). */
	public static final TagKey<EntityType<?>> CAPTURABLE =
		TagKey.create(Registries.ENTITY_TYPE, Create.asResource("blaze_burner_capturable"));

	private final boolean capturedBlaze;

	public static BlazeBurnerBlockItem empty(Properties properties) {
		return new BlazeBurnerBlockItem(AllBlocks.BLAZE_BURNER.get(), properties, false);
	}

	public static BlazeBurnerBlockItem withBlaze(Block block, Properties properties) {
		return new BlazeBurnerBlockItem(block, properties, true);
	}

	/** The empty burner does not take the block's place in the block -> item map. */
	@Override
	public void registerBlocks(Map<Block, Item> map, Item item) {
		if (!hasCapturedBlaze())
			return;
		super.registerBlocks(map, item);
	}

	private BlazeBurnerBlockItem(Block block, Properties properties, boolean capturedBlaze) {
		super(block, properties);
		this.capturedBlaze = capturedBlaze;
	}

	/** Create: right-clicking a spawner that can spawn a capturable mob (a blaze) takes the blaze out of it. */
	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (hasCapturedBlaze())
			return super.useOn(context);

		Level world = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();

		if (!(world.getBlockEntity(pos) instanceof SpawnerBlockEntity spawnerBE))
			return super.useOn(context);
		if (!spawnerHasCapturable(world, spawnerBE.getSpawner()))
			return super.useOn(context);

		spawnCaptureEffects(world, VecHelper.getCenterOf(pos));
		if (world.isClientSide() || player == null)
			return InteractionResult.SUCCESS;

		giveBurnerItemTo(player, context.getItemInHand(), context.getHand());
		return InteractionResult.SUCCESS;
	}

	/**
	 * Create reads the spawner's spawn potentials (or its next spawn data when there are none) directly; both are
	 * private in 26.1.2, so the spawner is saved to a temporary tag and read back with vanilla's own codecs.
	 */
	private static boolean spawnerHasCapturable(Level world, BaseSpawner spawner) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
		spawner.save(output);
		ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), output.buildResult());

		List<SpawnData> possibleSpawns = new ArrayList<>();
		input.read("SpawnPotentials", SpawnData.LIST_CODEC)
			.ifPresent(list -> list.unwrap()
				.forEach(w -> possibleSpawns.add(w.value())));
		if (possibleSpawns.isEmpty())
			input.read("SpawnData", SpawnData.CODEC)
				.ifPresent(possibleSpawns::add);

		for (SpawnData data : possibleSpawns) {
			Optional<Identifier> id = data.getEntityToSpawn()
				.read("id", Identifier.CODEC);
			if (id.isEmpty())
				continue;
			Optional<Holder.Reference<EntityType<?>>> type = BuiltInRegistries.ENTITY_TYPE.get(id.get());
			if (type.isPresent() && type.get()
				.is(CAPTURABLE))
				return true;
		}
		return false;
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack heldItem, Player player, LivingEntity entity,
		InteractionHand hand) {
		if (hasCapturedBlaze())
			return InteractionResult.PASS;
		if (!BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(entity.getType())
			.is(CAPTURABLE))
			return InteractionResult.PASS;

		Level world = player.level();
		spawnCaptureEffects(world, entity.position());
		if (world.isClientSide())
			return InteractionResult.FAIL;

		giveBurnerItemTo(player, heldItem, hand);
		entity.discard();
		return InteractionResult.FAIL;
	}

	protected void giveBurnerItemTo(Player player, ItemStack heldItem, InteractionHand hand) {
		ItemStack filled = new ItemStack(AllItems.BLAZE_BURNER.get());
		if (!player.isCreative())
			heldItem.shrink(1);
		if (heldItem.isEmpty()) {
			player.setItemInHand(hand, filled);
			return;
		}
		player.getInventory()
			.placeItemBackInInventory(filled);
	}

	private void spawnCaptureEffects(Level world, Vec3 vec) {
		if (world.isClientSide()) {
			for (int i = 0; i < 40; i++) {
				Vec3 motion = VecHelper.offsetRandomly(Vec3.ZERO, world.getRandom(), .125f);
				world.addParticle(ParticleTypes.FLAME, vec.x, vec.y, vec.z, motion.x, motion.y, motion.z);
				Vec3 circle = motion.multiply(1, 0, 1)
					.normalize()
					.scale(.5f);
				world.addParticle(ParticleTypes.SMOKE, circle.x, vec.y, circle.z, 0, -0.125, 0);
			}
			return;
		}

		BlockPos soundPos = BlockPos.containing(vec);
		world.playSound(null, soundPos, SoundEvents.BLAZE_HURT, SoundSource.HOSTILE, .25f, .75f);
		world.playSound(null, soundPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, .5f, .75f);
	}

	public boolean hasCapturedBlaze() {
		return capturedBlaze;
	}

}
