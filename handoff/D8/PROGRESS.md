# D8 progress

Read `docs/handoff/STAGED.md`, then `README.md`. Update this file and push after every step.

Depends on: -. Branch: `stage/D8`.

## Steps

- [x] 1. Doors + trapdoors (blocks, block entity, renderer for the slide animation)
- [ ] 2. SlidingDoorMovementBehaviour for contraptions (doors open at stations: leave the train hook as a TODO)

## Next step

2: finish `wip/SlidingDoorMovementBehaviour.java` (modkit draft, not in `port/` yet because it imports trains / elevator
classes the port lacks: `Carriage`, `CarriageContraptionEntity`, `GlobalStation`, `ElevatorContraption`, `ElevatorColumn`).
Keep the plain contraption path (doors open / close while a contraption passes, `DoorBlock` / `SlidingDoorBlock` state
changes via `context.contraption` blocks); leave the train-station and elevator branches as TODO comments (README step 2).
Move it to `port/.../slidingDoor/`, then add to `apply.py`: `MovementBehaviour.REGISTRY.register(<door>.get(), new
SlidingDoorMovementBehaviour())` for the five doors, inserted after the `FLUID_TANK` line in `AllMovementBehaviours`
(same style as C2*), and the `CONTRAPTION_CONTROLLED` item tag for the doors if the staged tags lack it.

## Notes for the next agent

- Checks: the sandbox can't run gradle (no network, java 21 only), so `compileJava` was NOT run; only `apply.py` (0
  conflicts, second run all "already there") and `modkit check` (no D8 findings; the existing `UNKNOWN_ID` errors for
  `copper_shingle*` / `copper_tile*` recipes come from D6 building ids at runtime) were. The owner's `compileJava` is the first
  real compile: most likely spots are `SlidingDoorBlock` (26.1.2 `updateShape` / `neighborChanged(.., Orientation, ..)`
  overrides) and `SlidingDoorRenderer` (`BlockEntityRenderer.super.extractRenderState`).
- Registrations live in `SlidingDoorBlocks` (like D5's `WindowPaletteBlocks`); folding-door partials in
  `SlidingDoorPartials` (andesite and copper fold; brass / train / glass slide). `fold_left/right` models were not staged;
  copied from the Create snapshot into `port/`.
- `DoorControl.createWidget` (train station scroll input, client GUI) was dropped: it belongs to T3 (stations).
- `TrainTrapdoorBlock`: the deprecated one-arg constructor was dropped. `TrapdoorCTBehaviour` uses `WindowSpriteShifts.FRAMED_GLASS`.
- Doors are in the staged `wooden_doors` tag, so the existing `DoorMovingInteraction` provider covers them; the two
  trapdoors get `TrapdoorMovingInteraction` through `AllInteractionBehaviours` (edit in apply.py).
- Edits apply.py makes (step 1): `Create` (init call), `AllCreativeModeTabs`, `AllBlockEntityTypes` (SLIDING_DOOR),
  `CreateClient` (renderer), `AllCTBehaviours` (framed glass trapdoor), `AllInteractionBehaviours`.
- Doors copy `Blocks.IRON_DOOR` (strength 3 / 6, requires tool, no occlusion); trapdoors copy `Blocks.GOLD_BLOCK`
  (Create's `softMetal`), framed glass adds `noOcclusion`.

## Finished: apply output, differences from Create, owner test list

(fill in at the end)
