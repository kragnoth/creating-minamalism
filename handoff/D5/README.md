# D5 - Windows and connected glass

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **-**. Size: ~0.3k Create lines
(7 Create files in `ref/create`, 6 Fly files in `ref/fly`).

**Goal:** Wood / industrial iron / ornate iron / weathered iron windows and panes, framed (plain, horizontal, vertical) and tiled glass with panes, with connected textures.

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/decoration/palettes/WindowBlock.java`
- `content/decoration/palettes/ConnectedGlass*.java`
- `content/decoration/palettes/GlassPaneBlock.java`
- `content/decoration/palettes/WeatheredIronWindow*.java`
- `content/decoration/palettes/AllPaletteBlocks.java`

Start each class with `$M port <Class> --into handoff/D5/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `acacia_window`, `acacia_window_pane`, `bamboo_window`, `bamboo_window_pane`, `birch_window`, `birch_window_pane`, `cherry_window`, `cherry_window_pane`, `crimson_window`, `crimson_window_pane`, `dark_oak_window`, `dark_oak_window_pane`, `framed_glass`, `framed_glass_pane`, `horizontal_framed_glass`, `horizontal_framed_glass_pane`, `industrial_iron_window`, `industrial_iron_window_pane`, `jungle_window`, `jungle_window_pane`, `mangrove_window`, `mangrove_window_pane`, `oak_window`, `oak_window_pane`, `ornate_iron_window`, `ornate_iron_window_pane`, `spruce_window`, `spruce_window_pane`, `tiled_glass`, `tiled_glass_pane`, `vertical_framed_glass`, `vertical_framed_glass_pane`, `warped_window`, `warped_window_pane`, `weathered_iron_window`, `weathered_iron_window_pane`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (354 files; `port-data kinds=recipe,tags: 49 portable, 3 blocked`). Tags that name ids the port lacks were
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

1. Blocks + items + creative tab.
2. Connected textures (`AllCTBehaviours`, `AllSpriteShifts`) and render type (cutout/translucent).

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Windows connect vertically, framed glass connects, panes attach to walls; no z-fighting

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
