package com.simibubi.create.content.kinetics.fan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessing;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's AirCurrent: the column of air in front of a fan, split into segments by processing type,
 * pushing / pulling entities and processing item entities in it.
 * <p>
 * Port changes: Create's AirFlowParticle is not ported; the client spawns vanilla dust coloured by the segment's
 * processing type ({@link FanProcessingType#morphAirFlow}) plus that type's extra particles, drifting with the
 * flow. Belt / depot handlers (TransportedItemStackHandlerBehaviour), copycat materials, the flying wind sound and
 * the server-side "flying kick" reset are not ported.
 */
public class AirCurrent {

	public static final TagKey<Block> FAN_TRANSPARENT = TagKey.create(Registries.BLOCK, Create.asResource("fan_transparent"));

	public final IAirCurrentSource source;
	public AABB bounds = new AABB(0, 0, 0, 0, 0, 0);
	public List<AirCurrentSegment> segments = new ArrayList<>();
	public @Nullable Direction direction;
	public boolean pushing;
	public float maxDistance;

	protected List<Entity> caughtEntities = new ArrayList<>();

	public AirCurrent(IAirCurrentSource source) {
		this.source = source;
	}

	public void tick() {
		if (direction == null)
			rebuild();
		if (direction == null)
			return;
		Level world = source.getAirCurrentWorld();
		if (world != null && world.isClientSide())
			spawnAirFlowParticle(world);

		tickAffectedEntities(world);
	}

	/** Stand-in for Create's AirFlowParticle: one coloured dust per tick (density config) drifting along the flow. */
	protected void spawnAirFlowParticle(Level world) {
		RandomSource random = world.getRandom();
		if (random.nextFloat() >= AllConfigs.fanParticleDensity() || maxDistance <= 0)
			return;
		Vec3i normal = direction.getUnitVec3i();
		Vec3 flow = Vec3.atLowerCornerOf(pushing ? normal : direction.getOpposite()
			.getUnitVec3i());
		float offset = .5f + random.nextFloat() * maxDistance;
		Vec3 pos = Vec3.atCenterOf(source.getAirCurrentPos())
			.add(Vec3.atLowerCornerOf(normal)
				.scale(offset))
			.add((random.nextFloat() - .5f) * .6f, (random.nextFloat() - .5f) * .6f, (random.nextFloat() - .5f) * .6f);
		float speed = Mth.clamp(Math.abs(source.getSpeed()) / 256f, .05f, .4f);

		int[] color = { 0xEEEEEE };
		float[] alpha = { .5f };
		List<Object[]> extras = new ArrayList<>();
		FanProcessingType type = getTypeAt(offset - .5f);
		if (type != null)
			type.morphAirFlow(new FanProcessingType.AirFlowParticleAccess() {
				@Override
				public void setColor(int c) {
					color[0] = c;
				}

				@Override
				public void setAlpha(float a) {
					alpha[0] = a;
				}

				@Override
				public void spawnExtraParticle(ParticleOptions options, float speedMultiplier) {
					extras.add(new Object[] { options, speedMultiplier });
				}
			}, random);

		Vec3 motion = flow.scale(speed);
		world.addParticle(new DustParticleOptions(color[0], .6f + alpha[0] * .4f), pos.x, pos.y, pos.z, motion.x, motion.y,
			motion.z);
		for (Object[] extra : extras) {
			Vec3 m = motion.scale((float) extra[1]);
			world.addParticle((ParticleOptions) extra[0], pos.x, pos.y, pos.z, m.x, m.y, m.z);
		}
	}

	protected void tickAffectedEntities(@Nullable Level world) {
		for (Iterator<Entity> iterator = caughtEntities.iterator(); iterator.hasNext();) {
			Entity entity = iterator.next();
			if (!entity.isAlive() || !entity.getBoundingBox()
				.intersects(bounds) || isPlayerCreativeFlying(entity)) {
				iterator.remove();
				continue;
			}

			Vec3i flow = (pushing ? direction : direction.getOpposite()).getUnitVec3i();
			float speed = Math.abs(source.getSpeed());
			float sneakModifier = entity.isShiftKeyDown() ? 4096f : 512f;
			double entityDistance = alignedDistanceToFace(entity.position(), source.getAirCurrentPos(), direction);
			// Create: entityDistanceOld cannot be 0 while entityDistance can, so division by 0 is avoided
			double entityDistanceOld = entity.position()
				.distanceTo(Vec3.atCenterOf(source.getAirCurrentPos()));
			float acceleration = (float) (speed / sneakModifier / (entityDistanceOld / maxDistance));
			Vec3 previousMotion = entity.getDeltaMovement();
			float maxAcceleration = 5;

			double xIn = Mth.clamp(flow.getX() * acceleration - previousMotion.x, -maxAcceleration, maxAcceleration);
			double yIn = Mth.clamp(flow.getY() * acceleration - previousMotion.y, -maxAcceleration, maxAcceleration);
			double zIn = Mth.clamp(flow.getZ() * acceleration - previousMotion.z, -maxAcceleration, maxAcceleration);

			entity.setDeltaMovement(previousMotion.add(new Vec3(xIn, yIn, zIn).scale(1 / 8f)));
			entity.resetFallDistance();

			FanProcessingType processingType = getTypeAt((float) entityDistance);
			if (processingType == null)
				continue;

			if (entity instanceof ItemEntity itemEntity) {
				if (world != null && world.isClientSide()) {
					processingType.spawnProcessingParticles(world, entity.position());
					continue;
				}
				if (FanProcessing.canProcess(itemEntity, processingType))
					FanProcessing.applyProcessing(itemEntity, processingType);
				continue;
			}

			if (world != null)
				processingType.affectEntity(entity, world);
		}
	}

	/** Catnip VecHelper.alignedDistanceToFace. */
	public static double alignedDistanceToFace(Vec3 pos, BlockPos blockPos, Direction face) {
		Direction.Axis axis = face.getAxis();
		return Math.abs(pos.get(axis) - (blockPos.get(axis) + (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0)));
	}

	public static boolean isPlayerCreativeFlying(Entity entity) {
		if (entity instanceof Player player)
			return player.isCreative() && player.getAbilities().flying;
		return false;
	}

	public void rebuild() {
		if (source.getSpeed() == 0) {
			maxDistance = 0;
			segments.clear();
			bounds = new AABB(0, 0, 0, 0, 0, 0);
			return;
		}

		direction = source.getAirflowOriginSide();
		pushing = source.getAirFlowDirection() == direction;
		maxDistance = source.getMaxDistance();

		Level world = source.getAirCurrentWorld();
		if (world == null)
			return;
		BlockPos start = source.getAirCurrentPos();
		float max = this.maxDistance;
		Direction facing = direction;
		Vec3 directionVec = Vec3.atLowerCornerOf(facing.getUnitVec3i());
		maxDistance = getFlowLimit(world, start, max, facing);

		// Determine segments with transported fluids/gases
		segments.clear();
		AirCurrentSegment currentSegment = null;
		FanProcessingType type = null;

		int limit = getLimit();
		int searchStart = pushing ? 1 : limit;
		int searchEnd = pushing ? limit : 1;
		int searchStep = pushing ? 1 : -1;
		int toOffset = pushing ? -1 : 0;

		for (int i = searchStart; i * searchStep <= searchEnd * searchStep; i += searchStep) {
			BlockPos currentPos = start.relative(direction, i);
			FanProcessingType newType = FanProcessingType.getAt(world, currentPos);
			if (newType != null)
				type = newType;
			if (currentSegment == null) {
				currentSegment = new AirCurrentSegment();
				currentSegment.startOffset = i + toOffset;
				currentSegment.type = type;
			} else if (currentSegment.type != type) {
				currentSegment.endOffset = i + toOffset;
				segments.add(currentSegment);
				currentSegment = new AirCurrentSegment();
				currentSegment.startOffset = i + toOffset;
				currentSegment.type = type;
			}
		}
		if (currentSegment != null) {
			currentSegment.endOffset = searchEnd + searchStep + toOffset;
			segments.add(currentSegment);
		}

		// Build Bounding Box
		if (maxDistance < 0.25f)
			bounds = new AABB(0, 0, 0, 0, 0, 0);
		else {
			float factor = maxDistance - 1;
			Vec3 scale = directionVec.scale(factor);
			if (factor > 0)
				bounds = new AABB(start.relative(direction)).expandTowards(scale);
			else
				bounds = new AABB(start.relative(direction)).contract(scale.x, scale.y, scale.z)
					.move(scale);
		}
	}

	public static float getFlowLimit(Level world, BlockPos start, float max, Direction facing) {
		for (int i = 0; i < max; i++) {
			BlockPos currentPos = start.relative(facing, i + 1);
			if (!world.isLoaded(currentPos))
				return i;

			BlockState state = world.getBlockState(currentPos);
			if (state.is(FAN_TRANSPARENT))
				continue;

			VoxelShape shape = state.getCollisionShape(world, currentPos);
			if (shape.isEmpty())
				continue;
			if (shape == Shapes.block())
				return i;
			double shapeDepth = findMaxDepth(shape, facing);
			if (shapeDepth == Double.POSITIVE_INFINITY)
				continue;
			return Math.min((float) (i + shapeDepth + 1 / 32d), max);
		}

		return max;
	}

	private static final double[][] DEPTH_TEST_COORDINATES = { { 0.25, 0.25 }, { 0.25, 0.75 }, { 0.5, 0.5 },
		{ 0.75, 0.25 }, { 0.75, 0.75 } };

	// Finds the maximum depth of the shape when traveling in the given direction. The result is always positive.
	// If there is a hole, the result will be Double.POSITIVE_INFINITY.
	private static double findMaxDepth(VoxelShape shape, Direction direction) {
		Direction.Axis axis = direction.getAxis();
		Direction.AxisDirection axisDirection = direction.getAxisDirection();
		double maxDepth = 0;

		for (double[] coordinates : DEPTH_TEST_COORDINATES) {
			double depth;
			if (axisDirection == Direction.AxisDirection.POSITIVE) {
				double min = shape.min(axis, coordinates[0], coordinates[1]);
				if (min == Double.POSITIVE_INFINITY)
					return Double.POSITIVE_INFINITY;
				depth = min;
			} else {
				double max = shape.max(axis, coordinates[0], coordinates[1]);
				if (max == Double.NEGATIVE_INFINITY)
					return Double.POSITIVE_INFINITY;
				depth = 1 - max;
			}
			if (depth > maxDepth)
				maxDepth = depth;
		}

		return maxDepth;
	}

	private int getLimit() {
		if ((float) (int) maxDistance == maxDistance)
			return (int) maxDistance;
		return (int) maxDistance + 1;
	}

	public void findEntities() {
		Level world = source.getAirCurrentWorld();
		caughtEntities.clear();
		if (world == null)
			return;
		caughtEntities = new ArrayList<>(world.getEntities((Entity) null, bounds, e -> true));
	}

	public @Nullable FanProcessingType getTypeAt(float offset) {
		if (offset >= 0 && offset <= maxDistance) {
			if (pushing) {
				for (AirCurrentSegment airCurrentSegment : segments)
					if (offset <= airCurrentSegment.endOffset)
						return airCurrentSegment.type;
			} else {
				for (AirCurrentSegment airCurrentSegment : segments)
					if (offset >= airCurrentSegment.endOffset)
						return airCurrentSegment.type;
			}
		}
		return null;
	}

	public static class AirCurrentSegment {
		private @Nullable FanProcessingType type;
		private int startOffset;
		private int endOffset;
	}

}
