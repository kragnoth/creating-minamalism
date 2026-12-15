# C1s2 - Mounted storage manager: storage moves with contraptions, actors fill it

Protocol: `docs/handoff/STAGED.md`. Depends on: **C1s1**. Size: ~550 lines, ~8 edits.

**Goal:** Create's `MountedStorageManager` replaces the C1a stub. Chests / barrels / shulkers on a contraption are
mounted (their inventory lives in the contraption while it moves), synced to clients, written back on
disassembly; saws and drills put their drops into the contraption's storage first and drop only the rest.

## What to port

- `content/contraptions/MountedStorageManager.java` (Create, 496 lines; Fly's 26.1 version in `ref/fly`).
  Keep every public method Create has, same names and erased signatures (`getAllItemStorages()`,
  `getAllItems()`, `getMountedItems()`, `getFuelItems()`, `getFluids()`, `attachExternal`, `handleSync`, ...):
  addons mixin into these.
- `content/contraptions/MountedStorageSyncPacket.java` (S2C record packet like the port's other contraption
  packets).

## Edits apply.py makes

1. **Before** `copy_tree`: `s.delete(J + 'content/contraptions/MountedStorageManager.java',
   expect_contains='Pass-through stand-in')` (in the template), then the full class comes from `port/`.
2. `foundation/networking/AllPackets.java`: `registrar.playToClient(MountedStorageSyncPacket.TYPE, ...)` next to
   the other contraption packets + import.
3. `Contraption.java`: compare the manager calls with `ref/create/.../Contraption.java` (`grep -n storage`).
   The port already calls `initialize / addBlock / read / write / unmount`; add what's missing (e.g. the
   client-side read of synced storage, `storage.handleSync` path, any call in `stop` / `onEntityTick`). One
   `insert_after` per missing call.
4. `AbstractContraptionEntity.java`: server tick calls `contraption.getStorage().tick(this)` if the port doesn't
   (check first).
5. `api/behaviour/movement/MovementBehaviour.java`, `collectOrDropItem`: restore Create's body (insert into
   `context.contraption.getStorage().getAllItems()` when the config allows, drop the remainder). `replace` the
   port comment block starting `// Port: no mounted storage yet` together with the line after it.
6. `infrastructure/config/AllConfigs.java`: Create's `kinetics.moveItemsToStorage` (default true) the way C1a added
   `maxBlocksMoved` (`grep -n maxBlocksMoved`): the define + getter, each an `insert_after`.
7. Lang keys, if the manager or packet uses any (`grep -n translate` in ref): `merge_json` / staged lang file.

## Steps

1. Manager class compiling against the C1s1 API (edit 1), nothing else wired.
2. Sync packet + registration (edit 2) + Contraption / entity calls (edits 3-4).
3. Actors collect into storage (edits 5-6).

## Owner test

- Chest, barrel and shulker on a bearing: assemble, turn, disassemble: contents identical. Save + reload while
  turning: contents identical, nothing duplicated.
- Saw contraption with a chest: logs go into the chest; chest full: the rest drops. Same for a drill.
- Config `moveItemsToStorage = false`: everything drops as before.
- With Sophisticated Storage installed: disassembly fine, and a Sophisticated chest on a contraption keeps its
  contents (Sophisticated's own mounted storage hooks now have something to call).
