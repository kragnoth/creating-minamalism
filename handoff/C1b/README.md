# C1b - Seats and riding

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **C1c (merged)**. Size: ~0.6k Create lines
(6 Create files in `ref/create`, 6 Fly files in `ref/fly`).

**Goal:** Seats in 16 colours: sit on them, mobs sit on them, seats on contraptions carry passengers; mount / dismount.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/contraptions/actors/seat/**`
- `content/contraptions/sync/ContraptionSeatMappingPacket.java`

Start each class with `$M port <Class> --into handoff/C1b/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `black_seat`, `blue_seat`, `brown_seat`, `cyan_seat`, `gray_seat`, `green_seat`, `light_blue_seat`, `light_gray_seat`, `lime_seat`, `magenta_seat`, `orange_seat`, `pink_seat`, `purple_seat`, `red_seat`, `white_seat`, `yellow_seat`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (131 files; `port-data kinds=recipe,tags: 16 portable, 16 blocked`). Tags that name ids the port lacks were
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

1. Seat blocks + SeatEntity, sitting on placed seats.
2. Seats on contraptions: passengers move with the contraption, dismount on disassembly.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Sit on a seat; mob walks onto a seat; ride a bearing contraption on a seat; log out mid-ride

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
