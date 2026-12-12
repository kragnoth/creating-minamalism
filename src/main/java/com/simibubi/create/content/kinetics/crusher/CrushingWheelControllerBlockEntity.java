package com.simibubi.create.content.kinetics.crusher;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.millstone.MillingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingInventory;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.damageTypes.CreateDamageSources;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Port of Create's CrushingWheelControllerBlockEntity: crushes the item or mob that enters the controller block.
 * An item is pulled into the inventory (slot 0), processed for the recipe's duration at a speed that follows the
 * wheels, the results are put in the other slots and then handed to a belt in front, or thrown out in the
 * controller's facing direction. A mob is held in place and hurt by crushing damage until it dies.
 * <p>
 * 26.1.2 / port changes: inventory is a {@link ProcessingInventory} on the transfer API (Create's
 * {@code ItemStackHandler}); recipes are looked up by type through {@code CreateRecipeAccess} (crushing first, then
 * milling, as Create); NBT is {@code ValueOutput} / {@code ValueInput} (the mob's UUID is saved as a string); the
 * "just released" mark on thrown items is an int array in the entity's persistent data
 * ({@link CrushingWheelControllerBlock#setBypassing}). Not ported: the crushing sound ({@code SoundScapes}).
 */
public class CrushingWheelControllerBlockEntity extends SmartBlockEntity implements Clearable {

	public @Nullable Entity processingEntity;
	private @Nullable UUID entityUUID;
	protected boolean searchForEntity;

	public ProcessingInventory inventory;
	public float crushingspeed;

	public CrushingWheelControllerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		inventory = new ProcessingInventory(this::itemInserted) {

			@Override
			public boolean isValid(int index, ItemResource resource) {
				return super.isValid(index, resource) && processingEntity == null;
			}

		};
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.Item.BLOCK, AllBlockEntityTypes.CRUSHING_WHEEL_CONTROLLER.get(),
			(be, context) -> be.inventory);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		behaviours.add(new DirectBeltInputBehaviour(this).onlyInsertWhen(this::supportsDirectBeltInput));
	}

	private boolean supportsDirectBeltInput(Direction side) {
		BlockState blockState = getBlockState();
		if (blockState == null)
			return false;
		Direction direction = blockState.getValue(CrushingWheelControllerBlock.FACING);
		return direction == Direction.DOWN || direction == side;
	}

	@Override
	public void tick() {
		super.tick();
		if (searchForEntity) {
			searchForEntity = false;
			List<Entity> search = level.getEntities((Entity) null, new AABB(getBlockPos()),
				e -> entityUUID != null && entityUUID.equals(e.getUUID()));
			if (search.isEmpty())
				clear();
			else
				processingEntity = search.get(0);
		}

		if (!isOccupied())
			return;
		if (crushingspeed == 0)
			return;

		float speed = crushingspeed * 4;

		Vec3 centerPos = VecHelper.getCenterOf(worldPosition);
		Direction facing = getBlockState().getValue(CrushingWheelControllerBlock.FACING);
		int offset = facing.getAxisDirection()
			.getStep();
		Vec3 outSpeed = new Vec3((facing.getAxis() == Axis.X ? 0.25D : 0.0D) * offset,
			offset == 1 ? (facing.getAxis() == Axis.Y ? 0.5D : 0.0D) : 0.0D // Increased upwards speed so upwards
			// crushing wheels shoot out the item properly.
			, (facing.getAxis() == Axis.Z ? 0.25D : 0.0D) * offset); // No downwards speed, so downwards crushing
		// wheels drop the items as before.
		Vec3 outPos = centerPos.add((facing.getAxis() == Axis.X ? .55f * offset : 0f),
			(facing.getAxis() == Axis.Y ? .55f * offset : 0f), (facing.getAxis() == Axis.Z ? .55f * offset : 0f));

		if (!hasEntity()) {

			float processingSpeed = Mth.clamp((speed) / (!inventory.appliedRecipe ? (float) Math.log(inventory.getStack(0)
				.getCount()) / (float) Math.log(2) : 1), .25f, 20);
			inventory.remainingTime -= processingSpeed;
			spawnParticles(inventory.getStack(0));

			if (level.isClientSide())
				return;

			if (inventory.remainingTime < 20 && !inventory.appliedRecipe) {
				applyRecipe();
				inventory.appliedRecipe = true;
				sendData();
				return;
			}

			if (inventory.remainingTime > 0) {
				return;
			}
			inventory.remainingTime = 0;

			// Output Items
			if (facing != Direction.UP) {
				BlockPos nextPos = worldPosition.below()
					.relative(facing, facing.getAxis() == Axis.Y ? 0 : 1);

				DirectBeltInputBehaviour behaviour =
					BlockEntityBehaviour.get(level, nextPos, DirectBeltInputBehaviour.TYPE);
				if (behaviour != null) {
					boolean changed = false;
					if (!behaviour.canInsertFromSide(facing))
						return;
					for (int slot = 0; slot < inventory.size(); slot++) {
						ItemStack stack = inventory.getStack(slot);
						if (stack.isEmpty())
							continue;
						ItemStack remainder = behaviour.handleInsertion(stack, facing, false);
						if (ItemStack.matches(remainder, stack))
							continue;
						inventory.setStack(slot, remainder);
						changed = true;
					}
					if (changed) {
						setChanged();
						sendData();
					}
					return;
				}
			}

			// Eject Items
			for (int slot = 0; slot < inventory.size(); slot++) {
				ItemStack stack = inventory.getStack(slot);
				if (stack.isEmpty())
					continue;
				ItemEntity entityIn = new ItemEntity(level, outPos.x, outPos.y, outPos.z, stack);
				entityIn.setDeltaMovement(outSpeed);
				CrushingWheelControllerBlock.setBypassing(entityIn, worldPosition);
				level.addFreshEntity(entityIn);
			}
			inventory.clear();
			sendData();

			return;
		}

		if (!processingEntity.isAlive() || !processingEntity.getBoundingBox()
			.intersects(new AABB(worldPosition).inflate(.5f))) {
			clear();
			return;
		}

		double xMotion = ((worldPosition.getX() + .5f) - processingEntity.getX()) / 2f;
		double zMotion = ((worldPosition.getZ() + .5f) - processingEntity.getZ()) / 2f;
		if (processingEntity.isShiftKeyDown())
			xMotion = zMotion = 0;
		double movement = Math.max(-speed / 4f, -.5f) * -offset;
		// Do not move entities upwards or downwards for horizontal crushers, or they'll only get their feet crushed.
		processingEntity.setDeltaMovement(new Vec3(facing.getAxis() == Axis.X ? movement : xMotion,
			facing.getAxis() == Axis.Y ? movement : 0f, facing.getAxis() == Axis.Z ? movement : zMotion));

		if (level.isClientSide())
			return;

		if (!(processingEntity instanceof ItemEntity itemEntity)) {
			Vec3 entityOutPos = outPos.add(facing.getAxis() == Axis.X ? .5f * offset : 0f,
				facing.getAxis() == Axis.Y ? .5f * offset : 0f, facing.getAxis() == Axis.Z ? .5f * offset : 0f);
			int crusherDamage = AllConfigs.crushingDamage();

			if (processingEntity instanceof LivingEntity livingEntity) {
				// Move living entities before they would die, so the drops appear at the right spot.
				if (livingEntity.getHealth() - crusherDamage <= 0 && livingEntity.hurtTime <= 0) {
					processingEntity.setPos(entityOutPos.x, entityOutPos.y, entityOutPos.z);
				}
			}
			CreateDamageSources.hurt(processingEntity, CreateDamageSources.crush(level), crusherDamage);
			if (!processingEntity.isAlive()) {
				processingEntity.setPos(entityOutPos.x, entityOutPos.y, entityOutPos.z);
			}
			return;
		}

		itemEntity.setPickUpDelay(20);
		if (facing.getAxis() == Axis.Y) {
			if (processingEntity.getY() * -offset < (centerPos.y - .25f) * -offset) {
				intakeItem(itemEntity);
			}
		} else if (facing.getAxis() == Axis.Z) {
			if (processingEntity.getZ() * -offset < (centerPos.z - .25f) * -offset) {
				intakeItem(itemEntity);
			}
		} else {
			if (processingEntity.getX() * -offset < (centerPos.x - .25f) * -offset) {
				intakeItem(itemEntity);
			}
		}
	}

	private void intakeItem(ItemEntity itemEntity) {
		inventory.clear();
		inventory.setStack(0, itemEntity.getItem()
			.copy());
		itemInserted(inventory.getStack(0));
		itemEntity.discard();
		sendData();
	}

	protected void spawnParticles(ItemStack stack) {
		if (stack == null || stack.isEmpty() || level == null)
			return;

		ParticleOptions particleData;
		if (stack.getItem() instanceof BlockItem blockItem)
			particleData = new BlockParticleOption(ParticleTypes.BLOCK, blockItem.getBlock()
				.defaultBlockState());
		else
			particleData = new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack));

		RandomSource r = level.getRandom();
		for (int i = 0; i < 4; i++)
			level.addParticle(particleData, worldPosition.getX() + r.nextFloat(), worldPosition.getY() + r.nextFloat(),
				worldPosition.getZ() + r.nextFloat(), 0, 0, 0);
	}

	private void applyRecipe() {
		Optional<AbstractCrushingRecipe> recipe = findRecipe();

		List<ItemStack> list = new ArrayList<>();
		if (recipe.isPresent()) {
			ItemStack input = inventory.getStack(0);
			int rolls = input.getCount();
			inventory.clear();
			for (int roll = 0; roll < rolls; roll++) {
				List<ItemStack> rolledResults = recipe.get()
					.rollResults(level.getRandom());
				for (ItemStack stack : rolledResults)
					ItemHelper.addToList(stack, list);
			}
			ItemStackTemplate remainder = input.getCraftingRemainder();
			if (remainder != null)
				ItemHelper.addToList(remainder.create(), list);
			for (int slot = 0; slot < list.size() && slot + 1 < inventory.size(); slot++)
				inventory.setStack(slot + 1, list.get(slot));
		} else {
			inventory.clear();
		}

	}

	/** Crushing recipes first, then milling recipes (a millable item is crushed too), as Create. */
	public Optional<AbstractCrushingRecipe> findRecipe() {
		if (level == null)
			return Optional.empty();
		SingleRecipeInput input = new SingleRecipeInput(inventory.getStack(0));
		Optional<AbstractCrushingRecipe> crushing =
			CreateRecipeAccess.byType(level, AllRecipeTypes.CRUSHING.<CrushingRecipe>type())
				.stream()
				.map(RecipeHolder::value)
				.filter(r -> r.matches(input, level))
				.map(r -> (AbstractCrushingRecipe) r)
				.findFirst();
		if (crushing.isPresent())
			return crushing;
		return CreateRecipeAccess
			.byType(level, AllRecipeTypes.MILLING.<MillingRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.map(r -> (AbstractCrushingRecipe) r)
			.findFirst();
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		if (hasEntity())
			compound.putString("Entity", entityUUID.toString());
		inventory.serialize(compound.child("Inventory"));
		compound.putFloat("Speed", crushingspeed);
		super.write(compound, clientPacket);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		String entity = compound.getStringOr("Entity", "");
		if (!entity.isEmpty() && !isOccupied()) {
			try {
				entityUUID = UUID.fromString(entity);
				this.searchForEntity = true;
			} catch (IllegalArgumentException ignored) {
				// unreadable id: nothing to look for
			}
		}
		crushingspeed = compound.getFloatOr("Speed", 0);
		inventory.deserialize(compound.childOrEmpty("Inventory"));
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level == null || level.isClientSide())
			return;
		for (int i = 0; i < inventory.size(); i++)
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), inventory.getStack(i));
	}

	@Override
	public void clearContent() {
		inventory.clear();
	}

	public void startCrushing(Entity entity) {
		processingEntity = entity;
		entityUUID = entity.getUUID();
	}

	private void itemInserted(ItemStack stack) {
		Optional<AbstractCrushingRecipe> recipe = findRecipe();
		inventory.remainingTime = recipe.isPresent() ? recipe.get()
			.getProcessingDuration() : 100;
		inventory.appliedRecipe = false;
		setChanged();
	}

	public void clear() {
		processingEntity = null;
		entityUUID = null;
	}

	public boolean isOccupied() {
		return hasEntity() || !inventory.isEmpty();
	}

	public boolean hasEntity() {
		return processingEntity != null;
	}
}
