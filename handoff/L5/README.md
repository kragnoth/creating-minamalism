# L5 - Display link and nixie tubes

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **-**. Size: ~5.5k Create lines
(55 Create files in `ref/create`, 67 Fly files in `ref/fly`).

**Goal:** Display link with sources / targets for ported blocks, nixie tubes.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/redstone/displayLink/**`
- `AllDisplaySources.java`
- `AllDisplayTargets.java`
- `content/redstone/nixieTube/**`
- `api/behaviour/display/**`

Start each class with `$M port <Class> --into handoff/L5/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `black_nixie_tube`, `blue_nixie_tube`, `brown_nixie_tube`, `cyan_nixie_tube`, `display_link`, `gray_nixie_tube`, `green_nixie_tube`, `light_blue_nixie_tube`, `light_gray_nixie_tube`, `lime_nixie_tube`, `magenta_nixie_tube`, `nixie_tube`, `pink_nixie_tube`, `purple_nixie_tube`, `red_nixie_tube`, `white_nixie_tube`, `yellow_nixie_tube`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (61 files; `port-data kinds=recipe,tags: 1 portable, 1 blocked`). Tags that name ids the port lacks were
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

1. Display link core (block, BE, GUI, API registries).
2. Sources / targets for blocks that exist in the port.
3. Nixie tubes.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Link a vault count to a sign / lectern / nixie tubes

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
