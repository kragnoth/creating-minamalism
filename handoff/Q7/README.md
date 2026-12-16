# Q7 - Foods, materials and leftover items

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **-**. Size: ~0.6k Create lines
(7 Create files in `ref/create`, 2 Fly files in `ref/fly`).

**Goal:** Foods (bar of chocolate, builder's tea, sweet roll, honeyed apple, chocolate glazed berries), dough, pulp, cardboard, copper nugget, sturdy sheet, unprocessed obsidian sheet, tree fertilizer, legacy items (chromatic compound, shadow steel, refined radiance), crushed raw ores for compat metals.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/equipment/BuildersTeaItem.java`
- `content/equipment/TreeFertilizerItem.java`
- `content/legacy/**`

Start each class with `$M port <Class> --into handoff/Q7/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `bar_of_chocolate`, `builders_tea`, `cardboard`, `chocolate_glazed_berries`, `chromatic_compound`, `copper_nugget`, `crushed_raw_aluminum`, `crushed_raw_lead`, `crushed_raw_nickel`, `crushed_raw_osmium`, `crushed_raw_platinum`, `crushed_raw_quicksilver`, `crushed_raw_silver`, `crushed_raw_tin`, `crushed_raw_uranium`, `dough`, `honeyed_apple`, `pulp`, `refined_radiance`, `shadow_steel`, `sturdy_sheet`, `sweet_roll`, `tree_fertilizer`, `unprocessed_obsidian_sheet`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (104 files; `port-data kinds=recipe,tags: 29 portable, 15 blocked`). Tags that name ids the port lacks were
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

1. Plain items + food properties.
2. Tree fertilizer, builder's tea effects, legacy items.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Eat foods; fertilizer grows trees; recipes that needed these items now load

## Notes

- Mostly tooling: run `$M port-data --kinds recipe` after to see which blocked recipes these unblock.

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
