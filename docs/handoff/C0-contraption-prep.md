# C0 - Contraption prep: collision, registries API, structure transforms

**Goal:** everything the contraption epic needs that sits outside `content/contraptions/` and stands on its own, so
the core (C1) can start from a port that already has it. Nothing new is placeable; this is plumbing plus the
rotate/mirror hooks on blocks that are already ported.

**Base:** branch off `main` once `fix/ibe-client-tick` and `handoff/M4` are merged (the sequencer and the `brittle`
tag need M4). If they aren't merged yet, branch off `handoff/M4`.

Port (snapshot), all in `scope/C0.txt` (about 1.5k Create lines):

| Create class | Notes |
|---|---|
| `foundation/collision/Matrix3d`, `OrientedBB`, `ContinuousOBBCollider`, `CollisionList` | Pure maths. Keep Create's names and packages |
| `foundation/utility/ServerSpeedProvider` + its packet | Clientbound payload (port style: a record with a static `handle`, registered in `foundation/networking/AllPackets`). Server sends every `tickrateSyncTimer` ticks: add that config key to `AllConfigs` (Create's `CServer.tickrateSyncTimer`, default 20, range 5+). Client side ticks from `CreateClient`. Then restore Create's `movement *= ServerSpeedProvider.get()` in the port's `BeltInventory.tick` (Create line ~117) |
| `api/registry/SimpleRegistry`, `impl/registry/SimpleRegistryImpl`, `impl/registry/TagProviderImpl` | No mixins in the port: `StateHolderAccessor.getOwner()` becomes `state instanceof BlockState b ? b.getBlock() : state instanceof FluidState f ? f.getType() : throw`. Tag invalidation already uses NeoForge's `TagsUpdatedEvent`, as in Create |
| `api/contraption/transformable/TransformableBlock`, `TransformableBlockEntity`, `MovedBlockTransformerRegistries` | As in Create (registries on `SimpleRegistry`) |
| `content/contraptions/StructureTransform` | Create's package (the core lands next to it). Already has a `StreamCodec` |
| `foundation/block/WrenchableDirectionalBlock`, `foundation/block/IHaveBigOutline`, `foundation/blockEntity/behaviour/scrollValue/BulkScrollValueBehaviour` | Small. `IHaveBigOutline`: drop the javadoc links to sliding door / track |
| `AllTags` (new, `com.simibubi.create`) | Only the block tags the contraption code reads: `BRITTLE`, `NON_MOVABLE`, `MOVABLE_EMPTY_COLLIDER` (Create's `AllTags.AllBlockTags` enum shape, so core code ports unchanged). Leave the port's existing ad-hoc `TagKey`s alone |

**Retrofit (group 2, the part that doesn't need the core):** add Create's `TransformableBlock` /
`TransformableBlockEntity` methods (`transform(state, StructureTransform)`) back to the ported classes that have
them in Create. Each file's javadoc says "contraption transform not ported"; replace that note.
`DirectionalAxisKineticBlock`, `EncasedCogwheelBlock`, `ChainDriveBlock`, `BeltBlock`, `FluidPipeBlock`,
`FluidPipeBlockEntity`, `EncasedPipeBlock`, `ArmBlockEntity`, `SequencedGearshiftBlock`. Copy the method bodies
from Create (`$M refdiff <file>` shows them); they are short.

**Not in C0 (they need the contraption core):** `BlockMovementChecks` + impl (an `instanceof` switch over contraption
blocks), `MovementBehaviour` / `MovementContext`, mounted item / fluid storage (vault, tanks), the deployer / saw
movement behaviours, the "virtual" (ponder) paths in pump / tank / drain, `VirtualRenderWorld`, entity types,
`AllContraptionTypes`, `AllKeys`, the mixin accessors the core uses (add an access transformer then), Outliner
drawing beyond boxes. These go to C1 (the contraption core, next to plan) and
[C2](C2-contraption-hooks.md) (hooks on ported blocks).

**Workflow** (from the M3 / M4 trials): `$M draft <Class>` -> `$M port` on top -> `python3 tools/port_imports.py
<dir>` -> `$M xform --inplace <files>` -> `$M tidy-imports <files>` (task files only, not shared registries).
javac: `$M oldcp . --out /tmp/port_cp.txt` once, then `$M errcount src/main/java --cp @/tmp/port_cp.txt` (keep 0).

Staged `handoff/C0`: block tags `brittle`, `non_movable`, `movable_empty_collider` (unported ids are written
`"required": false`, so the tags load now and fill in as blocks are ported).

**Checks:** `$M check` clean, javac 0 errors. No README rows (nothing placeable); CHANGELOG entry.

**Owner test (light, it's plumbing):** game loads; belts still move items at normal speed (ServerSpeedProvider);
`/reload` works with the new tags; wrench-rotating the retrofitted blocks behaves as before.
