# R1a - Moving-part rendering on contraptions: hook + saw + drill

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: main (C1a merged). Size: ~400 lines new, 4 edits.

**Goal:** saw blades and drill heads on a moving contraption are drawn and spin like in Create. Today
`ContraptionEntityRenderer` draws only block models, so actors show their static block without the moving part.

**Template:** Create-Fly renders actors on 26.1 with `MovementRenderBehaviour.getRenderState(...)` returning a
`MovementRenderState` that is submitted after the blocks (`ref/fly/client/content/contraptions/render/
ContraptionEntityRenderer.java`, `createActors` at the bottom). Port that shape. Use Create's
`SawRenderer.renderInContraption` / `DrillRenderer.renderInContraption` (`ref/create`) for anything Fly changed in
behaviour. Skip every Flywheel path (`createVisual`, `ActorVisual`, `VisualizationContext`, `VirtualRenderWorld`):
this port has no Flywheel.

**Keep Create's API unchanged.** Fly adds an `attachRender` field to `MovementBehaviour`; don't. Put the render
side in a client-only port package with its own registry keyed by block:

```
com.simibubi.create.content.contraptions.render.actor
  MovementRenderState      (as Fly: transform(...) + submit(PoseStack, SubmitNodeCollector))
  MovementRenderBehaviour  getRenderState(MovementContext ctx, PoseStack.Pose transform, Matrix4f worldMatrix, int light)
                           (drop the Font / camera / renderWorld params unless a renderer needs them)
  AllMovementRenders       IdentityHashMap<Block, MovementRenderBehaviour>; register(Block, b); get(BlockState);
                           registerDefaults() registers saw + drill
content/kinetics/saw/SawMovementRenderBehaviour.java      (client only; package next to SawRenderer)
content/kinetics/drill/DrillMovementRenderBehaviour.java
```

Use the port's `foundation/lib/render/CachedBuffers` + `SuperByteBuffer` and `AllPartialModels.SAW_BLADE_*`,
`DRILL_HEAD` (all exist). Look at how the port's `KineticBlockEntityRenderer` submits a `SuperByteBuffer` and copy
that for `MovementRenderState.submit`.

## Steps (each ends compiling, then checkpoint)

1. **API + registry** (3 files in `port/`), nothing registered yet. apply.py: `copy_tree`.
2. **Renderer hook** in `ContraptionEntityRenderer` (port file, edited via apply.py ops):
   - `State` gets `List<MovementRenderState> actors` (nullable);
   - `extractRenderState`: for each `contraption.getActors()` pair with a non-null context, look up
     `AllMovementRenders.get(context.state)`, call `getRenderState` with the same pose the block entries use and the
     actor's light (port renders per-block world light: reuse that), collect non-null results;
   - `submit`: after the block loop, `actor.submit(poseStack, collector)` for each.
   Prefer one `insert_after` per spot (field, extract call, submit loop) plus a private helper method inserted
   before the class's last `}` (anchor: the last method's signature + `insert_before`). Check the client has
   `MovementContext`s: `Contraption.onEntityCreated` builds them on both sides (line ~979); if
   `context.world` is null on the client, set it as Fly does.
3. **Saw** render behaviour (Fly `SawMovementRenderBehaviour.getRenderState`, minus `createVisual`).
4. **Drill** render behaviour. Register both in `AllMovementRenders.registerDefaults()`.
5. **Wire up** in `CreateClient` (apply.py): `add_import` + call `AllMovementRenders.registerDefaults()` from the
   client setup handler (find the `FMLClientSetupEvent` handler; anchor on an existing line in it). Replace the
   stale comment in `api/behaviour/movement/MovementBehaviour.java`
   (`// port: renderInContraption / createVisual: no moving-part drawing yet ...`) with one pointing at
   `AllMovementRenders`.

## apply.py must end up with

`copy_tree('port')`; ContraptionEntityRenderer inserts (step 2); CreateClient import + call (step 5);
MovementBehaviour comment replace (step 5). Nothing else outside `port/`.

## Owner test

- Saws on a running bearing: blade spins, faces the right way on all 6 facings (horizontal and vertical saws);
  stopped bearing: blade still.
- Drill heads spin while the bearing turns, stop when it stalls.
- Saws still cut, drills still mine (no behaviour change). Static saws/drills unchanged.
- A contraption with ~20 drills: no big FPS drop compared with the same build without drills.
