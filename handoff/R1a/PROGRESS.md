# R1a progress

Read `docs/handoff/STAGED.md`, then `README.md`. Update this file and push after every step.

Depends on: main. Branch: `stage/R1a`.

## Steps

- [x] 1. API + registry (3 files)
- [x] 2. Renderer hook in ContraptionEntityRenderer
- [x] 3. Saw render behaviour
- [x] 4. Drill render behaviour + registerDefaults
- [x] 5. Wire up in CreateClient + MovementBehaviour comment

## Next step

None: R1a is complete. Owner: test and merge (docs/handoff/STAGED.md). R1b builds on this (`AllMovementRenders.register(Block, behaviour)`).

## Notes for the next agent

- **Build check limits (sandbox):** `./gradlew` cannot run here (wrapper download blocked, JDK 21). Each step is checked
  with `apply.py` x2 (0 conflict/0 failure, second run all "already there") plus `modkit check` in `/tmp/wt-R1a`
  (imports 0, sig 0). Owner's real `compileJava` is the first true compile: flag anything odd there.
- **Step 1 design (files in `port/.../contraptions/render/actor/`):**
  `MovementRenderBehaviour.getRenderState(MovementContext, PoseStack.Pose transform, Matrix4f worldMatrix, int light)`;
  `MovementRenderState.submit(PoseStack, SubmitNodeCollector)` plus Fly's default `transform(matrices, pose, pos)`;
  `AllMovementRenders` = `IdentityHashMap<Block,...>`, `register(Block, b)`, `get(BlockState)`, empty `registerDefaults()`
  (steps 3/4 add the saw + drill lines; it is a port/ file, edit it directly, not via apply.py).
- **Trap: the port's `SuperByteBuffer` is a shared cached instance that `reset()`s after every submit.** Unlike Fly, a
  render state must NOT hold a buffer from extract to submit. Hold plain data (partial, facing, angles, light) and build
  `CachedBuffers.partial(...).transform(pose).translate(pos)....light(light).submit(poseStack, collector)` inside `submit`.
  The `transform` Pose passed to `getRenderState` is `local.last()` of a PoseStack created fresh per entity per frame and never mutated afterwards, so states may keep it until submit.
- **Hook plan for step 2:** pass `transform` = `new PoseStack.Pose` built from `state.localTransform` (Fly shape), and call
  `actor.submit(poseStack, collector)` with the entity pose, NOT inside the blocks' `pushPose/mulPose(localTransform)`,
  because behaviours apply `transform` themselves. `light`: per-actor `LevelRenderer.getLightCoords(level, global)` at the
  actor's global block position, same way the block loop does it. Skip `contraption.isHiddenInPortal` if the port has no such method.
- Port's `MovementContext` has `state, localPos, rotation, relativeMotion, contraption, world, getAnimationSpeed()`.

## Finished: apply output, differences from Create, owner test list

**Final apply output** (fresh `git worktree` of origin/main at 04f3f65, `git clean -fd` first; run twice):

```
# R1a: 5 added, 21 edited, 0 already there, 0 conflict(s), 0 failure(s)
# R1a: 0 added, 0 edited, 26 already there, 0 conflict(s), 0 failure(s)
```

`modkit check` in that worktree: imports 0, sig 0, holders 0, wiring 0. **`./gradlew compileJava` was NOT run**: the
sandbox cannot download the Gradle wrapper (host not on the allowlist) and has JDK 21 only. The owner's first build is
the first real compile of this job. Likeliest spots if it fails: the `record ... implements MovementRenderState` classes in
the saw/drill behaviours, and `extractActors` (generic `C`) in `ContraptionEntityRenderer`.
(Trap met: `git reset --hard` leaves untracked files from earlier applies in the worktree and makes apply.py report a
bogus CONFLICT; use `git clean -fd` as well.)

**Owner test result:** tested in game, saw blades and drill heads render, FPS fine with a wall of drills; a drill exactly on the bearing axis does not turn (no motion, same as Create).

**Step 6 (owner request, in apply.py):** stale comments and docs updated: `SawMovementBehaviour` / `DrillMovementBehaviour` / `MovementBehaviour` notes, `ContraptionEntityRenderer` / `SawRenderer` / `DrillRenderer` javadocs, `docs/handoff/README.md` R1a row, `docs/AGENT_GUIDE.md` status line, new top entry in `CHANGELOG.md`.

**What apply.py does:** copies 5 new files (`render/actor/{MovementRenderState,MovementRenderBehaviour,AllMovementRenders}`,
`kinetics/saw/SawMovementRenderBehaviour`, `kinetics/drill/DrillMovementRenderBehaviour`); edits
`ContraptionEntityRenderer` (5 imports, `State.actors`, `actors = null`, `extractActors` call + helper, submit loop),
`CreateClient` (import + `AllMovementRenders.registerDefaults()` inside the `onClientSetup` `enqueueWork`), and
replaces the stale comment in `MovementBehaviour`. Nothing else outside `port/`.

**Differences from Create / Create-Fly:**
- Create's `MovementBehaviour` API is unchanged (Fly's `attachRender` field is not added); render behaviours live in
  `AllMovementRenders`, keyed by block.
- `getRenderState(context, transform, worldMatrix, light)`: no camera / font / render world. `light` is the world light at the
  actor's current global block position (same as the blocks), not per-vertex `useLevelLight`, so a saw/drill on a long
  contraption is lit uniformly per actor.
- States hold plain data and build their `SuperByteBuffer`s inside `submit` (the port's cached buffers are shared and
  reset on every submit).
- Saw blade: active/inactive only (Create's `renderInContraption` has no reversed case; the static saw's REVERSED partial is unused here).
  Saw shaft is drawn (static, rotation offset only) as Fly does without Flywheel.
- `contraption.isHiddenInPortal` does not exist in the port: skipped.

**Owner test list:**
- Saws on a running bearing: blade active (texture scrolling) while the saw moves forward; inactive when stopped. Check
  all 6 facings, horizontal and vertical saws (vertical: both axis-along-first values), and that the shaft is present and straight.
- Drill heads spin while the bearing turns, spin when the contraption is stalled or the drill's face leads the motion, stand still when the drill trails (Create's rule).
- Saws still cut, drills still mine (no behaviour change). Static saws/drills unchanged.
- ~20 drills on one contraption: no big FPS drop against the same build without drills.


- Step 2 done: 5 imports + 4 inserts on ContraptionEntityRenderer (field, `actors = null`, extract call, helper `extractActors`, submit loop). Actors are submitted with the entity pose after the block loop (outside the blocks' pushPose/mulPose). Client contexts exist: `Contraption.readNBT` builds them with a world, client `tickActors` keeps `motion`/`relativeMotion` current. `isHiddenInPortal` does not exist in the port, so it is skipped.
- Step 3 done: `SawMovementRenderBehaviour` (record `SawState` builds blade + static shaft inside `submit`). Blade = active/inactive partial only (Create has no REVERSED case in `renderInContraption`); vertical saws get `rotateZ(90deg)` in the oriented frame (Create/Fly order: center, rotY, rotX, rotZ, uncenter). Not yet registered (step 4).
- Step 4 done: `DrillMovementRenderBehaviour` (record `DrillState`; angle from `AnimationTickHolder.getRenderTime()/20 * speed`, same speed rule as Create) and `AllMovementRenders.registerDefaults()` now registers `AllBlocks.MECHANICAL_SAW` / `MECHANICAL_DRILL` (`.get()`; fine in client setup). Nothing calls `registerDefaults()` yet: that is step 5.
