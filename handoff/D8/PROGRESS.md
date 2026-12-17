# D8 progress

Read `docs/handoff/STAGED.md`, then `README.md`. Update this file and push after every step.

Depends on: -. Branch: `stage/D8`.

## Steps

- [x] 1. Doors + trapdoors (blocks, block entity, renderer for the slide animation)
- [x] 2. SlidingDoorMovementBehaviour for contraptions (doors open at stations: leave the train hook as a TODO)

## Next step

D8 is complete (both README steps). Remaining for the owner: run `./gradlew compileJava` once (never run in the sandbox), then
merge and remove `handoff/D8/`. Follow-ups that belong to other jobs, not D8:

- Elevators (C5) and trains (T-jobs): implement `SlidingDoorMovementBehaviour.findDoorControl` (elevator column contact
  at the target floor; train station block entity's `DoorControlBehaviour`), restore the `ElevatorContraption.arrived`
  clause in `shouldOpen`, and attach `DoorControlBehaviour` to the contact / station block entities. Until then doors on
  contraptions only follow the open state set by an in-world neighbour and never open by themselves.
- `DoorControl.createWidget` (station screen scroll input) goes with the station UI (T3).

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
- Edits apply.py makes (steps 1 + 2; also `mod_version` 6.10.0 -> 6.11.0 in `gradle.properties`): `Create` (init call), `AllCreativeModeTabs`, `AllBlockEntityTypes` (SLIDING_DOOR),
  `CreateClient` (renderer), `AllCTBehaviours` (framed glass trapdoor), `AllInteractionBehaviours`, `AllMovementBehaviours` (the five doors).
- Doors copy `Blocks.IRON_DOOR` (strength 3 / 6, requires tool, no occlusion); trapdoors copy `Blocks.GOLD_BLOCK`
  (Create's `softMetal`), framed glass adds `noOcclusion`.

## Finished: apply output, differences from Create, owner test list

(fill in at the end)
