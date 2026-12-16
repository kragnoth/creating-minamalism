# D6 - Copper shingles and tiles

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **-**. Size: ~0.5k Create lines
(2 Create files in `ref/create`, 1 Fly files in `ref/fly`).

**Goal:** Copper shingles and tiles (block, stairs, slab) in all weathering stages + waxed, with weathering, waxing (honeycomb) and scraping (axe) like vanilla copper.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `foundation/block/CopperBlockSet.java`
- `content/decoration/RoofBlockCTBehaviour.java`

Start each class with `$M port <Class> --into handoff/D6/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `copper_shingle_slab`, `copper_shingle_stairs`, `copper_shingles`, `copper_tile_slab`, `copper_tile_stairs`, `copper_tiles`, `exposed_copper_shingle_slab`, `exposed_copper_shingle_stairs`, `exposed_copper_shingles`, `exposed_copper_tile_slab`, `exposed_copper_tile_stairs`, `exposed_copper_tiles`, `oxidized_copper_shingle_slab`, `oxidized_copper_shingle_stairs`, `oxidized_copper_shingles`, `oxidized_copper_tile_slab`, `oxidized_copper_tile_stairs`, `oxidized_copper_tiles`, `waxed_copper_shingle_slab`, `waxed_copper_shingle_stairs`, `waxed_copper_shingles`, `waxed_copper_tile_slab`, `waxed_copper_tile_stairs`, `waxed_copper_tiles`, `waxed_exposed_copper_shingle_slab`, `waxed_exposed_copper_shingle_stairs`, `waxed_exposed_copper_shingles`, `waxed_exposed_copper_tile_slab`, `waxed_exposed_copper_tile_stairs`, `waxed_exposed_copper_tiles`, `waxed_oxidized_copper_shingle_slab`, `waxed_oxidized_copper_shingle_stairs`, `waxed_oxidized_copper_shingles`, `waxed_oxidized_copper_tile_slab`, `waxed_oxidized_copper_tile_stairs`, `waxed_oxidized_copper_tiles`, `waxed_weathered_copper_shingle_slab`, `waxed_weathered_copper_shingle_stairs`, `waxed_weathered_copper_shingles`, `waxed_weathered_copper_tile_slab`, `waxed_weathered_copper_tile_stairs`, `waxed_weathered_copper_tiles`, `weathered_copper_shingle_slab`, `weathered_copper_shingle_stairs`, `weathered_copper_shingles`, `weathered_copper_tile_slab`, `weathered_copper_tile_stairs`, `weathered_copper_tiles`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (457 files; `port-data kinds=recipe,tags: 156 portable, 0 blocked`). Tags that name ids the port lacks were
written with `required: false`. Recheck after your code lands: `$M check` in the worktree.

## Edits apply.py makes

Registrations go in the shared registries with one `insert_before` / `insert_after` each, anchored on a line no other
job edits (an existing registration of a related block, never the last line of a file):
`AllBlocks`, `AllItems`, `AllBlockEntityTypes`, `AllCreativeModeTabs`, `AllPartialModels`, `AllShapes`,
`AllMovementBehaviours` / `AllInteractionBehaviours`, `AllMenuTypes`, `foundation/networking/AllPackets`,
`AllEntityTypes`, `AllConfigs`, `AllSoundEvents`, client renderers in `CreateClient`. Prefer a new class with its own
`@EventBusSubscriber` over editing `CreateClient` / `Create` (see `content/equipment/armor/BacktankArmorLayer` in E1).
List each edit here as you add it to `apply.py`.

## Steps

1. Blocks + items, weathering chain (26.1: `WeatheringCopper` + NeoForge `DataMaps.OXIDIZABLES`/`WAXABLES`).
2. Recipes / stonecutting staged; tab entries.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Place, let them weather (or /random tick), wax with honeycomb, scrape with an axe

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
