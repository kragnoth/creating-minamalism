# C1s3 progress

Read `docs/handoff/STAGED.md`, then `README.md`. Update this file and push after every step.

Depends on: C1s1, C1s2 (both merged). Branch: `stage/C1s3`.

## Steps

- [x] 1. API + registry + lever/door/trapdoor behaviours
- [x] 2. Packet + entity branch
- [x] 3. Client raycast + hook

## Next step

None: done. Owner: test and merge.

## Notes for the next agent

- `MovingInteractionBehaviour.interactionBehaviour(...)` returns `java.util.function.Consumer` instead of
  Registrate's `NonNullConsumer` (not on the classpath). Everything else keeps Create's names and signatures.
- `ContraptionHandlerClient` registers itself (`@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)`), so
  README edit 3 (CreateClient) wasn't needed. Train wrenching (`handleSpecialInteractions`) dropped.
- `DoorMovingInteraction`: Create's sliding (train) door branch removed; vanilla doors as in Create.
- Interactors are saved in the contraption NBT under Create's key `Interactors` (list of `{Pos}`) and rebuilt from
  the registry on load, as in Create.

## Finished: apply output, differences from Create, owner test list

Apply on a worktree of `origin/main` `bfa91c5` (C1s2 merged): `# C1s3: 8 added, 11 edited, 0 already there, 0
conflict(s), 0 failure(s)`; second run `0 added, 0 edited, 19 already there`. `./gradlew -q compileJava`: 0 errors.
`modkit check`: clean.

Differences from Create: seats (C1b), train wrenching, sliding doors and contraption controls not ported.

Owner test:
- Chest / barrel on a turning bearing: right-click opens it; take / put items; close; disassemble: changes kept.
  Let it rotate out of reach: menu closes.
- Lever on a contraption flips (stays flipped after disassembly). Wooden door (both halves), wooden trapdoor and
  fence gate toggle, with sound; the contraption redraws.
- Right-click on a non-interactive contraption block: nothing happens, and no block is placed in the world behind it.
- Holding super glue still works as before (glue selection isn't swallowed).
