# P6 - Table cloths and shops

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **P4**. Size: ~1.3k Create lines
(11 Create files in `ref/create`, 10 Fly files in `ref/fly`).

**Goal:** Table cloths (shop displays) and shopping lists.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/logistics/tableCloth/**`

Start each class with `$M port <Class> --into handoff/P6/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `andesite_table_cloth`, `black_table_cloth`, `blue_table_cloth`, `brass_table_cloth`, `brown_table_cloth`, `copper_table_cloth`, `cyan_table_cloth`, `gray_table_cloth`, `green_table_cloth`, `light_blue_table_cloth`, `light_gray_table_cloth`, `lime_table_cloth`, `magenta_table_cloth`, `orange_table_cloth`, `pink_table_cloth`, `purple_table_cloth`, `red_table_cloth`, `white_table_cloth`, `yellow_table_cloth`, `shopping_list`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (158 files; `port-data kinds=recipe,tags: 38 portable, 16 blocked`). Tags that name ids the port lacks were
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

1. Table cloth blocks.
2. Shop logic + shopping list.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Set up a shop; another player buys via the shopping list

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
