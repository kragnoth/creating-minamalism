# L8 - Toolboxes

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **-**. Size: ~2.5k Create lines
(17 Create files in `ref/create`, 14 Fly files in `ref/fly`).

**Goal:** Toolboxes in 16 colours: storage, radial hotbar menu, cross-world syncing.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/equipment/toolbox/**`

Start each class with `$M port <Class> --into handoff/L8/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `black_toolbox`, `blue_toolbox`, `brown_toolbox`, `cyan_toolbox`, `gray_toolbox`, `green_toolbox`, `light_blue_toolbox`, `light_gray_toolbox`, `lime_toolbox`, `magenta_toolbox`, `orange_toolbox`, `pink_toolbox`, `purple_toolbox`, `red_toolbox`, `white_toolbox`, `yellow_toolbox`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (100 files; `port-data kinds=recipe,tags: 1 portable, 0 blocked`). Tags that name ids the port lacks were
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

1. Block + BE + menu.
2. Radial menu + key binding, hotbar swap.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Fill a toolbox, swap tools from it via the radial menu within range

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
