# B1 - Brass materials and brass casing

**Goal:** Create's brass items and blocks and the recipes that make them, plus brass casing and the brass encased
shaft / cogwheels, exactly like the existing zinc and copper ones. No new Java classes. All assets and data are
staged in `handoff/B1/`.

## 1. Install the staged files

Run the install block from `docs/handoff/README.md` with `<ID>` = `B1`. That adds (see `handoff/B1/` for the list):
- textures: `item/brass_ingot|nugget|sheet`, `block/brass_block|brass_casing|brass_casing_connected|brass_gearbox|brass_encased_cogwheel_side(_connected)`
- blockstates + models: `brass_block`, `brass_casing`, `brass_encased_shaft` (`encased_shaft/block_brass`),
  `brass_encased_cogwheel` and `brass_encased_large_cogwheel` (+ `_top/_bottom/_top_bottom`)
- item models + `items/*.json`: `brass_ingot`, `brass_nugget`, `brass_sheet`, `brass_block`, `brass_casing`
  (the copper encased shaft / cogwheels have no item in the port, so the brass ones don't either)
- loot tables for the five blocks
- recipes (already in port format): `mixing/brass_ingot` (copper + zinc, heated, 2 brass), `pressing/brass_ingot`
  (sheet), the four nugget / block compacting recipes, `item_application/brass_casing_from_log|wood`
- leaf tags: `c:ingots/brass`, `c:nuggets/brass`, `c:plates/brass`, `c:storage_blocks/brass` (item + block)
- lang keys for all of the above

## 2. Java registration (copy the zinc / copper lines and rename)

- `AllItems.java`: `BRASS_INGOT`, `BRASS_NUGGET`, `BRASS_SHEET` (`registerSimpleItem`, next to `ZINC_INGOT` /
  `COPPER_SHEET`); `BRASS_BLOCK`, `BRASS_CASING` (`registerSimpleBlockItem`, next to `ZINC_BLOCK` / `COPPER_CASING`).
- `AllBlocks.java`:
  - `BRASS_BLOCK` like `ZINC_BLOCK`, properties: iron-block strength (`strength(5.0f, 6.0f)`),
    `requiresCorrectToolForDrops()`, `MapColor.TERRACOTTA_YELLOW`, `SoundType.METAL`.
  - `BRASS_CASING` like `COPPER_CASING` (same `CasingBlock`, same properties call), `MapColor.TERRACOTTA_BROWN`.
  - `BRASS_ENCASED_SHAFT = encasedShaft("brass", BRASS_CASING)`, `BRASS_ENCASED_COGWHEEL = encasedCogwheel("brass",
    false, BRASS_CASING)`, `BRASS_ENCASED_LARGE_COGWHEEL = encasedCogwheel("brass", true, BRASS_CASING)` next to the
    copper lines.
- `AllBlockEntityTypes.java`: add the three brass encased blocks to the encased shaft / cogwheel / large cogwheel
  `Set.of(...)` lists, next to the copper ones.
- Encasing: grep `COPPER_CASING` and `EncasingRegistry` across `src/main/java`; wherever copper casing is
  registered for encasing (shafts, cogwheels) do the same for brass. Do not add brass to fluid pipe encasing
  (Create only encases pipes in copper).
- `AllCreativeModeTabs.java`: brass casing after copper casing; brass sheet after copper sheet; ingot, nugget,
  block next to the zinc ones.

Connected textures: grep `copper_casing` in `AllSpriteShifts.java` and `foundation/lib/render`. If copper casing
has a CT entry, add brass the same way (`brass_casing_connected.png` is staged). If it has none, add none.

## 3. Edit these existing tag files (append the value to its `values` list)

| File | Add |
|---|---|
| `data/c/tags/item/ingots.json` (if it exists; otherwise skip) | `"#c:ingots/brass"` |
| `data/c/tags/item/nuggets.json` | `"#c:nuggets/brass"` |
| `data/c/tags/item/plates.json` | `"#c:plates/brass"` |
| `data/c/tags/item/storage_blocks.json` and `data/c/tags/block/storage_blocks.json` (if they exist) | `"#c:storage_blocks/brass"` |
| `data/minecraft/tags/block/mineable/pickaxe.json` | `"create:brass_block"`, `"create:brass_casing"`, the three brass encased blocks |
| `data/minecraft/tags/block/mineable/axe.json` | the same entries copper casing / copper encased have there (check the file) |
| `data/create/tags/block/wrench_pickup.json` | brass versions of any copper casing entries listed there |

All tag files must stay valid JSON. Never add an id to a tag before its block / item is registered (a tag with an
unknown id fails to load as a whole).

JEI: no new recipe types, so no new categories. Brass mixing shows in the existing mixing category.

## 4. Checks, docs, push

- AGENT_GUIDE section 6 checks clean.
- `git status` shows `handoff/B1` removed.
- CHANGELOG entry "Brass materials and casing (B1)". README: a "Brass" row in the materials table (follow the "Zinc"
  row's wording).
- Commit and push the branch (see `docs/handoff/README.md`).

## Owner test list (put in your reply)

Mix copper + zinc in a heated basin (blaze burner) -> 2 brass ingots; press an ingot -> sheet; nugget / block
crafting both ways; apply a brass ingot to a stripped log -> brass casing; encase a shaft and a cogwheel with brass
casing (and wrench it back); JEI shows the brass mixing recipe.
