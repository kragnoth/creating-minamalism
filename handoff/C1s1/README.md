# C1s1 - Mounted storage API, registries and built-in types

Protocol: `docs/handoff/STAGED.md`. Depends on: main. Size: ~900 lines new (mostly near-copies), ~6 edits.
Next jobs build on this: C1s2 (manager), C1s3 (interaction), C2v (vault).

**Goal:** Create's contraption storage API exists in the port under Create's names
(`com.simibubi.create.api.contraption.storage.**`), with its two registries and the simple / chest / fallback
storage types. Nothing uses it yet (C1s2 does), so the in-game result is only "loads cleanly".

## What to port (`ref/create`, Fly's 26.1 versions in `ref/fly/main` for comparison)

- `api/contraption/storage/` all of it: `SyncedMountedStorage`, `item/` (`MountedItemStorage`, `...Type`,
  `...Wrapper`, `WrapperMountedItemStorage`, `simple/`, `chest/`, `menu/`), `fluid/` (same four).
- `impl/contraption/storage/FallbackMountedStorage(Type)`.
- `AllMountedStorageTypes`: only `SIMPLE`, `CHEST`, `FALLBACK` (and the fluid fallback if Create has one).
  Skip toolbox, creative crate / tank, depot, dispenser, vault, fluid tank (blocks not ported or later jobs:
  vault is C2v, depot / tank are C2). Create uses Registrate (`REGISTRATE.mountedItemStorage(...)`): use
  `DeferredRegister` on the new registry instead, like `AllContraptionTypes` does.

**Item / fluid handler API (decided):** keep Create's shape, `MountedItemStorage implements
IItemHandlerModifiable` (legacy `net.neoforged.neoforge.items`, still in 26.1.2; the placeholder already compiles
against it). Addons built against Create's API (Sophisticated Core's contraption mixin) subclass it, so it must stay
Create-shaped. Where port code needs NeoForge's transfer API (`ResourceHandler<ItemResource>`, used by the vault
and funnels), add a small adapter in `foundation/` rather than changing the API. Same for fluids (`IFluidHandler`
legacy shape if it still exists in 26.1.2, else follow what the port's fluid tank uses; note the choice in
PROGRESS.md).

## Edits apply.py makes (anchors are current main)

1. **Before** `copy_tree`: `s.delete(J + 'api/contraption/storage/item/MountedItemStorage.java',
   expect_contains='Placeholder for Create')` (the placeholder this job replaces; already in the template).
2. `api/registry/CreateRegistries.java`: two keys after the `CONTRAPTION_TYPE` key line
   (`MOUNTED_ITEM_STORAGE_TYPE = key("mounted_item_storage_type")`, `MOUNTED_FLUID_STORAGE_TYPE = ...`).
3. `api/registry/CreateBuiltInRegistries.java`: two `RegistryBuilder(...).sync(true).create()` fields after the
   `CONTRAPTION_TYPE` field, and two `event.register(...)` after `event.register(CONTRAPTION_TYPE);`.
4. `AllTags.java`: `CHEST_MOUNTED_STORAGE, SIMPLE_MOUNTED_STORAGE, FALLBACK_MOUNTED_STORAGE_BLACKLIST` in
   `AllBlockTags` (insert after the `NON_MOVABLE,` line), plus the `AllMountedItemStorageTypeTags` enum (Create's,
   `ref/create/AllTags.java` ~line 382) inserted before the file's final `}`.
5. `Create.java`: `AllMountedStorageTypes.register(modEventBus)` after `AllContraptionTypes.register(modEventBus);`
   (plus `add_import`). If the types need lookup providers (block tag -> type via `SimpleRegistry`), register
   them at common setup next to `AllMovementBehaviours.registerDefaults(); // C1a`.
6. Resources (already staged in `port/`): block tags `chest_mounted_storage`, `simple_mounted_storage`.
   Don't add `mounted_item_storage_type/internal` (names the unported dispenser); `fuel_blacklist` comes with C2v.

`MountedStorageManager` stays the C1a stub here (C1s2 replaces it). Its `getAllItemStorages()` already returns
`ImmutableMap<BlockPos, MountedItemStorage>`: keep that compiling.

## Steps

1. Registries + tags + `AllMountedStorageTypes` skeleton (edits 2-5, empty types file compiling).
2. `item/` API core: `MountedItemStorage`, `MountedItemStorageType` (with its `REGISTRY` SimpleRegistry and
   `CODEC`), wrappers. Delete op (edit 1).
3. `item/simple`, `item/chest`, `impl` fallback; fill `AllMountedStorageTypes`.
4. `item/menu` (`MountedStorageMenus`, `StorageInteractionWrapper`).
5. `fluid/` API + fluid fallback.

## Owner test

- Game and an existing world load; no registry or tag errors in `latest.log` mentioning `mounted`.
- Contraptions behave exactly as before (nothing uses the API yet); disassembly with Sophisticated installed OK.
