# R1b - Deployer arm on contraptions (rendering)

Protocol: `docs/handoff/STAGED.md`. Depends on: **R1a** (merged to main in `1afe91e`, so a worktree from `origin/main` already has it). Size: ~130 lines, 1 edit.

**Goal:** a deployer on a moving contraption draws its pole and hand (hand pose from its mode), and extends /
retracts when the deployer acts. Until C2d (deployer behaviour on contraptions) merges, the deployer never acts, so
the arm stays retracted: that's expected, but the pole and hand must be visible.

**Template:** `ref/fly/client/content/kinetics/deployer/DeployerMovementRenderBehaviour.java` (26.1 shape) and
`ref/create/content/kinetics/deployer/DeployerRenderer.java` (`renderInContraption`, `getHandPose`). The port's
`DeployerRenderer` already exists; reuse its hand-pose helper if it has one, otherwise add a `public static
getHandPose(Mode)` by apply.py `insert_before` (don't copy the file).

The mode comes from `context.blockEntityData` ("Mode", `DeployerBlockEntity.Mode`); the extension from
`context.data` keys that C2d's `DeployerMovementBehaviour` writes (read Create's `renderInContraption` for which
keys and fall back to retracted when they're absent). Use the same key names as Create so C2d needs no render change.

## Steps

1. `content/kinetics/deployer/DeployerMovementRenderBehaviour.java` (client) in `port/`, using R1a's
   `MovementRenderBehaviour` / `MovementRenderState`, `AllPartialModels.DEPLOYER_POLE` / `DEPLOYER_HAND_*`.
2. apply.py: register it in `content/contraptions/render/actor/AllMovementRenders.java` `registerDefaults()`:
   `add_import` + `insert_after` the line
   `register(AllBlocks.MECHANICAL_DRILL.get(), new DrillMovementRenderBehaviour());` (exact text on main). Plus the `getHandPose` insert if needed.

## Owner test

- Deployer on a running bearing: pole and hand visible, hand pose matches its mode (punch vs use), turns with the
  contraption. Arm retracted (C2d not merged yet).
- Saw / drill rendering from R1a unchanged.
