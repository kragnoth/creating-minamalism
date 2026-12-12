# B1 - Brass materials and brass casing

**Goal:** add Create's brass items and blocks and the recipes that make them, plus brass casing and the brass
encased shaft / cogwheels, exactly like the existing zinc and copper ones. No new Java classes are needed.

**Template to copy:** the zinc pass (CHANGELOG "Phase Z1: zinc (6.5.0)") and copper casing. Look at how these are
registered and copy the pattern line for line:
- `src/main/java/com/simibubi/create/AllItems.java` - `ZINC_INGOT`, `ZINC_NUGGET`, `ZINC_BLOCK`, `COPPER_SHEET`,
  `COPPER_CASING`
- `src/main/java/com/simibubi/create/AllBlocks.java` - `ZINC_BLOCK`, `COPPER_CASING`, `COPPER_ENCASED_SHAFT`,
  `encasedShaft(...)`, `encasedCogwheel(...)`
- `src/main/java/com/simibubi/create/AllBlockEntityTypes.java` - the encased shaft / cogwheel type `Set.of(...)`
  lists (add the brass blocks to them)
- `src/main/java/com/simibubi/create/AllCreativeModeTabs.java` - add new items next to their zinc / copper twins
- `src/main/java/com/simibubi/create/content/decoration/encasing/` - how casings are registered for encasing
  (grep `EncasingRegistry` and `COPPER_CASING` in the repo and do the same for brass)

## What to add

Items (ids exactly as Create): `brass_ingot`, `brass_nugget`, `brass_sheet`.
Blocks (with block items): `brass_block`, `brass_casing`, `brass_encased_shaft`, `brass_encased_cogwheel`,
`brass_encased_large_cogwheel`.

Block properties (Create, `AllBlocks.java`):
- `brass_block`: iron block's properties, `MapColor.TERRACOTTA_YELLOW`, requires tool. Pickaxe.
- `brass_casing`: like copper casing (`CasingBlock`), `MapColor.TERRACOTTA_BROWN`, `SoundType.WOOD`. Axe + pickaxe
  as copper casing has them.
- encased shaft / cogwheels: same as the copper ones, using `BRASS_CASING`.

Recipes (copy from `CREATE/src/generated/resources/data/create/recipe/`, convert to the port format below):
- `mixing/brass_ingot.json` (copper + zinc, heated)
- `pressing/brass_ingot.json` (ingot -> sheet)
- `crafting/materials/brass_block_from_compacting.json`, `brass_ingot_from_compacting.json`,
  `brass_ingot_from_decompacting.json`, `brass_nugget_from_decompacting.json`
- `item_application/brass_casing_from_log.json`, `brass_casing_from_wood.json`
- crafting recipes of the encased shaft / cogwheels if copper's exist in the port (check
  `src/main/resources/data/create/recipe/`; if copper has none, add none)

Port recipe format (26.1.2): ingredients are plain strings, `"create:zinc_ingot"` or `"#c:ingots/zinc"`, not
`{"item": ...}` / `{"tag": ...}` objects. Fluid ingredients and results: compare with the files already in
`src/main/resources/data/create/recipe/mixing/`. Results are `{"id": ..., "count": ...}`. Heat:
`"heat_requirement": "heated"`, copy the key from an existing heated port recipe if there is one (grep
`heat_requirement`).

Tags (`src/main/resources/data/`): copy the zinc files and rename:
- `c/tags/item/ingots/brass.json`, `c/tags/item/nuggets/brass.json`, `c/tags/item/plates/brass.json` (add
  `create:brass_sheet`; also add `#c:plates/brass` to `c/tags/item/plates.json` if copper / iron are listed there)
- `c/tags/block/storage_blocks/brass.json` and the item twin, plus the parent `storage_blocks.json` lists
- `minecraft/tags/block/mineable/pickaxe.json` (+ `axe.json` for the casing if copper casing is in it)
- `create/tags/block/wrench_pickup.json` if copper casing is in it

Assets (`src/main/resources/assets/create/`), copy from Create:
- `blockstates/` for every new block
- `models/block/` and `models/item/` for every new block / item (check the parent chains: copy any parent model
  that is missing, e.g. the brass encased shaft / cogwheel models)
- `items/<id>.json` for every item (26.1.2 item definitions; copy an existing one such as `items/zinc_ingot.json`)
- textures: `textures/item/brass_*.png`, `textures/block/brass_block.png`, `textures/block/brass_casing*.png`
  and whatever the encased models reference
- `lang/en_us.json`: add the new keys at the end (do not re-sort the file). Names from
  `CREATE/src/generated/resources/assets/create/lang/en_us.json`.
- Loot tables `data/create/loot_table/blocks/<id>.json` (copy Create's).

Connected textures: copper casing in the port may use a CT replacement (grep `copper_casing` in
`AllSpriteShifts.java` / `foundation/lib/render`). Do the same for brass if copper has it; if copper has none, add
none.

JEI: no new recipe types, so no new categories. Brass mixing shows up in the existing mixing category.

## Checks before pushing

- Section 6 checks clean.
- Every new model's textures resolve to a file (for each model, follow `parent` up and check every `#key` used by
  an element face has a texture and the png exists).
- `grep -rn brass src/main/java` shows registrations only in `AllBlocks`, `AllItems`, `AllBlockEntityTypes`,
  `AllCreativeModeTabs` (+ encasing registration).

## README / CHANGELOG

CHANGELOG entry "Brass materials and casing (B1)". README: add a "Brass" row to the materials table (follow the
"Zinc" row's wording).

## Owner test list (put in your reply)

Mix copper + zinc in a heated basin (blaze burner) -> brass ingot; press it -> sheet; nugget / block crafting;
apply brass ingot to a stripped log -> brass casing; encase a shaft and a cogwheel with brass casing; JEI shows the
brass mixing recipe.
