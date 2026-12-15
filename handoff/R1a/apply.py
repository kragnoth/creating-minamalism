#!/usr/bin/env python3
"""Apply stage R1a to a checkout (docs/handoff/STAGED.md, handoff/R1a/README.md).

    python3 handoff/R1a/apply.py [--check] [--root DIR]
Idempotent: rerunning skips what is already there. Exit 1 on any CONFLICT / FAIL.
"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'tools'))
from stagekit import Stage  # noqa: E402

J = 'src/main/java/com/simibubi/create/'
R = 'src/main/resources/'

s = Stage(__file__)

# --- files this stage supersedes (only the ones its README names)
# (none)

# --- new files: port/ mirrors the repo root
s.copy_tree('port')

# --- edits to existing files, in step order: one small op per change (see README "Edits apply.py makes")
# s.add_import(J + 'CreateClient.java', 'com.simibubi.create.content.contraptions.render.actor.AllMovementRenders')
# s.insert_after(J + 'Create.java', 'AllMovementBehaviours.registerDefaults(); // C1a', '\t\t\tFoo.registerDefaults(); // R1a')

# --- step 2: renderer hook in ContraptionEntityRenderer
CER = J + 'content/contraptions/render/ContraptionEntityRenderer.java'
for fqn in ('org.apache.commons.lang3.tuple.MutablePair',
            'com.simibubi.create.content.contraptions.behaviour.MovementContext',
            'com.simibubi.create.content.contraptions.render.actor.AllMovementRenders',
            'com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour',
            'com.simibubi.create.content.contraptions.render.actor.MovementRenderState'):
    s.add_import(CER, fqn)
s.insert_after(CER, 'public @Nullable List<BlockEntry> blocks;',
               '\t\tpublic @Nullable List<MovementRenderState> actors; // R1a: moving parts of saws, drills, ...')
s.insert_after(CER, 'state.blocks = null;', '\t\tstate.actors = null;')
s.insert_after(CER, 'state.blocks = blocks;',
               '\t\tstate.actors = extractActors(entity, contraption, local.last(), state.localTransform, partialTicks);')
s.insert_before(CER, '@SuppressWarnings("unchecked")', """\t/**
\t * R1a: asks the {@link AllMovementRenders} behaviour of each actor (saw, drill, ...) for what it draws this frame.
\t * Light is read at the actor's current global position, as for the blocks.
\t */
\tprivate @Nullable List<MovementRenderState> extractActors(C entity, Contraption contraption,
\t\tPoseStack.Pose transform, Matrix4f worldMatrix, float partialTicks) {
\t\tList<MovementRenderState> actors = null;
\t\tLevel level = entity.level();
\t\tBlockPos.MutableBlockPos global = new BlockPos.MutableBlockPos();
\t\tfor (MutablePair<StructureBlockInfo, MovementContext> actor : contraption.getActors()) {
\t\t\tMovementContext context = actor.getRight();
\t\t\tif (context == null)
\t\t\t\tcontinue;
\t\t\tif (context.world == null)
\t\t\t\tcontext.world = level;
\t\t\tMovementRenderBehaviour render = AllMovementRenders.get(context.state);
\t\t\tif (render == null)
\t\t\t\tcontinue;
\t\t\tVec3 at = entity.toGlobalVector(Vec3.atCenterOf(context.localPos), partialTicks);
\t\t\tglobal.set(at.x, at.y, at.z);
\t\t\tint light = level.hasChunkAt(global) ? LevelRenderer.getLightCoords(level, global) : 0;
\t\t\tMovementRenderState renderState = render.getRenderState(context, transform, worldMatrix, light);
\t\t\tif (renderState == null)
\t\t\t\tcontinue;
\t\t\tif (actors == null)
\t\t\t\tactors = new ArrayList<>();
\t\t\tactors.add(renderState);
\t\t}
\t\treturn actors;
\t}

""")
s.insert_before(CER, 'super.submit(state, poseStack, collector, camera);', """\t\tif (state.actors != null)
\t\t\tfor (MovementRenderState actor : state.actors)
\t\t\t\tactor.submit(poseStack, collector); // R1a""")

# --- step 5: wire up
CC = J + 'CreateClient.java'
s.add_import(CC, 'com.simibubi.create.content.contraptions.render.actor.AllMovementRenders')
s.insert_after(CC, 'event.enqueueWork(() -> {',  # main thread: the registry is a plain map read by the render thread
               '\t\t\tAllMovementRenders.registerDefaults(); // R1a: saw / drill moving parts on contraptions')
s.replace(J + 'api/behaviour/movement/MovementBehaviour.java',
          '// port: renderInContraption / createVisual: no moving-part drawing yet (the contraption draws block models only)',
          '// port: renderInContraption / createVisual live client-side in content.contraptions.render.actor.AllMovementRenders\n'
          '\t// (a MovementRenderBehaviour per block; saw and drill so far), not on this API.')

# --- step 6: stale comments, docs and changelog (owner asked for these to ride along with the merge)
s.replace(CER,
          ' * Not drawn yet (Create draws them through Flywheel visuals / the virtual render world): block entities on the\n'
          ' * contraption (chests, signs, the moving parts of kinetic blocks and actors such as a saw\'s blade), and faces between\n'
          ' * neighbouring moved blocks are not culled.',
          ' * The moving parts of actors (saw blade, drill head) are drawn after the blocks, through {@link AllMovementRenders}\n'
          ' * (R1a). Not drawn yet (Create draws them through Flywheel visuals / the virtual render world): block entities on\n'
          ' * the contraption (chests, signs, the moving parts of other kinetic blocks and actors), and faces between\n'
          ' * neighbouring moved blocks are not culled.')
s.replace(J + 'content/kinetics/saw/SawRenderer.java',
          'normal items), {@code renderInContraption} (contraptions).',
          'normal items). Drawing on contraptions is {@link SawMovementRenderBehaviour}.')
s.replace(J + 'content/kinetics/drill/DrillRenderer.java',
          ' * Contraption rendering is not ported.',
          ' * On contraptions the head is drawn by {@link DrillMovementRenderBehaviour}.')
OLDC = '// port: renderInContraption / createVisual: no moving-part drawing yet (the contraption draws block models only)'
s.replace(J + 'content/kinetics/saw/SawMovementBehaviour.java', OLDC,
          '// port: the blade is drawn client-side by SawMovementRenderBehaviour (registered in AllMovementRenders)')
s.replace(J + 'content/kinetics/drill/DrillMovementBehaviour.java', OLDC,
          '// port: the head is drawn client-side by DrillMovementRenderBehaviour (registered in AllMovementRenders)')
s.replace('docs/handoff/README.md', '| ~0.4k | C1a | open |', '| ~0.4k | C1a | merged to main (tested in game) |')
s.replace('docs/AGENT_GUIDE.md',
          'landed; C1b (collision, interaction, mounted storage) next.',
          'landed; R1a (saw blade / drill head drawn on contraptions, no Flywheel) merged; C1b (collision, interaction, mounted storage) next.')
s.insert_before('CHANGELOG.md',
                '## Unreleased - Bearing contraptions: contraption core, mechanical + windmill bearing, saw / drill actors (C1a)',
                """## Unreleased - Moving parts of saws and drills on contraptions (R1a)

Compiled and tested in game by the owner (saw blades, drill heads, FPS with a wall of drills). Staged job R1a, merged
with `handoff/R1a/apply.py`.

- **Actor rendering hook:** `ContraptionEntityRenderer` now asks a `MovementRenderBehaviour` per actor block (registry
  `AllMovementRenders`, client only, filled in `CreateClient`'s client setup) for a `MovementRenderState` and submits
  it after the moved blocks. Create's `MovementBehaviour` API is unchanged (Create-Fly's `attachRender` is not used).
- **Saw:** the blade shows its active / inactive model by Create's rule (stalled and horizontal, or moving forward),
  all six facings, vertical saws turned by `axis_along_first`; the shaft half is drawn too (static).
- **Drill:** the head turns with `MovementContext.getAnimationSpeed()` and render time, and stands still when the drill
  trails the motion. As in Create, a drill exactly on the bearing's axis has no motion and does not turn.
- **Differences from Create:** light is read once per actor at its block (not per vertex); render states hold plain
  data and build their cached buffers inside `submit` (the port's `SuperByteBuffer`s are shared and reset on submit).
- **Comments:** the "no moving-part drawing yet" notes on `MovementBehaviour`, `SawMovementBehaviour`,
  `DrillMovementBehaviour`, the `ContraptionEntityRenderer` / `SawRenderer` / `DrillRenderer` javadocs, the C1a row's
  follow-up in `docs/handoff/README.md` and the status line in `docs/AGENT_GUIDE.md` now point at the new classes.
- Still not drawn on contraptions: block entities (chests, signs), other kinetic parts, the deployer arm (R1b).

""")

s.done()
