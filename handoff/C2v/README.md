# C2v - Item vault as contraption storage

Protocol: `docs/handoff/STAGED.md`. Depends on: **C1s1, C1s2**. Size: ~200 lines, ~3 edits. Replaces the vault
row of `docs/handoff/C2-contraption-hooks.md`.

**Goal:** an item vault on a contraption is mounted storage: actors fill it, its contents survive assembly /
disassembly, and (with C1s3) it opens when right-clicked if Create allows that (check `ItemVaultMountedStorage`).

## What to port

- `content/logistics/vault/ItemVaultMountedStorage(Type)` (Create; Fly's 26.1 versions in `ref/fly`). The port's
  vault keeps a `ResourceHandler<ItemResource>` per block (`ItemVaultBlockEntity` class doc): read and write its
  contents through that; if C1s1 added an `IItemHandler` <-> `ResourceHandler` adapter in `foundation/`, use it.

## Edits apply.py makes

1. `AllMountedStorageTypes`: `VAULT` type (Create name `vault`, so the staged `fuel_blacklist` tag
   `create:vault` resolves) + its block mapping for `AllBlocks.ITEM_VAULT`.
2. Any accessor the storage needs on `ItemVaultBlockEntity` (`insert_before` its last method), only if missing.
3. Resource already staged in `port/`: `data/create/tags/create/mounted_item_storage_type/fuel_blacklist.json`.

## Steps

1. Storage + type compiling and registered (edits 1-2).

## Owner test

- Multi-block vault on a bearing with items: assemble / turn / disassemble: contents identical (each vault block).
- Saw contraption with a vault: logs go into the vault.
- Save + reload mid-turn: contents kept.
