# Changelog

Newest first. Updated on every pass. Nothing below has been compiled or run by the assistant (its sandbox
cannot reach the NeoForge / Mojang maven repos); each pass was written against the 26.1.2 and NeoForge 26.1.x
sources and needs a `./gradlew runClient` check. Report compile errors or logs and they get fixed first.

Entries for 6.8.0 and earlier are in [`docs/changelog-archive.md`](docs/changelog-archive.md) (unchanged). Add new entries here, newest first;
move the oldest ones to the archive when this file passes about 400 lines.

## Unreleased - Rose quartz blocks and data gaps (on 6.10.0)

Mostly data. `mod_version` not bumped. Nothing here is compiled.

- **Rose quartz blocks:** `AllBlocks.ROSE_QUARTZ_BLOCK` (a `RotatedPillarBlock`), `ROSE_QUARTZ_TILES`,
  `SMALL_ROSE_QUARTZ_TILES`, their block items and creative tab entries; blockstates, models (vertical and
  horizontal pillar), item models and definitions, Create's four textures, loot tables, lang (Create's names).
  Recipes (Create's): stonecutting rose quartz -> 2 blocks, polished rose quartz -> 2 tiles / 2 small tiles, and
  the two shapeless conversions between the tile types.
  - Port change: Create copies vanilla amethyst block / deepslate properties; the values are spelled out
    (block: strength 1.5, tiles: 3.0 / 6.0, all deepslate sound, pink map colour, correct tool for drops).
- **Gearbox and vertical gearbox crafting:** Create's recipes (cogwheels around an andesite casing) were missing;
  only the `_from_conversion` ones existed, so neither could be crafted from scratch.
- **Fluid pipe, second pattern:** `crafting/kinetics/fluid_pipe_vertical` (plate / ingot / plate, 4 pipes).
- **Zinc chain:** `crafting/appliances/chain_from_zinc` (nugget / ingot / nugget, vanilla chain).
- **Mineable tags:** gearshift, clutch and belt added to the axe and pickaxe tags (as in Create); the rose quartz
  blocks added to the pickaxe tag.
- **Dev tool:** `check_content.py` now also checks that every block has a loot table (helper blocks excepted) and
  reports blocks in no mineable tag.
- **Not ported:** rose quartz lamp, other electron tube users. Dough, table cloths, framed glass and the crushed
  ore items are the next data-heavy candidates (they need new items / blocks).
- **To test:** stonecut rose quartz and polished rose quartz; convert tiles both ways; craft a gearbox, a vertical
  gearbox, a fluid pipe both ways and a zinc chain; mine the new blocks and the gearshift / clutch / belt with a
  pickaxe; the pillar block places on all three axes.

## Unreleased - Electron tube and the missing polishing recipe (on 6.10.0)

Finishes the rose quartz chain: quartz + 8 redstone -> rose quartz -> (sand paper) polished rose quartz ->
(+ iron sheet) electron tube. `mod_version` not bumped. Nothing here is compiled.

- **Correction:** the "Rose quartz" entry below said `sandpaper_polishing/rose_quartz` landed, but the file was never
  committed, so sand paper ignored rose quartz. Added `data/create/recipe/sandpaper_polishing/rose_quartz.json`
  (Create's recipe, string-shorthand ingredient).
- **Landed:** `AllItems.ELECTRON_TUBE` (plain item), creative tab entry after polished rose quartz, item definition,
  model, Create's texture, lang; recipe `crafting/materials/electron_tube` (Create's shaped craft: polished rose
  quartz over `#c:plates/iron`). In Create the tube is a plain crafting recipe, not a sequenced assembly.
- **Side effect:** `crafting/logistics/brass_funnel` needs `create:electron_tube`; it should now load instead of
  being logged as a broken recipe.
- **Lang fix:** added `block.create.gearshift`, `block.create.clutch` and `block.create.crushing_wheel_controller`
  (Create's names); they showed as raw keys.
- **Dev tool:** `tools/dev/check_content.py` (static: items vs item definition / model / texture / lang, blocks vs
  lang, recipe types, `create:` ids and tags in recipe JSON, JSON validity). Section 6 of the guide runs it.
- **Docs:** older CHANGELOG entries (6.8.0 and earlier) moved unchanged to `docs/changelog-archive.md`; the guide's
  status section shortened.
- **Not ported:** the other electron tube users (deployer, smart chute and so on), rose quartz block / tiles / lamp.
- **To test:** polish rose quartz from the off hand and from the floor; craft the tube; JEI shows the polishing
  recipe; `/give @s create:brass_funnel` works and its recipe loads.

## Unreleased - Rose quartz (on 6.10.0)

Create's rose quartz and polished rose quartz items, so the sandpaper has its recipe. `mod_version` not bumped.
Nothing here is compiled.

- **Landed:** `AllItems.ROSE_QUARTZ` / `POLISHED_ROSE_QUARTZ` (plain items), creative tab entries after wheat flour,
  models, item definitions, textures, lang; recipes `crafting/materials/rose_quartz` (quartz + 8 redstone dust,
  Create's) and `sandpaper_polishing/rose_quartz` (rose quartz -> polished rose quartz).
- **Not ported:** rose quartz block / tiles / lamp, the electron tube (polished rose quartz is its ingredient), the
  "Supercharged" advancement.
- **To test:** craft rose quartz with `#c:gems/quartz` + 8 `#c:dusts/redstone` (if it does not load, swap in
  `minecraft:quartz` / `minecraft:redstone`); polish it with sand paper from the off hand and from the floor; JEI
  shows the polishing recipe.

## Unreleased - Sandpaper (6.10.0)

Create's sand paper and red sand paper, the `create:sandpaper_polishing` recipe type, and the sanding sounds.
`mod_version` 6.9.0 -> 6.10.0. Nothing here is compiled.

- **Landed:** package `content/equipment/sandPaper`: `SandPaperItem`, `SandPaperItemComponent`,
  `SandPaperPolishingRecipe`, `SandPaperItemModel` (client item model type `create:sand_paper`), `SandPaperClient`
  (registers that type). New `AllSoundEvents` (`sanding_short` with two variants, `sanding_long`; `sounds.json` and
  the three `.ogg` files copied from Create). `AllItems.SAND_PAPER` / `RED_SAND_PAPER`, data component
  `create:sand_paper_polishing`, recipe type `create:sandpaper_polishing`, creative tab entries after the goggles,
  JEI category "Sandpaper Polishing" (sand paper and red sand paper as catalysts), the recipe type added to the
  client sync in `Create.onDatapackSync`.
- **How it works (as Create):** right-click with an item that has a polishing recipe in the other hand, or looking
  at one lying on the floor within 3 blocks: one item is taken, the paper is used for 32 ticks (sanding sound, item
  particles), then the result (and any crafting remainder) goes to the inventory and the paper loses 1 durability
  (8 total). Letting go early gives the item back. Right-click on a block scrapes oxidation / removes wax like an
  axe (`AXE_SCRAPE`, `AXE_WAX_OFF`), 1 durability.
- **Data:** items, models, textures, crafting recipes (paper + `#c:sands/colorless` / `#c:sands/red`), item tag
  `create:sandpaper`, `minecraft:enchantable/durability` gets that tag (Create's sandpaper takes Unbreaking), lang.
- **Port changes:**
  - `use` returns an `InteractionResult`; use animation `EAT`, 32 ticks; particles and sound come from `onUseTick`
    (Create used `CustomUseEffectsItem` and a `LivingEntity` mixin, neither exists here).
  - Crafting remainders are `ItemStackTemplate`s.
  - Recipes are found through `CreateRecipeAccess` (client copy synced), not `Level#getRecipeManager`.
  - `SandPaperItemComponent` equality uses `ItemStack.matches`; Create's `equals` compared the record to an
    `ItemStack` (never equal).
  - `useOn` also fires `ITEM_USED_ON_BLOCK` and a block-change game event, like `AxeItem`, and damages the item
    for the used hand (Create used `getUsedItemHand()`).
  - The polished item is drawn by a second render state inside a special layer (`SandPaperItemModel`).
- **Not ported:** Create's sideways first-person tilt while using (vanilla's eating animation already moves the
  item), the JEI animation mode (`SAND_PAPER_JEI`), the item description tooltip, `ItemStackComponentizationFix`
  (old `Polishing` NBT), the deployer / belt polishing (no deployer yet; `DeployerApplicationRecipe.convert`).
- **No polishing recipes yet:** Create's only one is rose quartz -> polished rose quartz and the port has neither
  item, so the polishing path cannot be tried without a recipe. Scraping and wax removal work as they are.
  A test recipe (same shape as the pressing ones), e.g. `data/create/recipe/sandpaper_polishing/test.json`:
  `{"type": "create:sandpaper_polishing", "ingredients": ["minecraft:quartz"], "results": [{"id": "minecraft:amethyst_shard"}]}`.
- **Checks run:** `check_imports.py` unresolved 0 and `unused_imports.py` clean on the changed Java files (MC 26.1.2 +
  NeoForge 26.1.x sources); method signatures checked against those sources; JSON valid. Not run: compile, game.
- **To test:** craft both papers; right-click a copper / waxed block (scrape and wax off, durability, sound,
  particles); creative or `/give` a paper, add a test recipe, then: item in the off hand, item on the floor (look at
  it), stack in the off hand (only one used), release early (item returned), finish (result + damage), JEI category;
  first person and inventory show the item on the paper; the new `item/sand_paper.json` loads without a model error.

## Unreleased - Gearshift and clutch (G1)

Create's gearshift (reverses the half away from the source while powered) and clutch (cuts it). Hand-off task G1;
`mod_version` not bumped (owner does that on merge, minor). Nothing here is compiled.

- **Landed:** package `content/kinetics/transmission`: `SplitShaftBlockEntity`, `GearshiftBlockEntity`,
  `ClutchBlockEntity`, `GearshiftBlock`, `ClutchBlock`, `SplitShaftRenderer`. Blocks, items, BE types, renderer
  registration, creative tab, blockstates/models/textures/loot/recipes (andesite casing + cogwheel/shaft + redstone
  dust), lang, pickaxe tag, stress impact entries (0, as Create). `RotationPropagator.getAxisModifier` now asks a
  `SplitShaftBlockEntity` for its modifier (the hook that was stubbed out).
- **Port changes:** `neighborChanged` takes an `Orientation` in 26.1.2 (Create's code did not use the neighbour, so the
  logic is unchanged). Create's `AbstractEncasedShaftBlock` is folded into `GearshiftBlock` (it extends
  `RotatedPillarKineticBlock` directly; the port's `EncasedShaftBlock` has casing hooks these do not need). Renderer
  uses the same half-shaft submit path as `GearboxRenderer`, along the block axis. No visualisation branch.
- **Open question answered (gear slipping):** gearshift and clutch are treated as shaft-like, not as a mesh
  (`isMeshConnection` is untouched; they hold no meshing gears). Say if you want them as a mesh.
- **Not ported:** sequenced gearshift (`sequencer/`), connected textures.
- **Checks run:** `check_imports.py` unresolved 0 (MC 26.1.2 + NeoForge 26.1.x branch sources), `port_imports.py`
  no changes, JSON parses, model textures resolve. Not run: compile, game.
- **To test:** gearshift in a shaft line (unpowered passes, powered reverses downstream); clutch (powered stops
  downstream, unpowered resumes); switch while under load (no crash, no stale speed); speedometer; wrench rotates;
  goggles. The recipe uses `#c:dusts/redstone`; if it does not load, swap in `minecraft:redstone`.

## Unreleased - Brass materials and casing (B1)

Create's brass items and blocks, the recipes that make them, brass casing and the brass encased shaft / cogwheels,
registered exactly like the zinc and copper ones. Hand-off task B1; `mod_version` not bumped (owner does that on
merge). Nothing here is compiled.

- **Items / blocks:** `brass_ingot`, `brass_nugget`, `brass_sheet`; `brass_block` (`strength(5, 6)`, requires tool,
  metal sound, `TERRACOTTA_YELLOW`); `brass_casing` (`CasingBlock`, same properties as copper casing,
  `TERRACOTTA_BROWN`); `brass_encased_shaft`, `brass_encased_cogwheel`, `brass_encased_large_cogwheel` (port
  addition like the copper ones; no items, drop the base part). Creative tab entries beside the zinc / copper ones.
- **Registration:** `AllBlocks` / `AllItems` / `AllCreativeModeTabs`; the three encased blocks added to the
  `ENCASED_SHAFT` / `ENCASED_COGWHEEL` / `ENCASED_LARGE_COGWHEEL` block entity type sets in `AllBlockEntityTypes`.
  Encasing and live casing swaps need no extra code: `encasedShaft(..)` / `encasedCogwheel(..)` call
  `EncasingRegistry.addVariant`. Brass is deliberately not added to fluid pipe encasing (Create only encases in
  copper; `AxisPipeBlock` / `EncasedPipeBlock` untouched).
- **Data (staged files installed, `handoff/B1` removed):** blockstates, models (incl. the encased cogwheel
  top / bottom variants), item definitions, textures, loot tables, lang; recipes `mixing/brass_ingot` (copper +
  zinc, heated, 2 brass), `pressing/brass_ingot`, `crafting/materials` brass nugget / ingot / block compacting and
  decompacting, `item_application/brass_casing_from_log|wood`; leaf tags `c:ingots|nuggets|plates|storage_blocks/brass`.
- **Tag edits:** `c:nuggets`, `c:plates`, `c:storage_blocks` (item + block) gain the brass leaf tags;
  `mineable/pickaxe` gets brass block, casing and the three encased blocks; `mineable/axe` gets casing and the
  three encased blocks (as copper has). `c:ingots` has no parent file in the port, so none was edited.
  `wrench_pickup.json` lists no copper casing entries, so nothing to mirror.
- **Connected textures:** none for copper casing in the port, so none for brass (`brass_casing_connected.png`
  and `brass_encased_cogwheel_side_connected.png` are installed but unused).
- **JEI:** no new recipe type, so no new category; brass mixing shows in the mixing category.
- **Checks run:** all new / edited JSON valid; every texture the brass models name resolves;
  `check_model_uvs.py` 0 out-of-range faces. **`check_imports.py` / `unused_imports.py` could not be run
  meaningfully**: the sandbox has no Minecraft / NeoForge sources (3079 unresolved is every MC import), so no
  Java signature check against 26.1.2. The Java changes are only new constants copied from existing lines (no new
  imports, no overrides).
- **Open questions:** none. Heated brass mixing needs a blaze burner under the basin (already ported).
- **To test:** mix copper + zinc in a heated basin -> 2 brass ingots; press an ingot -> sheet; nugget / block
  crafting both ways; apply a brass ingot to a stripped log / wood -> brass casing; encase a shaft and a cogwheel
  (small and large) with brass casing and wrench it back; swap casings live (andesite / copper / brass); JEI shows
  the brass mixing recipe.

## Unreleased - Andesite funnels and chutes (6.9.0)

Create's andesite funnel (and its belt funnel) and the chute, on the transfer API. `mod_version` 6.8.0 -> 6.9.0.
Nothing here is compiled.

- **Funnels** (`content/logistics/funnel`): Abstract / Directional / Horizontal funnel blocks, `FunnelBlock`,
  `AndesiteFunnelBlock`, `BeltFunnelBlock`, `FunnelBlockEntity`, `FunnelItem`, `FunnelFilterSlotPositioning`,
  `FunnelRenderer` (flaps). Collect / extract (wrench), redstone pause, belt funnels on belts and depots
  (retracted / extended / pushing / pulling), `BeltFunnelInteractionHandler` in `BeltInventory`,
  `DirectBeltInputBehaviour.tryExportingToBeltFunnel`, depot output into pulling belt funnels, basin output through
  a funnel, funnels don't block belt processing or cover belts.
- **Chutes** (`content/logistics/chute`): `AbstractChuteBlock`, `ChuteBlock` (normal / window / encased with industrial
  iron / intersection, diagonal chutes), `ChuteBlockEntity`, `ChuteItem`, `ChuteItemHandler`, `ChuteRenderer`,
  `ChuteShapes`. Gravity, encased fans push / pull (fans now update chutes and face them when placed against one),
  belt / ground pickup below a pulling chute.
- **Foundation:** `foundation/blockEntity/behaviour/inventory` (`CapManipulationBehaviourBase`,
  `InvManipulationBehaviour` on `Capabilities.Item.BLOCK` with a `BlockCapabilityCache`,
  `VersionedInventoryTrackerBehaviour` API-only - never waits); `ItemHelper.extract` / `ExtractionCountMode` /
  `insertItemStacked` / `fromItemEntity` / `limitCountToMaxStackSize` (transactional); `foundation/block/ProperWaterloggedBlock`;
  `AllShapes` funnel and chute shapes; partials `funnel/flap`, `belt_funnel/flap`; config `logistics.defaultExtractionTimer` (8).
- **Industrial iron block** (encasing chutes): block, item, stonecutting recipe (2 per iron ingot).
- **Data:** blockstates, models (cutout), textures, loot (belt funnel drops the funnel), pickaxe / wrench tags, lang,
  recipes (andesite funnel: alloy + dried kelp; chute: iron sheet / ingot / sheet).
- **Port changes:** funnel flaps are block events, not a packet; flap sound is the two vanilla sounds Create's wraps;
  funnel <-> belt funnel keeps its block entity (`shouldChangedStateKeepBlockEntity`); neighbour logic in
  `updateShape`; chute removal in `preRemoveSideEffects` / `affectNeighborsAfterRemoval`.
- **Not ported:** brass funnels / smart chutes (filtering), chute air particles, packages, advancements, contraption
  funnels.
- **Checks run:** `check_imports.py` 0 unresolved, `unused_imports.py` clean, `check_model_uvs.py` 0, all model
  textures resolve.
- **To test:** chest - funnel (extract) onto belt; belt into a funnel on a chest (retracted and wrench-extended);
  funnel on a depot; chest above chute column into chest below; diagonal chutes; encase with industrial iron; fan
  under a chute pushing items up; fan on top pulling from a belt below; basin output via funnel into a chest.
