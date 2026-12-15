# C1s3 - Right-click interaction on moving contraptions (storage, levers, doors)

Protocol: `docs/handoff/STAGED.md`. Depends on: **C1s1, C1s2**. Size: ~600 lines, ~6 edits.

**Goal:** right-clicking a block on a moving contraption works as in Create: chests / barrels open their mounted
inventory (menu stays valid while the contraption turns), levers flip, wooden doors / trapdoors / fence gates
toggle.

## What to port (`ref/create`, Fly in `ref/fly`)

- `api/behaviour/interaction/MovingInteractionBehaviour` (with its `SimpleRegistry` `REGISTRY`) and
  `AllInteractionBehaviours.registerDefaults()` (lever, wooden doors / trapdoors / fence gates only; skip
  contraption controls, seats, train controls: not ported).
- `content/contraptions/behaviour/{SimpleBlockMovingInteraction, LeverMovingInteraction, DoorMovingInteraction,
  TrapdoorMovingInteraction}`.
- `content/contraptions/sync/ContraptionInteractionPacket` (C2S record packet).
- The client raycast in `ContraptionHandlerClient` (right-click on a contraption block -> packet). The port has no
  `ContraptionHandlerClient` yet: port only the interaction part (`rightClickingOnContraptionsGetsHandledLocally`
  and the ray trace it needs; hook it with `InputEvent.InteractionKeyMappingTriggered` like the glue handler in
  `CreateClient` does). Seat / collision parts: no.
- `AbstractContraptionEntity.handlePlayerInteraction`: compare with Create; the port already forwards storage
  clicks to `contraption.storage.handlePlayerStorageInteraction` (line ~162). Add the `MovingInteractionBehaviour`
  branch.

## Edits apply.py makes

1. `AllPackets`: `playToServer(ContraptionInteractionPacket...)` + import.
2. `Create.java`: `AllInteractionBehaviours.registerDefaults()` next to `AllMovementBehaviours.registerDefaults(); // C1a`.
3. `CreateClient.java`: register the client right-click hook (anchor on the existing glue click handler line).
4. `AbstractContraptionEntity.java`: interaction branch (`insert_before` the storage-interaction return line).

## Steps

1. API + registry + the four behaviours + registration (edit 2).
2. Packet + entity branch (edits 1, 4).
3. Client raycast + hook (edit 3).

## Owner test

- Chest on a turning bearing: right-click opens it; take / put items; close; disassemble: changes kept. Walk out of
  range or let it rotate away: menu closes.
- Lever on a contraption flips (and stays flipped after disassembly); wooden door / trapdoor / fence gate toggle.
- Right-clicking non-interactive contraption blocks does nothing (no ghost placement in the world behind).
