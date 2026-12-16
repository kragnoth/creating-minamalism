# D4 - Vanilla-stone palettes

Protocol: `docs/handoff/STAGED.md` (read it first). Depends on: **-**. Size: ~0.5k Create lines
(3 Create files in `ref/create`, 0 Fly files in `ref/fly`).

**Goal:** Cut / polished cut / cut bricks / small bricks (+ stairs, slab, wall), layered and pillar blocks for andesite, calcite, deepslate, diorite, dripstone, granite and tuff. The port already has these patterns for Create's own stones (`content/decoration/palettes/AllPaletteBlocks`); vanilla stones only lack registration (no base block: the vanilla block is the base).

## What to port

Create 6.0.11 sources (all under `ref/create/`, same paths as `com/simibubi/create/`):
- `content/decoration/palettes/AllPaletteStoneTypes.java`
- `content/decoration/palettes/PaletteBlockPattern.java`
- `content/decoration/palettes/PalettesVariantEntry.java`

Start each class with `$M port <Class> --into handoff/D4/port/src/main/java` (or `$M draft <Class>`), then fix the
`// PORT?` lines with `ref/fly` as the 26.1 template (`ref/fly/main` = common code, `ref/fly/client` = rendering).
`$M needs <Class>` lists every 26.1.2 API change a class hits. Skip what the port already has (check with
`git grep -l <ClassName> src/`): several helpers listed above may already be ported or have a port stand-in.

## Staged resources

Block / item ids: `andesite_pillar`, `calcite_pillar`, `cut_andesite`, `cut_andesite_brick_slab`, `cut_andesite_brick_stairs`, `cut_andesite_brick_wall`, `cut_andesite_bricks`, `cut_andesite_slab`, `cut_andesite_stairs`, `cut_andesite_wall`, `cut_calcite`, `cut_calcite_brick_slab`, `cut_calcite_brick_stairs`, `cut_calcite_brick_wall`, `cut_calcite_bricks`, `cut_calcite_slab`, `cut_calcite_stairs`, `cut_calcite_wall`, `cut_deepslate`, `cut_deepslate_brick_slab`, `cut_deepslate_brick_stairs`, `cut_deepslate_brick_wall`, `cut_deepslate_bricks`, `cut_deepslate_slab`, `cut_deepslate_stairs`, `cut_deepslate_wall`, `cut_diorite`, `cut_diorite_brick_slab`, `cut_diorite_brick_stairs`, `cut_diorite_brick_wall`, `cut_diorite_bricks`, `cut_diorite_slab`, `cut_diorite_stairs`, `cut_diorite_wall`, `cut_dripstone`, `cut_dripstone_brick_slab`, `cut_dripstone_brick_stairs`, `cut_dripstone_brick_wall`, `cut_dripstone_bricks`, `cut_dripstone_slab`, `cut_dripstone_stairs`, `cut_dripstone_wall`, `cut_granite`, `cut_granite_brick_slab`, `cut_granite_brick_stairs`, `cut_granite_brick_wall`, `cut_granite_bricks`, `cut_granite_slab`, `cut_granite_stairs`, `cut_granite_wall`, `cut_tuff`, `cut_tuff_brick_slab`, `cut_tuff_brick_stairs`, `cut_tuff_brick_wall`, `cut_tuff_bricks`, `cut_tuff_slab`, `cut_tuff_stairs`, `cut_tuff_wall`, `deepslate_pillar`, `diorite_pillar`, `dripstone_pillar`, `granite_pillar`, `layered_andesite`, `layered_calcite`, `layered_deepslate`, `layered_diorite`, `layered_dripstone`, `layered_granite`, `layered_tuff`, `polished_cut_andesite`, `polished_cut_andesite_slab`, `polished_cut_andesite_stairs`, `polished_cut_andesite_wall`, `polished_cut_calcite`, `polished_cut_calcite_slab`, `polished_cut_calcite_stairs`, `polished_cut_calcite_wall`, `polished_cut_deepslate`, `polished_cut_deepslate_slab`, `polished_cut_deepslate_stairs`, `polished_cut_deepslate_wall`, `polished_cut_diorite`, `polished_cut_diorite_slab`, `polished_cut_diorite_stairs`, `polished_cut_diorite_wall`, `polished_cut_dripstone`, `polished_cut_dripstone_slab`, `polished_cut_dripstone_stairs`, `polished_cut_dripstone_wall`, `polished_cut_granite`, `polished_cut_granite_slab`, `polished_cut_granite_stairs`, `polished_cut_granite_wall`, `polished_cut_tuff`, `polished_cut_tuff_slab`, `polished_cut_tuff_stairs`, `polished_cut_tuff_wall`, `small_andesite_brick_slab`, `small_andesite_brick_stairs`, `small_andesite_brick_wall`, `small_andesite_bricks`, `small_calcite_brick_slab`, `small_calcite_brick_stairs`, `small_calcite_brick_wall`, `small_calcite_bricks`, `small_deepslate_brick_slab`, `small_deepslate_brick_stairs`, `small_deepslate_brick_wall`, `small_deepslate_bricks`, `small_diorite_brick_slab`, `small_diorite_brick_stairs`, `small_diorite_brick_wall`, `small_diorite_bricks`, `small_dripstone_brick_slab`, `small_dripstone_brick_stairs`, `small_dripstone_brick_wall`, `small_dripstone_bricks`, `small_granite_brick_slab`, `small_granite_brick_stairs`, `small_granite_brick_wall`, `small_granite_bricks`, `small_tuff_brick_slab`, `small_tuff_brick_stairs`, `small_tuff_brick_wall`, `small_tuff_bricks`, `tuff_pillar`.
`port/src/main/resources` already holds their blockstates, models, item definitions, textures, loot tables, lang
keys, recipes and tags (953 files; `port-data kinds=recipe,tags: 112 portable, 126 blocked`). Also staged by hand: the 7 `create:stone_types/<stone>` item tags and their 133 stonecutting recipes (converted). Tags that name ids the port lacks were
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

1. Extend `AllPaletteBlocks` with the 7 vanilla stone types (patterns only, base = vanilla block), creative tab entries, CT behaviours (`AllCTBehaviours`) for layered/pillar if the port's own stones have them.

Each step ends with the worktree compiling (STAGED.md rule 4) and a pushed checkpoint.

## Owner test

- Every new block places, has its texture, drops itself; stonecutting recipes from the vanilla stone work

## Notes

- Mostly tooling: `port/` already has every asset, loot table, recipe and tag. Copy the pattern code of the existing stones.

## 26.1.2 traps found so far (read before porting)

- `LivingBreatheEvent`, `LivingEquipmentChangeEvent` fire on the server only in 26.1.2: client code can't rely on them.
- `DamageResistant` holds a `HolderSet`: compare with `types().unwrapKey()`, never `.equals(TagKey)`.
- Item definitions (`assets/create/items/*.json`) must use `minecraft:model` unless the port registers the type.
- No mixins in this port: Create's mixins become NeoForge events (see `docs/PORTING_NOTES.md`).
- Save / load: `ValueInput` / `ValueOutput`; read every key you write (`$M check` doesn't catch a missing read).
