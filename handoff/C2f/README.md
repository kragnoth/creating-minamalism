# C2f - Contraption hooks: funnel and depot

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **C1s2 (merged)**. Size: ~0.3k Create lines
(3 Create files in `ref/create`, 3 Fly files in `ref/fly`).

**Goal:** Funnels on contraptions (pick up / drop items into storage), depot mounted storage.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/logistics/funnel/FunnelMovementBehaviour.java`
- `content/logistics/depot/storage/**`

Start each class with `$M port <Class> --into handoff/C2f/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: (none: code only).
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (0 files; `no recipe/tag data`). Tags that name ids the port lacks were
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

1. Funnel movement behaviour.
2. Depot mounted storage type.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Funnel on a moving contraption picks up dropped items; depot item kept through assembly

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
