# C2 - Contraption hooks for already-ported blocks

**Goal:** blocks that are already in the port behave on contraptions as in Create: machines keep working while
moving, and storage moves with its contents. This is the part of the "go back into ported blocks" list that needs
the contraption core.

**Depends on:** C0 (done) and C1, the contraption core (`Contraption`, `AbstractContraptionEntity`, `MovementContext`,
`MovementBehaviour` + `MovingInteractionBehaviour` APIs, mounted storage API + `AllMountedStorageTypes`,
`BlockMovementChecks`, contraption rendering). **Do not start before C1 is merged.** C1 is split into C1a (core, bearings) and C1b (collision, interaction); C2 needs both; it is the
next planning step. Don't port any of its classes here.

Port (snapshot). Each Create class sits next to its ported block. Register the behaviours the way C1 does
(`MovementBehaviour.REGISTRY` / `AllMovementBehaviours`, `AllMountedStorageTypes`):

| Block (ported) | Create classes | Lines |
|---|---|---|
| Mechanical saw | `content/kinetics/saw/SawMovementBehaviour` on `content/kinetics/base/BlockBreakingMovementBehaviour` (shared with the drill, port it here) | 123 + 253 |
| Deployer | `content/kinetics/deployer/DeployerMovementBehaviour` (+ the contraption branches the port's `DeployerHandler` notes as not ported) | 314 |
| Funnel | `content/logistics/funnel/FunnelMovementBehaviour` | 125 |
| Basin | `content/processing/basin/BasinMovementBehaviour` | 59 |
| Blaze burner | `content/processing/burner/BlazeBurnerMovementBehaviour` (conductor hat / train parts: drop) | 131 |
| Fluid tank | `content/fluids/tank/FluidTankMovementBehavior`, `tank/storage/FluidTankMountedStorage(Type)` (creative tank: skip, not ported) | 24 + ~150 |
| Item vault | `content/logistics/vault/ItemVaultMountedStorage(Type)` | ~120 |
| Depot | `content/logistics/depot/storage/DepotMountedStorage(Type)`, `MountedDepotInteractionBehaviour` | ~150 |
| Wrench | the minecart contraption insta-kill noted in `WrenchItem` | small |

Not here: toolbox, creative crate / creative tank storages (blocks not ported); train-only behaviours; contraption
controls. The `brittle` / `non_movable` tags came with C0.

**Workflow:** as C0 (`draft` -> `port` -> `port_imports` -> `xform` -> `tidy-imports`; `errcount` stays 0). Renderers
for moving actors use C1's contraption render path, not Flywheel `ActorVisual`s.

**Checks:** `$M check` clean, javac 0 errors, CHANGELOG entry, README notes on the affected rows.

**Owner test:** on a bearing / piston contraption: the saw cuts and the deployer places / uses while moving; a funnel
picks up and drops items; a basin keeps its contents; the blaze burner stays lit; a vault, tank and depot keep their
contents after assembly and disassembly, and the vault's items are usable from a portable storage interface (if C1
brought one).
