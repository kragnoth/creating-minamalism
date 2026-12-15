# C1a - Bearing contraptions (the contraption core, bearings only)

**Goal:** a mechanical bearing (and windmill bearing) turns a glued / chassis-built structure as a rotating
contraption entity, puts it back as blocks when stopped, and saws / drills on it cut and mine while turning. That is a
rotating tree farm. Pistons, pulleys, gantries, minecart contraptions, elevators, trains, seats, mounted storage and
collision (players standing on it) are **not** in C1a; C1b and later.

**Base:** `main` (C0 and C1p merged: `StructureTransform`, `BlockMovementChecks`, `ContraptionMovementSetting`,
`AllTags`, `SimpleRegistry`, chassis, super glue, sails, `SuperGlueEntity` are already ported).

`scope/C1a.txt` is the full `modkit scope` (86 classes); most of it is trains / pistons / seats the core references
and C1a cuts out. Port (snapshot), about 4k Create lines after the cuts:

| Create class | Notes |
|---|---|
| `api/contraption/ContraptionType`, `AllContraptionTypes` | Register only `BEARING` (registry on `CreateBuiltInRegistries` like `ITEM_ATTRIBUTE_TYPE`) |
| `content/contraptions/Contraption` | Keep: `searchMovedStructure`, `addBlocksToWorld`, `removeBlocksFromWorld`, glue / chassis / sticky handling, `StructureTransform` use, `writeNBT` / `readNBT` (port to `ValueInput` / `ValueOutput` or keep `CompoundTag` in the entity's own save, as Create does), actors list, `getBoundsFront`. Cut with a one-line comment each: mounted storage (`MountedStorageManager`: pass-through, drops go to the world), seats / passengers, copycats, schematic requirements, pulley / piston / gantry / elevator branches, `CreativeCrate`, train / bogey bits, `ContraptionSyncLimiting` (send full data) |
| `AbstractContraptionEntity` | Keep: the contraption, tick (actors), sync (`IEntityWithComplexSpawn` spawn data = the contraption NBT), disassembly, `toGlobalVector` / `toLocalVector`, `getContraptionRotationState`. Cut: seats / passengers, `MovingInteractionBehaviour`, collision, train / carriage code, `ContraptionColliderLockPacket` |
| `ControlledContraptionEntity`, `IControlContraption`, `AssemblyException`, `ContraptionHandler` (+ the tick hook) | Entity type in `AllEntityTypes` with Create's settings. `ContraptionHandlerClient`: only what drawing needs; interaction goes to C1b |
| `bearing/BearingBlock`, `MechanicalBearingBlock(+Entity)`, `WindmillBearingBlock(+Entity)`, `BearingContraption`, `IBearingBlockEntity`, `BearingRenderer` | Replace the placeholder `WindmillBearingBlockEntity` (keep its `RotationDirection` enum where it is; M1's steam engine uses it). Windmill speed from `windmill_sails` (tag already there). Restore the bearing cases in `BlockMovementChecksImpl` and `SuperGlueEntity.isSideSticky` (see their class docs) |
| `api/behaviour/movement/MovementBehaviour`, `behaviour/MovementContext`, `kinetics/base/BlockBreakingMovementBehaviour`, `SawMovementBehaviour`, `DrillMovementBehaviour` | Registry like Create (`MovementBehaviour.REGISTRY`, a `SimpleRegistry`); register saw and drill. Saw on a contraption: `TreeCutter` already ported (M2). `ActorVisual` / Flywheel visuals: none, the static draw below covers actors |
| Rendering: `render/ContraptionEntityRenderer`, `ClientContraption` (structure part only), `ContraptionMatrices` | **No Flywheel.** Use Create-Fly's non-visualization path as the template: `$M fly ContraptionEntityRenderer --show` (it bakes the structure into per-render-type layers with `ModelRenderHelper` and submits them each frame through `SubmitNodeCollector`). The port's equivalent of Fly's model baking: `foundation/render` (SuperByteBuffer / CachedBuffers) and `BlockModelLighter`. Block entities on contraptions (`VirtualRenderWorld`) are not drawn in C1a: note it |
| Packets | `ContraptionStallPacket`, `ContraptionDisassemblyPacket`, `ContraptionRelocationPacket`, `ContraptionBlockChangedPacket` as port-style records in `AllPackets` (only the ones the kept code sends) |
| `AllKeys` | Not needed: use `Minecraft.getInstance().hasControlDown()` etc. as C1p did |

**Assets:** `$M port-assets mechanical_bearing windmill_bearing --loot`, `$M port-data --kinds recipe --glob
"*bearing*" --copy --convert`, lang via `$M lang --copy`. Bearing partials (`bearing_top`, `bearing_top_wooden`) in
`AllPartialModels`.

**Workflow:** as C0 (`$M port` -> `tools/port_imports.py` -> `$M xform --inplace` -> `$M tidy-imports`).
Compile check: `$M errcount src/main/java --cp @/tmp/port_cp.txt` (one line per file; never dump raw Gradle
output). `$M register mechanical_bearing windmill_bearing --apply --tag C1a` for the wiring.

**If it is too big for one window:** stop after the server half (types, `Contraption`, entities, bearings, packets,
actors; contraption invisible but assembles / turns / disassembles correctly) and hand the rendering to a C1a-2
note in the CHANGELOG "Open questions".

**Checks:** `$M check` clean, javac 0 errors, `$M selftest` if modkit changed. CHANGELOG entry, README rows
(mechanical bearing, windmill bearing; chassis / glue / sails rows lose "nothing moves yet").

**Owner test:**
1. Bearing + glued blocks + redstone-free rotation input: the structure turns at the bearing's speed, sides drawn
   correctly at every angle, lighting sane.
2. Stop the input: it snaps to the nearest 90 degrees and puts the blocks back (same states, rotated; chests keep
   items; glue comes back).
3. Chassis-built and glue-built structures pick up the same blocks Create does (sticky sides, range, brittle blocks
   like torches attached).
4. Saws on the arm fell trees it sweeps through (whole tree, drops in the world); drills mine stone.
5. Windmill bearing with 8+ sails generates stress; more sails, more capacity.
6. Save and reload while turning: it comes back turning (or reassembles cleanly); no duplicated or lost blocks.
7. Breaking the bearing while turning disassembles first.
