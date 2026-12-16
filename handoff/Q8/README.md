# Q8 - Cardboard armour and sword

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **P1**. Size: ~0.5k Create lines
(8 Create files in `ref/create`, 7 Fly files in `ref/fly`).

**Goal:** Cardboard armour set (with trims) and cardboard sword; mobs ignore a player in a full set while sneaking.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/equipment/armor/Cardboard*.java`
- `content/equipment/tool/**`

Start each class with `$M port <Class> --into handoff/Q8/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `cardboard_boots`, `cardboard_boots_amethyst_trim`, `cardboard_boots_copper_trim`, `cardboard_boots_diamond_trim`, `cardboard_boots_emerald_trim`, `cardboard_boots_gold_trim`, `cardboard_boots_iron_trim`, `cardboard_boots_lapis_trim`, `cardboard_boots_netherite_trim`, `cardboard_boots_quartz_trim`, `cardboard_boots_redstone_trim`, `cardboard_chestplate`, `cardboard_chestplate_amethyst_trim`, `cardboard_chestplate_copper_trim`, `cardboard_chestplate_diamond_trim`, `cardboard_chestplate_emerald_trim`, `cardboard_chestplate_gold_trim`, `cardboard_chestplate_iron_trim`, `cardboard_chestplate_lapis_trim`, `cardboard_chestplate_netherite_trim`, `cardboard_chestplate_quartz_trim`, `cardboard_chestplate_redstone_trim`, `cardboard_helmet`, `cardboard_helmet_amethyst_trim`, `cardboard_helmet_copper_trim`, `cardboard_helmet_diamond_trim`, `cardboard_helmet_emerald_trim`, `cardboard_helmet_gold_trim`, `cardboard_helmet_iron_trim`, `cardboard_helmet_lapis_trim`, `cardboard_helmet_netherite_trim`, `cardboard_helmet_quartz_trim`, `cardboard_helmet_redstone_trim`, `cardboard_leggings`, `cardboard_leggings_amethyst_trim`, `cardboard_leggings_copper_trim`, `cardboard_leggings_diamond_trim`, `cardboard_leggings_emerald_trim`, `cardboard_leggings_gold_trim`, `cardboard_leggings_iron_trim`, `cardboard_leggings_lapis_trim`, `cardboard_leggings_netherite_trim`, `cardboard_leggings_quartz_trim`, `cardboard_leggings_redstone_trim`, `cardboard_sword`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (97 files; `port-data kinds=recipe,tags: 0 portable, 5 blocked`). Tags that name ids the port lacks were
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

1. Armour material + items (26.1 armour components like E1).
2. Sword + disguise behaviour.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Wear the set and sneak: hostile mobs lose interest

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
