# C2d - Deployers working on contraptions

Protocol: `docs/handoff/STAGED.md`. Depends on: **C1s2** (storage to take items from); **R1b** for the arm to
animate (not required to compile). Size: ~350 lines, ~4 edits. Replaces the deployer row of
`docs/handoff/C2-contraption-hooks.md`.

**Goal:** a deployer on a moving contraption acts on the blocks it passes, as in Create: with a filter it takes
matching items from the contraption's storage and uses / places them; without one it punches / uses empty-handed;
what it picks up goes back into storage.

## What to port

- `content/kinetics/deployer/DeployerMovementBehaviour.java` (Create 314 lines; Fly's 26.1 version in `ref/fly`).
  Keep Create's `context.data` keys (R1b's renderer reads them).
- The contraption branches in the port's `DeployerFakePlayer` / `DeployerHandler` marked as not ported
  (`grep -n -i "contraption\|not ported" ` in those files; compare with `ref/create`). Edit them with apply.py ops,
  don't copy the files.

## Edits apply.py makes

1. `AllMovementBehaviours.registerDefaults()`: main already registers a do-nothing placeholder for the deployer
   (so R1b's arm renders). `replace` the line
   `MovementBehaviour.REGISTRY.register(AllBlocks.DEPLOYER.get(), new MovementBehaviour() {});` with the
   `new DeployerMovementBehaviour()` registration (and the two `// R1b placeholder` comment lines above it with one
   `// C2d` comment) + import.
2. `DeployerFakePlayer` / `DeployerHandler`: the contraption branches, one op each.

## Steps

1. `DeployerMovementBehaviour` compiling, registered (edit 1), with item supply from
   `context.contraption.getStorage()`.
2. Fake-player / handler branches (edit 2).

## Owner test

- Deployer with a sapling filter and saplings in a chest on a turning bearing: plants saplings on grass it sweeps
  past; chest count goes down.
- Empty filter: punches (breaks grass, hits mobs) / uses blocks it passes (buttons, levers in the world).
- Items it collects (e.g. sheared wool) go into the contraption's chest.
- With R1b merged: arm extends and retracts at each action, hand pose matches mode.
- Stationary deployers unchanged.
