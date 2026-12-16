package com.simibubi.create.content.contraptions.glue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.NotNull;

import com.simibubi.create.AllEntityTypes;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.contraptions.chassis.AbstractChassisBlock;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
/**
 * Port of Create's SuperGlueEntity: an invisible box entity; blocks inside it stick together when a contraption
 * assembles.
 * <p>
 * Port changes: 26.1.2 entity API ({@code hurtServer}, {@code ValueInput} / {@code ValueOutput} saving with the same
 * {@code From} / {@code To} keys, the box sent directly in the spawn data). {@link #isSideSticky} only knows the
 * ported sticky blocks (slime, honey, chassis); Create's sticky piston, sticker, cart assembler, gantry carriage and
 * bearing faces come back with those blocks. No schematic item requirement (schematics are not ported).
 */
public class SuperGlueEntity extends Entity implements IEntityWithComplexSpawn {
	public static AABB span(BlockPos startPos, BlockPos endPos) {
		return new AABB(Vec3.atLowerCornerOf(startPos), Vec3.atLowerCornerOf(endPos)).expandTowards(1, 1, 1);
	}

	public static boolean isGlued(LevelAccessor level, BlockPos blockPos, Direction direction,
		Set<SuperGlueEntity> cached) {
		BlockPos targetPos = blockPos.relative(direction);
		if (cached != null)
			for (SuperGlueEntity glueEntity : cached)
				if (glueEntity.contains(blockPos) && glueEntity.contains(targetPos))
					return true;
		for (SuperGlueEntity glueEntity : level.getEntitiesOfClass(SuperGlueEntity.class,
			span(blockPos, targetPos).inflate(16))) {
			if (!glueEntity.contains(blockPos) || !glueEntity.contains(targetPos))
				continue;
			if (cached != null)
				cached.add(glueEntity);
			return true;
		}
		return false;
	}

	public static List<SuperGlueEntity> collectCropped(Level level, AABB bb) {
		List<SuperGlueEntity> glue = new ArrayList<>();
		for (SuperGlueEntity glueEntity : level.getEntitiesOfClass(SuperGlueEntity.class, bb)) {
			AABB glueBox = glueEntity.getBoundingBox();
			AABB intersect = bb.intersect(glueBox);
			if (intersect.getXsize() * intersect.getYsize() * intersect.getZsize() == 0)
				continue;
			if (Mth.equal(intersect.getSize(), 1))
				continue;
			glue.add(new SuperGlueEntity(level, intersect));
		}
		return glue;
	}

	public SuperGlueEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	public SuperGlueEntity(Level level, AABB boundingBox) {
		this(AllEntityTypes.SUPER_GLUE.get(), level);
		setBoundingBox(boundingBox);
		resetPositionToBB();
	}

	public void resetPositionToBB() {
		AABB bb = getBoundingBox();
		setPosRaw(bb.getCenter().x, bb.minY, bb.getCenter().z);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	public static boolean isValidFace(Level level, BlockPos pos, Direction direction) {
		BlockState state = level.getBlockState(pos);
		if (BlockMovementChecks.isBlockAttachedTowards(state, level, pos, direction))
			return true;
		if (!BlockMovementChecks.isMovementNecessary(state, level, pos))
			return false;
		if (BlockMovementChecks.isNotSupportive(state, direction))
			return false;
		return true;
	}

	public static boolean isSideSticky(Level level, BlockPos pos, Direction direction) {
		BlockState state = level.getBlockState(pos);
		if (state.is(AllBlocks.STICKY_MECHANICAL_PISTON.get())) // C3
			return state.getValue(DirectionalKineticBlock.FACING) == direction;
		if (state.getBlock() == Blocks.SLIME_BLOCK)
			return true;
		if (state.getBlock() == Blocks.HONEY_BLOCK)
			return true;

		if (state.getBlock() instanceof AbstractChassisBlock) {
			BooleanProperty glueableSide = ((AbstractChassisBlock) state.getBlock()).getGlueableSide(state, direction);
			if (glueableSide == null)
				return false;
			return state.getValue(glueableSide);
		}

		return false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean ignoreExplosion(Explosion explosion) {
		return true; // Fix lag created by useless explosion checks, as glue entities cannot be hurt
	}

	@Override
	public void tick() {
		xRotO = getXRot();
		yRotO = getYRot();
		xo = getX();
		yo = getY();
		zo = getZ();

		if (getBoundingBox().getXsize() == 0)
			discard();
	}

	@Override
	public void setPos(double x, double y, double z) {
		AABB bb = getBoundingBox();
		setPosRaw(x, y, z);
		Vec3 center = bb.getCenter();
		setBoundingBox(bb.move(-center.x, -bb.minY, -center.z)
			.move(x, y, z));
	}

	@Override
	public void move(MoverType typeIn, Vec3 pos) {
		if (!level().isClientSide() && isAlive() && pos.lengthSqr() > 0.0D)
			discard();
	}

	@Override
	public void push(double x, double y, double z) {
		if (!level().isClientSide() && isAlive() && x * x + y * y + z * z > 0.0D)
			discard();
	}

	@Override
	public @NotNull EntityDimensions getDimensions(@NotNull Pose pose) {
		return super.getDimensions(pose).withEyeHeight(0.0F);
	}

	public void playPlaceSound() {
		level().playSound(null, getX(), getY(), getZ(), AllSoundEvents.SLIME_ADDED.get(), SoundSource.BLOCKS, 0.5F, 0.75F);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
		return InteractionResult.PASS;
	}

	@Override
	public void addAdditionalSaveData(ValueOutput output) {
		AABB bb = getBoundingBox().move(position().scale(-1));
		output.store("From", Vec3.CODEC, new Vec3(bb.minX, bb.minY, bb.minZ));
		output.store("To", Vec3.CODEC, new Vec3(bb.maxX, bb.maxY, bb.maxZ));
	}

	@Override
	public void readAdditionalSaveData(ValueInput input) {
		Vec3 from = input.read("From", Vec3.CODEC).orElse(Vec3.ZERO);
		Vec3 to = input.read("To", Vec3.CODEC).orElse(Vec3.ZERO);
		setBoundingBox(new AABB(from, to).move(position()));
	}

	public static void writeBoundingBox(CompoundTag compound, AABB bb) {
		compound.put("From", VecHelper.writeNBT(new Vec3(bb.minX, bb.minY, bb.minZ)));
		compound.put("To", VecHelper.writeNBT(new Vec3(bb.maxX, bb.maxY, bb.maxZ)));
	}

	public static AABB readBoundingBox(CompoundTag compound) {
		Vec3 from = VecHelper.readNBT(compound.getListOrEmpty("From"));
		Vec3 to = VecHelper.readNBT(compound.getListOrEmpty("To"));
		return new AABB(from, to);
	}

	@Override
	protected boolean repositionEntityAfterLoad() {
		return false;
	}

	@Override
	public float rotate(Rotation transformRotation) {
		AABB bb = getBoundingBox().move(position().scale(-1));
		if (transformRotation == Rotation.CLOCKWISE_90 || transformRotation == Rotation.COUNTERCLOCKWISE_90)
			setBoundingBox(new AABB(bb.minZ, bb.minY, bb.minX, bb.maxZ, bb.maxY, bb.maxX).move(position()));
		return super.rotate(transformRotation);
	}

	@Override
	public void thunderHit(ServerLevel level, LightningBolt lightningBolt) {}

	@Override
	public void refreshDimensions() {}

	public static EntityType.Builder<?> build(EntityType.Builder<?> builder) {
		@SuppressWarnings("unchecked")
		EntityType.Builder<SuperGlueEntity> entityBuilder = (EntityType.Builder<SuperGlueEntity>) builder;
		return entityBuilder;
	}

	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
		// Create sends its saved box (relative to the position); same data, written directly
		AABB bb = getBoundingBox().move(position().scale(-1));
		Vec3.STREAM_CODEC.encode(buffer, new Vec3(bb.minX, bb.minY, bb.minZ));
		Vec3.STREAM_CODEC.encode(buffer, new Vec3(bb.maxX, bb.maxY, bb.maxZ));
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf additionalData) {
		Vec3 from = Vec3.STREAM_CODEC.decode(additionalData);
		Vec3 to = Vec3.STREAM_CODEC.decode(additionalData);
		setBoundingBox(new AABB(from, to).move(position()));
	}

	@Override
	public boolean isIgnoringBlockTriggers() {
		return true;
	}

	public boolean contains(BlockPos pos) {
		return getBoundingBox().contains(Vec3.atCenterOf(pos));
	}

	@Override
	public PushReaction getPistonPushReaction() {
		return PushReaction.IGNORE;
	}

	public void spawnParticles() {
		AABB bb = getBoundingBox();
		Vec3 origin = new Vec3(bb.minX, bb.minY, bb.minZ);
		Vec3 extents = new Vec3(bb.getXsize(), bb.getYsize(), bb.getZsize());

		if (!(level() instanceof ServerLevel slevel))
			return;

		for (Axis axis : Iterate.axes) {
			AxisDirection positive = AxisDirection.POSITIVE;
			double max = axis.choose(extents.x, extents.y, extents.z);
			Vec3 normal = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(axis, positive)
				.getUnitVec3i());
			for (Axis axis2 : Iterate.axes) {
				if (axis2 == axis)
					continue;
				double max2 = axis2.choose(extents.x, extents.y, extents.z);
				Vec3 normal2 = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(axis2, positive)
					.getUnitVec3i());
				for (Axis axis3 : Iterate.axes) {
					if (axis3 == axis2 || axis3 == axis)
						continue;
					double max3 = axis3.choose(extents.x, extents.y, extents.z);
					Vec3 normal3 = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(axis3, positive)
						.getUnitVec3i());

					for (int i = 0; i <= max * 2; i++) {
						for (int o1 : Iterate.zeroAndOne) {
							for (int o2 : Iterate.zeroAndOne) {
								Vec3 v = origin.add(normal.scale(i / 2f))
									.add(normal2.scale(max2 * o1))
									.add(normal3.scale(max3 * o2));

								slevel.sendParticles(ParticleTypes.ITEM_SLIME, v.x, v.y, v.z, 1, 0, 0, 0, 0);

							}
						}
					}
					break;
				}
				break;
			}
		}
	}
}
