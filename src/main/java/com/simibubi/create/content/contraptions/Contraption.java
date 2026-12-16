package com.simibubi.create.content.contraptions;


import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import org.apache.commons.lang3.tuple.MutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Contract;
import org.jspecify.annotations.Nullable;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlock;
import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlock;
import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.chassis.AbstractChassisBlock;
import com.simibubi.create.content.contraptions.chassis.ChassisBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.contraptions.render.ClientContraption;
import com.simibubi.create.content.kinetics.base.BlockBreakingMovementBehaviour;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlock;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.collision.CollisionList;
import com.simibubi.create.foundation.collision.CollisionList.Populate;
import com.simibubi.create.foundation.lib.data.UniqueLinkedList;
import com.simibubi.create.foundation.lib.math.BBHelper;
import com.simibubi.create.foundation.lib.nbt.NBTHelper;
import com.simibubi.create.foundation.utility.BlockHelper;
import com.simibubi.create.foundation.utility.Iterate;
import com.simibubi.create.infrastructure.config.AllConfigs;

import it.unimi.dsi.fastutil.objects.Object2BooleanArrayMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;


import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlock;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlock.PistonState;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonHeadBlock;
import com.simibubi.create.content.contraptions.piston.PistonExtensionPoleBlock;
import net.minecraft.world.level.block.state.properties.PistonType;
import com.simibubi.create.content.contraptions.pulley.PulleyBlock;
import com.simibubi.create.content.contraptions.pulley.PulleyBlock.MagnetBlock;
import com.simibubi.create.content.contraptions.pulley.PulleyBlock.RopeBlock;
import com.simibubi.create.content.contraptions.pulley.PulleyBlockEntity;
/**
 * Port of Create's Contraption (C1a): structure search, capture, save / load, removal from and placement back into
 * the world, actors.
 * <p>
 * Port changes, each marked where Create's code was: no stabilized sub-contraptions, seats / passengers, moving
 * interactions (C1b), contraption controls, creative crate, or the gantry / sticker / chain conveyor / bogey / pulley /
 * piston / cart assembler / redstone contact / train controls / sliding door / factory panel cases (those blocks are not
 * ported). Mounted storage: {@link MountedStorageManager} (C1s2). The block palette is written without
 * a vanilla {@code HashMapPalette} (same {@code Palette} / {@code State} format). NBT through 26.1.2's
 * {@code CompoundTag} getters ({@code getListOrEmpty}, {@code store} / {@code read} with codecs; BlockPos and UUID
 * in the same int-array format as before).
 */
public abstract class Contraption {

	public final CollisionList simplifiedEntityColliders = new CollisionList();
	public AbstractContraptionEntity entity;

	public AABB bounds;
	public BlockPos anchor;
	public boolean stalled;
	public boolean hasUniversalCreativeCrate;
	public boolean disassembled;

	// TODO: SoA to reduce map lookups.
	protected Map<BlockPos, StructureBlockInfo> blocks;
	protected Map<BlockPos, CompoundTag> updateTags;
	public Object2BooleanMap<BlockPos> isLegacy;
	protected List<MutablePair<StructureBlockInfo, MovementContext>> actors;
	protected List<ItemStack> disabledActors;
	protected Map<BlockPos, MovingInteractionBehaviour> interactors; // C1s3

	protected List<AABB> superglue;
	protected List<BlockPos> seats;
	protected Map<UUID, Integer> seatMapping;
	protected MountedStorageManager storage;
	protected Multimap<BlockPos, StructureBlockInfo> capturedMultiblocks;

	private Set<SuperGlueEntity> glueToRemove;

	/**
	 * All client-only data should be encapsulated here.
	 *
	 * <p>This field must be atomic as it is lazily accessed from both
	 * the render thread and flywheel executors.
	 *
	 * <h2>Client/Server Safety</h2>
	 * <p>Wrapping in an AtomicReference also makes this field server-safe,
	 * as type erasure means ClientContraption will not be class loaded when
	 * Contraption is class loaded.
	 * Even still, care must be taken to not call {@link #getOrCreateClientContraptionLazy()}
	 * from the server. The only references to that method should be in rendering code.
	 * Additional utilities are provided to safely access and send signals to the ClientContraption,
	 * without initializing it.
	 */
	private final AtomicReference<ClientContraption> clientContraption = new AtomicReference<>();

	// Thin server and client side level used for generating optimized collision shapes.
	protected ContraptionWorld collisionLevel;

	public Contraption() {
		blocks = new HashMap<>();
		updateTags = new HashMap<>();
		isLegacy = new Object2BooleanArrayMap<>();
		seats = new ArrayList<>();
		actors = new ArrayList<>();
		disabledActors = new ArrayList<>();
		interactors = new HashMap<>(); // C1s3
		superglue = new ArrayList<>();
		seatMapping = new HashMap<>();
		glueToRemove = new HashSet<>();
		storage = new MountedStorageManager();
		capturedMultiblocks = ArrayListMultimap.create();
	}

	public ContraptionWorld getContraptionWorld() {
		if (collisionLevel == null)
			collisionLevel = new ContraptionWorld(entity.level(), this);
		return collisionLevel;
	}

	public abstract boolean assemble(Level world, BlockPos pos) throws AssemblyException;

	public abstract boolean canBeStabilized(Direction facing, BlockPos localPos);

	public abstract ContraptionType getType();

	protected boolean customBlockPlacement(LevelAccessor world, BlockPos pos, BlockState state) {
		return false;
	}

	protected boolean customBlockRemoval(LevelAccessor world, BlockPos pos, BlockState state) {
		return false;
	}

	protected boolean addToInitialFrontier(Level world, BlockPos pos, Direction forcedDirection,
										   Queue<BlockPos> frontier) throws AssemblyException {
		return true;
	}

	public static Contraption fromNBT(Level world, CompoundTag nbt, boolean spawnData) {
		String type = nbt.getStringOr("Type", "");
		Contraption contraption = ContraptionType.fromType(type);
		contraption.readNBT(world, nbt, spawnData);
		contraption.collisionLevel = new ContraptionWorld(world, contraption);
		contraption.invalidateColliders();
		return contraption;
	}

	public boolean searchMovedStructure(Level world, BlockPos pos, @Nullable Direction forcedDirection)
		throws AssemblyException {
		Queue<BlockPos> frontier = new UniqueLinkedList<>();
		Set<BlockPos> visited = new HashSet<>();
		anchor = pos;

		if (bounds == null)
			bounds = new AABB(BlockPos.ZERO);

		if (!BlockMovementChecks.isBrittle(world.getBlockState(pos)))
			frontier.add(pos);
		if (!addToInitialFrontier(world, pos, forcedDirection, frontier))
			return false;
		for (int limit = 100000; limit > 0; limit--) {
			if (frontier.isEmpty())
				return true;
			if (!moveBlock(world, forcedDirection, frontier, visited))
				return false;
		}
		throw AssemblyException.structureTooLarge();
	}

	public void onEntityCreated(AbstractContraptionEntity entity) {
		this.entity = entity;

		// Port: stabilized sub-contraptions (bearings on a moving contraption) are not ported
		storage.initialize();
		invalidateColliders();
	}

	public void onEntityInitialize(Level world, AbstractContraptionEntity contraptionEntity) {
		// Port: Create rides stabilized sub-contraptions and seats passengers here; neither is ported
	}

	/**
	 * move the first block in frontier queue
	 */
	protected boolean moveBlock(Level world, @Nullable Direction forcedDirection, Queue<BlockPos> frontier,
								Set<BlockPos> visited) throws AssemblyException {
		BlockPos pos = frontier.poll();
		if (pos == null)
			return false;
		visited.add(pos);

		if (world.isOutsideBuildHeight(pos))
			return true;
		if (!world.isLoaded(pos))
			throw AssemblyException.unloadedChunk(pos);
		if (isAnchoringBlockAt(pos))
			return true;
		BlockState state = world.getBlockState(pos);
		if (!BlockMovementChecks.isMovementNecessary(state, world, pos))
			return true;
		if (!movementAllowed(state, world, pos))
			throw AssemblyException.unmovableBlock(pos, state);
		if (state.getBlock() instanceof AbstractChassisBlock
			&& !moveChassis(world, pos, forcedDirection, frontier, visited))
			return false;

		if (state.is(AllBlocks.BELT.get()))
			moveBelt(pos, frontier, visited, state);

		if (state.is(AllBlocks.WINDMILL_BEARING.get()) && world.getBlockEntity(pos) instanceof WindmillBearingBlockEntity wbbe)
			wbbe.disassembleForMovement();

		// Port: Create's gantry carriage / shaft, sticker and chain conveyor cases come back with those blocks

		// Double Chest halves stick together
		if (state.hasProperty(ChestBlock.TYPE) && state.hasProperty(ChestBlock.FACING)
			&& state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			Direction offset = ChestBlock.getConnectedDirection(state);
			BlockPos attached = pos.relative(offset);
			if (!visited.contains(attached))
				frontier.add(attached);
		}

		// Bearings potentially create stabilized sub-contraptions
		if (state.is(AllBlocks.MECHANICAL_BEARING.get()))
			moveBearing(pos, frontier, visited, state);

		// WM Bearings attach their structure when moved
		if (state.is(AllBlocks.WINDMILL_BEARING.get()))
			moveWindmillBearing(pos, frontier, visited, state);

		// Port: Create's seat and cart assembler cases come back with those blocks

		// Pulleys drag their rope and their attached structure (C4)
		if (state.getBlock() instanceof PulleyBlock)
			movePulley(world, pos, frontier, visited);

		// Pistons drag their attached poles and extension (C3)
		if (state.getBlock() instanceof MechanicalPistonBlock)
			if (!moveMechanicalPiston(world, pos, frontier, visited, state))
				return false;
		if (MechanicalPistonBlock.isExtensionPole(state))
			movePistonPole(world, pos, frontier, visited, state);
		if (MechanicalPistonBlock.isPistonHead(state))
			movePistonHead(world, pos, frontier, visited, state);

		// Slime blocks and super glue drag adjacent blocks if possible
		for (Direction offset : Iterate.directions) {
			BlockPos offsetPos = pos.relative(offset);
			BlockState blockState = world.getBlockState(offsetPos);
			if (isAnchoringBlockAt(offsetPos))
				continue;
			if (!movementAllowed(blockState, world, offsetPos)) {
				if (offset == forcedDirection)
					throw AssemblyException.unmovableBlock(pos, state);
				continue;
			}

			boolean wasVisited = visited.contains(offsetPos);
			boolean faceHasGlue = SuperGlueEntity.isGlued(world, pos, offset, glueToRemove);
			boolean blockAttachedTowardsFace =
				BlockMovementChecks.isBlockAttachedTowards(blockState, world, offsetPos, offset.getOpposite());
			boolean brittle = BlockMovementChecks.isBrittle(blockState);
			boolean canStick = !brittle && state.canStickTo(blockState) && blockState.canStickTo(state);
			if (canStick) {
				if (state.getPistonPushReaction() == PushReaction.PUSH_ONLY
					|| blockState.getPistonPushReaction() == PushReaction.PUSH_ONLY) {
					canStick = false;
				}
				if (BlockMovementChecks.isNotSupportive(state, offset)) {
					canStick = false;
				}
				if (BlockMovementChecks.isNotSupportive(blockState, offset.getOpposite())) {
					canStick = false;
				}
			}

			if (!wasVisited && (canStick || blockAttachedTowardsFace || faceHasGlue
				|| (offset == forcedDirection && !BlockMovementChecks.isNotSupportive(state, forcedDirection))))
				frontier.add(offsetPos);
		}

		addBlock(world, pos, capture(world, pos));
		if (blocks.size() <= AllConfigs.maxBlocksMoved())
			return true;
		else
			throw AssemblyException.structureTooLarge();
	}





	// C3: Create's piston cases of the structure search
	protected void movePistonHead(Level world, BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited,
								  BlockState state) {
		Direction direction = state.getValue(MechanicalPistonHeadBlock.FACING);
		BlockPos offset = pos.relative(direction.getOpposite());
		if (!visited.contains(offset)) {
			BlockState blockState = world.getBlockState(offset);
			if (MechanicalPistonBlock.isExtensionPole(blockState) && blockState.getValue(PistonExtensionPoleBlock.FACING)
				.getAxis() == direction.getAxis())
				frontier.add(offset);
			if (blockState.getBlock() instanceof MechanicalPistonBlock) {
				Direction pistonFacing = blockState.getValue(MechanicalPistonBlock.FACING);
				if (pistonFacing == direction
					&& blockState.getValue(MechanicalPistonBlock.STATE) == PistonState.EXTENDED)
					frontier.add(offset);
			}
		}
		if (state.getValue(MechanicalPistonHeadBlock.TYPE) == PistonType.STICKY) {
			BlockPos attached = pos.relative(direction);
			if (!visited.contains(attached))
				frontier.add(attached);
		}
	}

	protected void movePistonPole(Level world, BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited,
								  BlockState state) {
		for (Direction d : Iterate.directionsInAxis(state.getValue(PistonExtensionPoleBlock.FACING)
			.getAxis())) {
			BlockPos offset = pos.relative(d);
			if (!visited.contains(offset)) {
				BlockState blockState = world.getBlockState(offset);
				if (MechanicalPistonBlock.isExtensionPole(blockState) && blockState.getValue(PistonExtensionPoleBlock.FACING)
					.getAxis() == d.getAxis())
					frontier.add(offset);
				if (MechanicalPistonBlock.isPistonHead(blockState) && blockState.getValue(MechanicalPistonHeadBlock.FACING)
					.getAxis() == d.getAxis())
					frontier.add(offset);
				if (blockState.getBlock() instanceof MechanicalPistonBlock) {
					Direction pistonFacing = blockState.getValue(MechanicalPistonBlock.FACING);
					if (pistonFacing == d || pistonFacing == d.getOpposite()
						&& blockState.getValue(MechanicalPistonBlock.STATE) == PistonState.EXTENDED)
						frontier.add(offset);
				}
			}
		}
	}


	private boolean moveMechanicalPiston(Level world, BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited,
										 BlockState state) {
		Direction direction = state.getValue(MechanicalPistonBlock.FACING);
		PistonState pistonState = state.getValue(MechanicalPistonBlock.STATE);
		if (pistonState == PistonState.MOVING)
			return false;

		BlockPos offset = pos.relative(direction.getOpposite());
		if (!visited.contains(offset)) {
			BlockState poleState = world.getBlockState(offset);
			if (poleState.is(AllBlocks.PISTON_EXTENSION_POLE.get()) && poleState.getValue(PistonExtensionPoleBlock.FACING)
				.getAxis() == direction.getAxis())
				frontier.add(offset);
		}

		if (pistonState == PistonState.EXTENDED || MechanicalPistonBlock.isStickyPiston(state)) {
			offset = pos.relative(direction);
			if (!visited.contains(offset))
				frontier.add(offset);
		}

		return true;
	}

	// C4: Create's pulley case of the structure search: the rope and magnet below come along, then the structure
	private void movePulley(Level world, BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited) {
		int limit = AllConfigs.maxRopeLength();
		BlockPos ropePos = pos;
		while (limit-- >= 0) {
			ropePos = ropePos.below();
			if (!world.isLoaded(ropePos))
				break;
			BlockState ropeState = world.getBlockState(ropePos);
			Block block = ropeState.getBlock();
			if (!(block instanceof RopeBlock) && !(block instanceof MagnetBlock)) {
				if (!visited.contains(ropePos))
					frontier.add(ropePos);
				break;
			}
			addBlock(world, ropePos, capture(world, ropePos));
		}
	}

	private void moveWindmillBearing(BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited, BlockState state) {
		Direction facing = state.getValue(WindmillBearingBlock.FACING);
		BlockPos offset = pos.relative(facing);
		if (!visited.contains(offset))
			frontier.add(offset);
	}

	private void moveBearing(BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited, BlockState state) {
		Direction facing = state.getValue(MechanicalBearingBlock.FACING);
		// Port: no stabilized sub-contraptions; a moved bearing always drags what it faces
		BlockPos offset = pos.relative(facing);
		if (!visited.contains(offset))
			frontier.add(offset);
	}

	private void moveBelt(BlockPos pos, Queue<BlockPos> frontier, Set<BlockPos> visited, BlockState state) {
		BlockPos nextPos = BeltBlock.nextSegmentPosition(state, pos, true);
		BlockPos prevPos = BeltBlock.nextSegmentPosition(state, pos, false);
		if (nextPos != null && !visited.contains(nextPos))
			frontier.add(nextPos);
		if (prevPos != null && !visited.contains(prevPos))
			frontier.add(prevPos);
	}




	private boolean moveChassis(Level world, BlockPos pos, Direction movementDirection, Queue<BlockPos> frontier,
								Set<BlockPos> visited) {
		BlockEntity be = world.getBlockEntity(pos);
		if (!(be instanceof ChassisBlockEntity chassis))
			return false;
		chassis.addAttachedChasses(frontier, visited);
		List<BlockPos> includedBlockPositions = chassis.getIncludedBlockPositions(movementDirection, false);
		if (includedBlockPositions == null)
			return false;
		for (BlockPos blockPos : includedBlockPositions)
			if (!visited.contains(blockPos))
				frontier.add(blockPos);
		return true;
	}

	protected Pair<StructureBlockInfo, BlockEntity> capture(Level world, BlockPos pos) {
		BlockState blockstate = world.getBlockState(pos);
		if (blockstate.is(AllBlocks.POWERED_SHAFT.get()))
			blockstate = BlockHelper.copyProperties(blockstate, AllBlocks.SHAFT.get().defaultBlockState());
		// Port: Create's redstone contact, train controls and sliding door states come back with those blocks
		if (blockstate.getBlock() instanceof ButtonBlock) {
			blockstate = blockstate.setValue(ButtonBlock.POWERED, false);
			world.scheduleTick(pos, blockstate.getBlock(), -1);
		}
		if (blockstate.getBlock() instanceof PressurePlateBlock) {
			blockstate = blockstate.setValue(PressurePlateBlock.POWERED, false);
			world.scheduleTick(pos, blockstate.getBlock(), -1);
		}
		CompoundTag compoundnbt = getBlockEntityNBT(world, pos);
		BlockEntity blockEntity = world.getBlockEntity(pos);
		// Create swaps a powered shaft's block entity for a bracketed kinetic one; the port has no bracketed
		// kinetic type, the plain kinetic one carries the same data
		if (blockstate.is(AllBlocks.SHAFT.get()) && world.getBlockState(pos).is(AllBlocks.POWERED_SHAFT.get()))
			blockEntity = AllBlockEntityTypes.SIMPLE_KINETIC.get().create(pos, blockstate);

		return Pair.of(new StructureBlockInfo(pos, blockstate, compoundnbt), blockEntity);
	}

	protected void addBlock(Level level, BlockPos pos, Pair<StructureBlockInfo, BlockEntity> pair) {
		StructureBlockInfo captured = pair.getKey();
		BlockPos localPos = pos.subtract(anchor);
		BlockState state = captured.state();
		StructureBlockInfo structureBlockInfo = new StructureBlockInfo(localPos, state, captured.nbt());

		if (blocks.put(localPos, structureBlockInfo) != null)
			return;
		bounds = bounds.minmax(new AABB(localPos));

		BlockEntity be = pair.getValue();

		if (be != null) {
			CompoundTag updateTag = be.getUpdateTag(level.registryAccess());
			// empty tags are intentionally kept, see writeBlocksCompound
			// for testing, this line can be commented to emulate legacy behavior
			updateTags.put(localPos, updateTag);
		}

		storage.addBlock(level, state, pos, localPos, be);

		captureMultiblock(localPos, structureBlockInfo, be);

		if (MovementBehaviour.REGISTRY.get(state) != null)
			actors.add(MutablePair.of(structureBlockInfo, null));

		MovingInteractionBehaviour interactionBehaviour = MovingInteractionBehaviour.REGISTRY.get(state); // C1s3
		if (interactionBehaviour != null)
			interactors.put(localPos, interactionBehaviour);

		// Port: the creative crate is not ported
	}

	protected void captureMultiblock(BlockPos localPos, StructureBlockInfo structureBlockInfo, BlockEntity be) {
		if (!(be instanceof IMultiBlockEntityContainer multiBlockBE))
			return;

		CompoundTag nbt = structureBlockInfo.nbt();
		BlockPos controllerPos = localPos;
		if (nbt.contains("Controller"))
			controllerPos = toLocalPos(nbt.read("Controller", BlockPos.CODEC).orElse(null));
		nbt.store("Controller", BlockPos.CODEC, controllerPos);

		if (updateTags.containsKey(localPos))
			updateTags.get(localPos).store("Controller", BlockPos.CODEC, controllerPos);

		if (multiBlockBE.isController() && multiBlockBE.getHeight() <= 1 && multiBlockBE.getWidth() <= 1) {
			nbt.store("LastKnownPos", BlockPos.CODEC, BlockPos.ZERO.below(Integer.MAX_VALUE - 1));
			return;
		}

		nbt.remove("LastKnownPos");
		capturedMultiblocks.put(controllerPos, structureBlockInfo);
	}

	@Nullable
	protected CompoundTag getBlockEntityNBT(Level world, BlockPos pos) {
		BlockEntity blockEntity = world.getBlockEntity(pos);
		if (blockEntity == null)
			return null;
		CompoundTag nbt = blockEntity.saveWithFullMetadata(world.registryAccess());
		nbt.remove("x");
		nbt.remove("y");
		nbt.remove("z");

		return nbt;
	}

	protected BlockPos toLocalPos(BlockPos globalPos) {
		return globalPos.subtract(anchor);
	}

	protected boolean movementAllowed(BlockState state, Level world, BlockPos pos) {
		return BlockMovementChecks.isMovementAllowed(state, world, pos);
	}

	protected boolean isAnchoringBlockAt(BlockPos pos) {
		return pos.equals(anchor);
	}

	public void readNBT(Level world, CompoundTag nbt, boolean spawnData) {
		Tag blocks = nbt.get("Blocks");
		// used to differentiate between the 'old' and the paletted serialization
		boolean usePalettedDeserialization =
			blocks instanceof CompoundTag blocksTag && blocksTag.contains("Palette");
		readBlocksCompound(blocks, world, usePalettedDeserialization);

		capturedMultiblocks.clear();
		nbt.getListOrEmpty("CapturedMultiblocks").forEach(c -> {
			CompoundTag tag = (CompoundTag) c;
			if (tag.getCompound("Controller").isEmpty() && tag.getList("Parts").isEmpty())
				return;

			BlockPos controllerPos = tag.read("Controller", BlockPos.CODEC).orElse(null);
				tag.getListOrEmpty("Parts")
					.forEach(part -> {
						CompoundTag cPart = (CompoundTag) part;
						BlockPos partPos = cPart.contains("Pos") ? cPart.read("Pos", BlockPos.CODEC).orElse(null)
							: new BlockPos(cPart.getIntOr("X", 0), cPart.getIntOr("Y", 0), cPart.getIntOr("Z", 0));
						StructureBlockInfo partInfo = this.blocks.get(partPos);
						capturedMultiblocks.put(controllerPos, partInfo);
					});
			});

		storage.read(nbt, world.registryAccess(), spawnData, this);

		actors.clear();
		nbt.getListOrEmpty("Actors")
			.forEach(c -> {
				CompoundTag comp = (CompoundTag) c;
				StructureBlockInfo info = this.blocks.get(comp.read("Pos", BlockPos.CODEC).orElse(null));
				if (info == null)
					return;
				MovementContext context = MovementContext.readNBT(world, info, comp, this);
				getActors().add(MutablePair.of(info, context));
			});

		disabledActors = NBTHelper.readItemList(nbt.getListOrEmpty("DisabledActors"), world.registryAccess());
		interactors.clear(); // C1s3
		nbt.getListOrEmpty("Interactors").forEach(t -> {
			BlockPos pos = ((CompoundTag) t).read("Pos", BlockPos.CODEC).orElse(null);
			StructureBlockInfo info = pos == null ? null : getBlocks().get(pos);
			if (info == null)
				return;
			MovingInteractionBehaviour behaviour = MovingInteractionBehaviour.REGISTRY.get(info.state());
			if (behaviour != null)
				interactors.put(pos, behaviour);
		});
		for (ItemStack stack : disabledActors)
			setActorsActive(stack, false);

		superglue.clear();
		NBTHelper.iterateCompoundList(nbt.getListOrEmpty("Superglue"),
			c -> superglue.add(SuperGlueEntity.readBoundingBox(c)));

		seats.clear();
		NBTHelper.iterateCompoundList(nbt.getListOrEmpty("Seats"),
			c -> seats.add(c.contains("Pos") ? c.read("Pos", BlockPos.CODEC).orElse(null)
				: new BlockPos(c.getIntOr("X", 0), c.getIntOr("Y", 0), c.getIntOr("Z", 0))));

		seatMapping.clear();
		NBTHelper.iterateCompoundList(nbt.getListOrEmpty("Passengers"),
			c -> c.read("Id", UUIDUtil.CODEC).ifPresent(id -> seatMapping.put(id, c.getIntOr("Seat", 0))));

		if (nbt.contains("BoundsFront"))
			bounds = NBTHelper.readAABB(nbt.getListOrEmpty("BoundsFront"));

		stalled = nbt.getBooleanOr("Stalled", false);
		hasUniversalCreativeCrate = nbt.getBooleanOr("BottomlessSupply", false);
		anchor = nbt.read("Anchor", BlockPos.CODEC).orElse(null);
	}

	public CompoundTag writeNBT(HolderLookup.Provider registries, boolean spawnPacket) {
		CompoundTag nbt = new CompoundTag();
		Identifier typeId = CreateBuiltInRegistries.CONTRAPTION_TYPE.getKey(this.getType());
		nbt.putString("Type", typeId.toString());

		CompoundTag blocksNBT = writeBlocksCompound(spawnPacket);

		ListTag multiblocksNBT = new ListTag();
		capturedMultiblocks.keySet().forEach(controllerPos -> {
			CompoundTag tag = new CompoundTag();
			tag.store("Controller", BlockPos.CODEC, controllerPos);

			Collection<StructureBlockInfo> multiblockParts = capturedMultiblocks.get(controllerPos);
			ListTag partsNBT = new ListTag();
			multiblockParts.forEach(info -> {
				CompoundTag c = new CompoundTag();
				c.store("Pos", BlockPos.CODEC, info.pos());
				partsNBT.add(c);
			});
			tag.put("Parts", partsNBT);

			multiblocksNBT.add(tag);
		});

		ListTag actorsNBT = new ListTag();
		for (MutablePair<StructureBlockInfo, MovementContext> actor : getActors()) {
			MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(actor.left.state());
			if (behaviour == null)
				continue;
			CompoundTag compound = new CompoundTag();
			compound.store("Pos", BlockPos.CODEC, actor.left.pos());
			behaviour.writeExtraData(actor.right);
			actor.right.writeToNBT(compound);
			actorsNBT.add(compound);
		}

		ListTag disabledActorsNBT = NBTHelper.writeItemList(disabledActors, registries);

		ListTag superglueNBT = new ListTag();
		if (!spawnPacket) {
			for (AABB glueEntry : superglue) {
				CompoundTag c = new CompoundTag();
				SuperGlueEntity.writeBoundingBox(c, glueEntry);
				superglueNBT.add(c);
			}
		}

		writeStorage(nbt, registries, spawnPacket);

		nbt.put("Seats", NBTHelper.writeCompoundList(getSeats(), pos -> {
			CompoundTag c = new CompoundTag();
			c.store("Pos", BlockPos.CODEC, pos);
			return c;
		}));
		nbt.put("Passengers", NBTHelper.writeCompoundList(getSeatMapping().entrySet(), e -> {
			CompoundTag tag = new CompoundTag();
			tag.store("Id", UUIDUtil.CODEC, e.getKey());
			tag.putInt("Seat", e.getValue());
			return tag;
		}));


		nbt.put("Blocks", blocksNBT);
		nbt.put("Actors", actorsNBT);
		nbt.put("CapturedMultiblocks", multiblocksNBT);
		ListTag interactorNBT = new ListTag(); // C1s3
		for (BlockPos pos : interactors.keySet()) {
			CompoundTag c = new CompoundTag();
			c.store("Pos", BlockPos.CODEC, pos);
			interactorNBT.add(c);
		}
		nbt.put("Interactors", interactorNBT);
		nbt.put("DisabledActors", disabledActorsNBT);
		nbt.put("Superglue", superglueNBT);
		nbt.store("Anchor", BlockPos.CODEC, anchor);
		nbt.putBoolean("Stalled", stalled);
		nbt.putBoolean("BottomlessSupply", hasUniversalCreativeCrate);

		if (bounds != null) {
			ListTag bb = NBTHelper.writeAABB(bounds);
			nbt.put("BoundsFront", bb);
		}

		return nbt;
	}

	public void writeStorage(CompoundTag nbt, HolderLookup.Provider registries, boolean spawnPacket) {
		storage.write(nbt, registries, spawnPacket);
	}

	private CompoundTag writeBlocksCompound(boolean spawnPacket) {
		CompoundTag compound = new CompoundTag();
		// Port: Create uses a vanilla HashMapPalette; same Palette / State format from a list + identity map
		List<BlockState> palette = new ArrayList<>();
		Map<BlockState, Integer> paletteIds = new IdentityHashMap<>();
		ListTag blockList = new ListTag();

		for (StructureBlockInfo block : this.blocks.values()) {
			int id = paletteIds.computeIfAbsent(block.state(), st -> {
				palette.add(st);
				return palette.size() - 1;
			});
			BlockPos pos = block.pos();
			CompoundTag c = new CompoundTag();
			c.putLong("Pos", pos.asLong());
			c.putInt("State", id);

			CompoundTag updateTag = updateTags.get(pos);
			if (spawnPacket) {
				// for client sync, treat the updateTag as the data
				if (updateTag != null) {
					c.put("Data", updateTag);
				} else if (block.nbt() != null) {
					// an updateTag is saved for all BlockEntities, even when empty.
					// this case means that the contraption was assembled pre-updateTags.
					// in this case, we need to use the full BlockEntity data.
					c.put("Data", block.nbt());
					NBTHelper.putMarker(c, "Legacy");
				}
			} else {
				// otherwise, write actual data as the data, save updateTag on its own
				if (block.nbt() != null) {
					c.put("Data", block.nbt());
				}
				if (updateTag != null) {
					c.put("UpdateTag", updateTag);
				}
			}
			blockList.add(c);
		}

		ListTag paletteNBT = new ListTag();
		for (BlockState paletteState : palette)
			paletteNBT.add(NbtUtils.writeBlockState(paletteState));

		compound.put("Palette", paletteNBT);
		compound.put("BlockList", blockList);

		return compound;
	}

	private void readBlocksCompound(Tag compound, Level world, boolean usePalettedDeserialization) {
		blocks.clear();
		updateTags.clear();
		isLegacy.clear();

		HolderGetter<Block> holderGetter = world.holderLookup(Registries.BLOCK);
		List<BlockState> palette = null;
		ListTag blockList;
		if (usePalettedDeserialization) {
			CompoundTag c = ((CompoundTag) compound);
			palette = new ArrayList<>();
			ListTag list = c.getListOrEmpty("Palette");
			for (int i = 0; i < list.size(); ++i)
				palette.add(NbtUtils.readBlockState(holderGetter, list.getCompoundOrEmpty(i)));

			blockList = c.getListOrEmpty("BlockList");
		} else {
			blockList = (ListTag) compound;
		}

		for (Tag tag : blockList) {
			CompoundTag c = (CompoundTag) tag;

			StructureBlockInfo info = usePalettedDeserialization ? readStructureBlockInfo(c, palette) : legacyReadStructureBlockInfo(c, holderGetter);

			this.blocks.put(info.pos(), info);

			if (c.getCompound("UpdateTag").isPresent()) {
				CompoundTag updateTag = c.getCompoundOrEmpty("UpdateTag");
				// it's very important that empty tags are read here. see writeBlocksCompound
				this.updateTags.put(info.pos(), updateTag);
			}

			// Mark the pos if it has the legacy marker.
			// This will be used when creating BlockEntities for the ClientContraption.
			this.isLegacy.put(info.pos(), c.contains("Legacy"));
		}

		resetClientContraption();
	}

	private static StructureBlockInfo readStructureBlockInfo(CompoundTag blockListEntry, List<BlockState> palette) {
		return new StructureBlockInfo(BlockPos.of(blockListEntry.getLongOr("Pos", 0L)),
			Objects.requireNonNull(palette.get(blockListEntry.getIntOr("State", 0))),
			blockListEntry.contains("Data") ? blockListEntry.getCompoundOrEmpty("Data") : null);
	}

	private static StructureBlockInfo legacyReadStructureBlockInfo(CompoundTag blockListEntry, HolderGetter<Block> holderGetter) {
		return new StructureBlockInfo(blockListEntry.read("Pos", BlockPos.CODEC).orElse(null),
			NbtUtils.readBlockState(holderGetter, blockListEntry.getCompoundOrEmpty("Block")),
			blockListEntry.contains("Data") ? blockListEntry.getCompoundOrEmpty("Data") : null);
	}

	public void removeBlocksFromWorld(Level world, BlockPos offset) {
		glueToRemove.forEach(glue -> {
			superglue.add(glue.getBoundingBox()
				.move(Vec3.atLowerCornerOf(offset.offset(anchor))
					.scale(-1)));
			glue.discard();
		});

		List<BoundingBox> minimisedGlue = new ArrayList<>();
		for (int i = 0; i < superglue.size(); i++)
			minimisedGlue.add(null);

		for (boolean brittles : Iterate.trueAndFalse) {
			for (Iterator<StructureBlockInfo> iterator = blocks.values()
				.iterator(); iterator.hasNext(); ) {
				StructureBlockInfo block = iterator.next();
				if (brittles != BlockMovementChecks.isBrittle(block.state()))
					continue;

				for (int i = 0; i < superglue.size(); i++) {
					AABB aabb = superglue.get(i);
					if (aabb == null
						|| !aabb.contains(block.pos().getX() + .5, block.pos().getY() + .5, block.pos().getZ() + .5))
						continue;
					if (minimisedGlue.get(i) == null)
						minimisedGlue.set(i, new BoundingBox(block.pos()));
					else
						minimisedGlue.set(i, BBHelper.encapsulate(minimisedGlue.get(i), block.pos()));
				}

				BlockPos add = block.pos().offset(anchor)
					.offset(offset);
				if (customBlockRemoval(world, add, block.state()))
					continue;
				BlockState oldState = world.getBlockState(add);
				Block blockIn = oldState.getBlock();
				boolean blockMismatch = block.state().getBlock() != blockIn;
				blockMismatch &= blockIn != AllBlocks.POWERED_SHAFT.get() || !block.state().is(AllBlocks.SHAFT.get());
				if (blockMismatch)
					iterator.remove();
				world.removeBlockEntity(add);
				int flags = Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE
					| Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE;
				if (blockIn instanceof SimpleWaterloggedBlock && oldState.hasProperty(BlockStateProperties.WATERLOGGED)
					&& oldState.getValue(BlockStateProperties.WATERLOGGED)) {
					world.setBlock(add, Blocks.WATER.defaultBlockState(), flags);
					continue;
				}
				world.setBlock(add, Blocks.AIR.defaultBlockState(), flags);
			}
		}

		superglue.clear();
		for (BoundingBox box : minimisedGlue) {
			if (box == null)
				continue;
			AABB bb = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
			if (bb.getSize() > 1.01)
				superglue.add(bb);
		}

		for (StructureBlockInfo block : blocks.values()) {
			BlockPos add = block.pos().offset(anchor)
				.offset(offset);
//			if (!shouldUpdateAfterMovement(block))
//				continue;

			int flags = Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL;
			world.sendBlockUpdated(add, block.state(), Blocks.AIR.defaultBlockState(), flags);

			// when the blockstate is set to air, the block's POI data is removed, but
			// markAndNotifyBlock tries to
			// remove it again, so to prevent an error from being logged by double-removal
			// we add the POI data back now
			// (code copied from ServerWorld.onBlockStateChange)
			ServerLevel serverWorld = (ServerLevel) world;
			PoiTypes.forState(block.state())
				.ifPresent(poiType -> {
					world.getServer()
						.execute(() -> {
							serverWorld.getPoiManager()
								.add(add, poiType);
						});
				});

			world.markAndNotifyBlock(add, world.getChunkAt(add), block.state(), Blocks.AIR.defaultBlockState(), flags,
				512);
			block.state().updateIndirectNeighbourShapes(world, add, flags & -2);
		}
	}

	public void addBlocksToWorld(Level world, StructureTransform transform) {
		if (disassembled)
			return;
		disassembled = true;

		boolean shouldDropBlocks = !AllConfigs.noDropWhenContraptionReplaceBlocks();

		translateMultiblockControllers(transform);

		for (boolean nonBrittles : Iterate.trueAndFalse) {
			for (StructureBlockInfo block : blocks.values()) {
				if (nonBrittles == BlockMovementChecks.isBrittle(block.state()))
					continue;

				BlockPos targetPos = transform.apply(block.pos());
				BlockState state = transform.apply(block.state());

				if (customBlockPlacement(world, targetPos, state))
					continue;

				if (nonBrittles)
					for (Direction face : Iterate.directions)
						state = state.updateShape(world, world, targetPos, face, targetPos.relative(face),
							world.getBlockState(targetPos.relative(face)), world.getRandom());

				BlockState blockState = world.getBlockState(targetPos);
				if (blockState.getDestroySpeed(world, targetPos) == -1 || (state.getCollisionShape(world, targetPos)
					.isEmpty()
					&& !blockState.getCollisionShape(world, targetPos)
					.isEmpty())) {
					if (targetPos.getY() == world.getMinY())
						targetPos = targetPos.above();
					world.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, targetPos, Block.getId(state));
					if (shouldDropBlocks) {
						Block.dropResources(state, world, targetPos, null);
					}
					continue;
				}
				if (state.getBlock() instanceof SimpleWaterloggedBlock
					&& state.hasProperty(BlockStateProperties.WATERLOGGED)) {
					FluidState fluidState = world.getFluidState(targetPos);
					state = state.setValue(BlockStateProperties.WATERLOGGED, fluidState.getType() == Fluids.WATER);
				}

				world.destroyBlock(targetPos, shouldDropBlocks);

				if (state.is(AllBlocks.SHAFT.get()))
					state = PoweredShaftBlock.stillValid(state, world, targetPos) ? PoweredShaftBlock.getEquivalent(state)
						: state; // Create: ShaftBlock.pickCorrectShaftType
				// Stop Sculk shriekers from getting "stuck" if moved mid-shriek.
				if (state.is(Blocks.SCULK_SHRIEKER)) {
					state = Blocks.SCULK_SHRIEKER.defaultBlockState();
				}

				world.setBlock(targetPos, state, Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL);

				boolean verticalRotation = transform.rotationAxis == null || transform.rotationAxis.isHorizontal();
				verticalRotation = verticalRotation && transform.rotation != Rotation.NONE;
				if (verticalRotation) {
					if (state.getBlock() instanceof RopeBlock || state.getBlock() instanceof MagnetBlock // C4
						|| state.getBlock() instanceof DoorBlock)
						world.destroyBlock(targetPos, shouldDropBlocks);
				}

				BlockEntity blockEntity = world.getBlockEntity(targetPos);

				CompoundTag tag = block.nbt();

				// Temporary fix: Calling load(CompoundTag tag) on a Sculk sensor causes it to not react to vibrations.
				if (state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.SCULK_SHRIEKER))
					tag = null;

				// Port: Create runs Catnip's NBTProcessors.process(state, be, tag, false) here: per-type filters
				// registered for schematics (the port registers none) and removal of command click events from sign
				// text. Not ported: data goes back as saved, so a sign keeps any click event it had before moving
				if (blockEntity != null && tag != null) {
					tag.putInt("x", targetPos.getX());
					tag.putInt("y", targetPos.getY());
					tag.putInt("z", targetPos.getZ());


					if (verticalRotation && blockEntity instanceof PulleyBlockEntity) { // C4
						tag.remove("Offset");
						tag.remove("InitialOffset");
					}
					if (blockEntity instanceof IMultiBlockEntityContainer) {
						if (tag.contains("LastKnownPos") || capturedMultiblocks.isEmpty()) {
							tag.store("LastKnownPos", BlockPos.CODEC, BlockPos.ZERO.below(Integer.MAX_VALUE - 1));
							tag.remove("Controller");
						}
					}

					blockEntity.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), tag));
				}

				storage.unmount(world, block, targetPos, blockEntity);

				if (blockEntity != null) {
					transform.apply(blockEntity);
				}
			}
		}

		for (StructureBlockInfo block : blocks.values()) {
			if (!shouldUpdateAfterMovement(block))
				continue;
			BlockPos targetPos = transform.apply(block.pos());
			world.markAndNotifyBlock(targetPos, world.getChunkAt(targetPos), block.state(), block.state(),
				Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL, 512);
		}

		for (AABB box : superglue) {
			box = new AABB(transform.apply(new Vec3(box.minX, box.minY, box.minZ)),
				transform.apply(new Vec3(box.maxX, box.maxY, box.maxZ)));
			if (!world.isClientSide())
				world.addFreshEntity(new SuperGlueEntity(world, box));
		}
	}

	protected void translateMultiblockControllers(StructureTransform transform) {
		if (transform.rotationAxis != null && transform.rotationAxis != Axis.Y && transform.rotation != Rotation.NONE) {
			capturedMultiblocks.values().forEach(info -> {
				info.nbt().store("LastKnownPos", BlockPos.CODEC, BlockPos.ZERO.below(Integer.MAX_VALUE - 1));
			});
			return;
		}

		capturedMultiblocks.keySet().forEach(controllerPos -> {
			Collection<StructureBlockInfo> multiblockParts = capturedMultiblocks.get(controllerPos);
			Optional<BoundingBox> optionalBoundingBox = BoundingBox.encapsulatingPositions(multiblockParts.stream().map(info -> transform.apply(info.pos())).toList());
			if (optionalBoundingBox.isEmpty())
				return;

			BoundingBox boundingBox = optionalBoundingBox.get();
			BlockPos newControllerPos = new BlockPos(boundingBox.minX(), boundingBox.minY(), boundingBox.minZ());
			BlockPos otherPos = transform.unapply(newControllerPos);

			multiblockParts.forEach(info -> info.nbt().store("Controller", BlockPos.CODEC, newControllerPos));

			if (controllerPos.equals(otherPos))
				return;

			// swap nbt data to the new controller position
			StructureBlockInfo prevControllerInfo = blocks.get(controllerPos);
			StructureBlockInfo newControllerInfo = blocks.get(otherPos);
			if (prevControllerInfo == null || newControllerInfo == null)
				return;

			blocks.put(otherPos, new StructureBlockInfo(newControllerInfo.pos(), newControllerInfo.state(), prevControllerInfo.nbt()));
			blocks.put(controllerPos, new StructureBlockInfo(prevControllerInfo.pos(), prevControllerInfo.state(), newControllerInfo.nbt()));
		});
	}

	public void addPassengersToWorld(Level world, StructureTransform transform, List<Entity> seatedEntities) {
		// Port: seats are not ported; Create sits each passenger back down on its seat block here
	}

	public void startMoving(Level world) {
		disabledActors.clear();

		for (MutablePair<StructureBlockInfo, MovementContext> pair : actors) {
			MovementContext context = new MovementContext(world, pair.left, this);
			MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(pair.left.state());
			if (behaviour != null)
				behaviour.startMoving(context);
			pair.setRight(context);
			// Port: contraption controls are not ported (Create disables actors they start disabled here)
		}

		for (ItemStack stack : disabledActors)
			setActorsActive(stack, false);
	}


	public boolean isActorTypeDisabled(ItemStack filter) {
		return disabledActors.stream()
			.anyMatch(i -> ItemStack.isSameItemSameComponents(i, filter)); // Create: ContraptionControlsMovement.isSameFilter
	}

	public void setActorsActive(ItemStack referenceStack, boolean enable) {
		for (MutablePair<StructureBlockInfo, MovementContext> pair : actors) {
			MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(pair.left.state());
			if (behaviour == null)
				continue;
			ItemStack behaviourStack = behaviour.canBeDisabledVia(pair.right);
			if (behaviourStack == null)
				continue;
			if (!referenceStack.isEmpty() && !ItemStack.isSameItemSameComponents(referenceStack, behaviourStack))
				continue;
			pair.right.disabled = !enable;
			if (!enable)
				behaviour.onDisabledByControls(pair.right);
		}
	}

	public Map<BlockPos, MovingInteractionBehaviour> getInteractors() { // C1s3
		return interactors;
	}
	public List<ItemStack> getDisabledActors() {
		return disabledActors;
	}

	public void stop(Level world) {
		forEachActor(world, (behaviour, ctx) -> {
			behaviour.stopMoving(ctx);
			ctx.position = null;
			ctx.motion = Vec3.ZERO;
			ctx.relativeMotion = Vec3.ZERO;
			ctx.rotation = v -> v;
		});
	}

	public void forEachActor(Level world, BiConsumer<MovementBehaviour, MovementContext> callBack) {
		for (MutablePair<StructureBlockInfo, MovementContext> pair : actors) {
			MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(pair.getLeft().state());
			if (behaviour == null)
				continue;
			callBack.accept(behaviour, pair.getRight());
		}
	}

	protected boolean shouldUpdateAfterMovement(StructureBlockInfo info) {
		if (PoiTypes.forState(info.state())
			.isPresent())
			return false;
		return true;
	}

	public void expandBoundsAroundAxis(Axis axis) {
		Set<BlockPos> blocks = getBlocks().keySet();

		int radius = (int) (Math.ceil(getRadius(blocks, axis)));

		int maxX = radius + 2;
		int maxY = radius + 2;
		int maxZ = radius + 2;
		int minX = -radius - 1;
		int minY = -radius - 1;
		int minZ = -radius - 1;

		if (axis == Axis.X) {
			maxX = (int) bounds.maxX;
			minX = (int) bounds.minX;
		} else if (axis == Axis.Y) {
			maxY = (int) bounds.maxY;
			minY = (int) bounds.minY;
		} else if (axis == Axis.Z) {
			maxZ = (int) bounds.maxZ;
			minZ = (int) bounds.minZ;
		}

		bounds = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
	}

	public Map<UUID, Integer> getSeatMapping() {
		return seatMapping;
	}

	public BlockPos getSeatOf(UUID entityId) {
		if (!getSeatMapping().containsKey(entityId))
			return null;
		int seatIndex = getSeatMapping().get(entityId);
		if (seatIndex >= getSeats().size())
			return null;
		return getSeats().get(seatIndex);
	}

	public BlockPos getBearingPosOf(UUID subContraptionEntityId) {
		return null; // Port: no stabilized sub-contraptions
	}

	public void setSeatMapping(Map<UUID, Integer> seatMapping) {
		this.seatMapping = seatMapping;
	}

	public List<BlockPos> getSeats() {
		return seats;
	}

	public Map<BlockPos, StructureBlockInfo> getBlocks() {
		return blocks;
	}

	public Object2BooleanMap<BlockPos> getIsLegacy() {
		return isLegacy;
	}

	public List<MutablePair<StructureBlockInfo, MovementContext>> getActors() {
		return actors;
	}

	@Nullable
	public MutablePair<StructureBlockInfo, MovementContext> getActorAt(BlockPos localPos) {
		for (MutablePair<StructureBlockInfo, MovementContext> pair : actors)
			if (localPos.equals(pair.left.pos()))
				return pair;
		return null;
	}


	public void invalidateColliders() {
		getContraptionWorld();
		simplifiedEntityColliders.size = 0;

		var populate = new Populate(simplifiedEntityColliders);

		for (Entry<BlockPos, StructureBlockInfo> entry : blocks.entrySet()) {
			StructureBlockInfo info = entry.getValue();
			BlockPos localPos = entry.getKey();
			VoxelShape collisionShape = info.state().getCollisionShape(collisionLevel, localPos, CollisionContext.empty());
			if (collisionShape.isEmpty())
				continue;

			populate.offsetX = localPos.getX();
			populate.offsetY = localPos.getY();
			populate.offsetZ = localPos.getZ();
			collisionShape.forAllBoxes(populate);
		}
	}

	public static double getRadius(Iterable<? extends Vec3i> blocks, Axis axis) {
		Axis axisA;
		Axis axisB;

		switch (axis) {
			case X -> {
				axisA = Axis.Y;
				axisB = Axis.Z;
			}
			case Y -> {
				axisA = Axis.X;
				axisB = Axis.Z;
			}
			case Z -> {
				axisA = Axis.X;
				axisB = Axis.Y;
			}
			default -> throw new IllegalStateException("Unexpected value: " + axis);
		}

		int maxDistSq = 0;
		for (Vec3i vec : blocks) {
			int a = vec.get(axisA);
			int b = vec.get(axisB);

			int distSq = a * a + b * b;

			if (distSq > maxDistSq)
				maxDistSq = distSq;
		}

		return Math.sqrt(maxDistSq);
	}

	public MountedStorageManager getStorage() {
		return this.storage;
	}

	public boolean isHiddenInPortal(BlockPos localPos) {
		return false;
	}

	@Nullable
	public CollisionList getSimplifiedEntityColliders() {
		return simplifiedEntityColliders;
	}

	public void tickStorage(AbstractContraptionEntity entity) {
		getStorage().tick(entity);
	}

	public boolean containsBlockBreakers() {
		for (MutablePair<StructureBlockInfo, MovementContext> pair : actors) {
			MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(pair.getLeft().state());
			if (behaviour instanceof BlockBreakingMovementBehaviour)
				return true;
		}
		return false;
	}

	/**
	 * See the docs on {@link #clientContraption}.
	 */
	public final ClientContraption getOrCreateClientContraptionLazy() {
		var out = clientContraption.getAcquire();
		if (out == null) {
			// Another thread may hit this block in the same moment.
			// One thread will win and the ContraptionRenderInfo that
			// it generated will become canonical. It's important that
			// we only maintain one RenderInfo instance, specifically
			// for the VirtualRenderWorld inside.
			clientContraption.compareAndExchangeRelease(null, createClientContraption());

			// Must get again to ensure we have the canonical instance.
			out = clientContraption.getAcquire();
		}
		return out;
	}

	/**
	 * Create a <em>new</em> {@link ClientContraption} instance.
	 * This will only be called once, when the contraption first has its
	 * animation processed by either the render thread or a flywheel executor thread.
	 *
	 * <p>Most contraptions will not need to implement this.
	 *
	 * @return A new ClientContraption instance.
	 */
	@Contract(" -> new")
	protected ClientContraption createClientContraption() {
		return new ClientContraption(this);
	}

	/**
	 * Entirely reset the client contraption, rebuilding the client level and re-running light updates.
	 */
	public void resetClientContraption() {
		var maybeNullClientContraption = this.clientContraption.getAcquire();

		// Nothing to invalidate if it hasn't been created yet.
		if (maybeNullClientContraption != null) {
			maybeNullClientContraption.resetRenderLevel();
		}
	}

	/**
	 * Invalidate the structure of the client contraption, triggering a rebuild of the main mesh.
	 */
	public void invalidateClientContraptionStructure() {
		var maybeNullClientContraption = this.clientContraption.getAcquire();

		// Nothing to invalidate if it hasn't been created yet.
		if (maybeNullClientContraption != null) {
			maybeNullClientContraption.invalidateStructure();
		}
	}

	/**
	 * Invalidate the children of the client contraption, triggering a rebuild of all child visuals.
	 */
	public void invalidateClientContraptionChildren() {
		var maybeNullClientContraption = this.clientContraption.getAcquire();

		// Nothing to invalidate if it hasn't been created yet.
		if (maybeNullClientContraption != null) {
			maybeNullClientContraption.invalidateChildren();
		}
	}

	@Nullable
	public BlockEntity getBlockEntityClientSide(BlockPos localPos) {
		var maybeNullClientContraption = this.clientContraption.getAcquire();

		if (maybeNullClientContraption == null) {
			return null;
		}

		return maybeNullClientContraption.getBlockEntity(localPos);
	}
}
