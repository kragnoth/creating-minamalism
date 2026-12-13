# Changelog archive

Past entries moved unchanged from `CHANGELOG.md`, newest first. History only: the owner compiled and tested
everything here in game up to commit `64daac0` (2026-12-13), so the "nothing here is compiled" and "to test" lines
are no longer open items.

## Unreleased - modkit: learning from finished ports, `port` command (tooling)

- `learn --pair OLD NEW`: harvests other mods' finished 1.21.1 -> 26.1.2 ports into the shipped
  `tools/modkit/learned_ports.json` (NeoVitae + Thaumaturge: 3480 file pairs -> 170 renames, 72 class moves, 37 call
  rewrites, 293 override parameter changes). New learned kinds: call rewrites (`.getInt(k)` -> `.getIntOr(k, 0)`,
  `.hurt(s, a)` -> `.hurtServer(level, s, a)`) and changed override parameter lists (`saveAdditional`,
  `appendHoverText`, `entityInside`, `neighborChanged`, ...). `modkit_learned.json` rebuilt from Create vs the port.
- `migrate`: REWRITE findings from learned rewrites (strong ones auto-applied with `--out`), learned new parameter
  lists under OVERRIDE findings, same-name package moves applied from one learned hit.
- `port CLASS..`: migrate + xform + `port_imports.py`, draft written at its package path, one fix list judged on the
  final draft (already-fixed findings dropped). Agent guide / MODKIT.md: fix listed lines with small edits instead of
  rewriting files.
- `api Type.member ..`: many exact, inherited lookups in one call; `--grep 'foo('` accepted. `xform --out DIR` with
  several files creates DIR (it wrote one file named DIR before). `uuidtag` rule no longer flags `entity.getUUID()`.

## Unreleased - Deployer (D1)

Hand-off D1 (branch `handoff/D1`). Untested; not compiled (owner compiles). `mod_version` not bumped.

- **Landed:** `DeployerBlock`, `DeployerBlockEntity`, `DeployerHandler`, `DeployerFakePlayer`, `DeployerItemHandler`,
  `DeployerFilterSlot`, `DeployerRecipeSearchEvent`, `content/processing/AssemblyOperatorUseContext`. Registered:
  `AllBlocks.DEPLOYER` (stone, `MapColor.PODZOL`, axe + pickaxe tags), `AllBlockEntityTypes.DEPLOYER`,
  `AllItems.DEPLOYER` (`AssemblyOperatorBlockItem`), `AllItems.BRASS_HAND`, creative tab, stress impact 4.0,
  `AllShapes.CASING_12PX` / `DEPLOYER_INTERACTION`, partials `DEPLOYER_POLE` / `DEPLOYER_HAND_*` (for D2), config
  `ignoreDeployerAttacks` (kinetics), item tag `create:deployable_drink`, item capability, staged assets / loot /
  recipes / lang. JEI: deployer is a catalyst for item application, deploying and sequenced assembly (depot kept);
  the deploying category icon is the deployer.
- **Port changes (26.1.2):** item capability on the transfer API (journaled); save data through ValueOutput (same
  keys / formats); fake player dropped in `preRemoveSideEffects` (no `onRemove`); `GameProfile` is a final record
  (profile built once from owner id + last known name); no `eat` override (food is a component; `canEat` false);
  Create's `BlockMixin` drop capture is an `EntityJoinLevelEvent` listener; Create's `ItemUseWorld` (bucket / sand
  paper rays) is a transient block-reach modifier; `Item.use` / `Entity.interact` / `onDestroyedByPlayer` new
  signatures; recipe search on `ItemApplicationInput` with `SequencedAssemblyRecipe.getRecipeHolder` (new, Create's
  holder-returning `getRecipe`). Helpers added: `BlockHelper.extinguishFire` / `invokeUse`, `TooltipHelper.addHint`.
- **Not done (later tasks):** renderer (D2: block model only, no pole / hand; client tick not added yet);
  belt / depot processing (D3: no `BeltProcessingBehaviour`, so a deployer facing down onto a belt or depot does
  nothing yet, exactly where Create hands over to `BeltDeployerCallbacks`). Out of scope: contraptions, trains /
  minecart assemblers, advancements, Ponder.
- **Tooling:** `modkit migrate` maps Create files outside `MODKIT_REF` (e.g. a hand-off's `create-ref/`) onto the
  snapshot by package path (was `NOT_INDEXED`); 15 new `modkit_rules.json` xform rules from this port (UUID / stack
  / inventory NBT, `serverLevel`, `getNearest`, `GameProfile`, `RecipeWrapper`, food, `Item.use`, `Entity.interact`,
  mixins, `playOnServer`, ...).

## Unreleased - Material dust kit (tooling)

- `tools/material_dust_kit/`: the owner's dust texture generator (`dustgen.py`: recolours Neo Vitae's copper dust
  template per material from `materials.json`, 51 materials), its README (plus a section on using it here),
  credits, preview sheet and the prebuilt resource pack `dist/material_dusts.zip`. Regenerating reproduces the
  same 67 files. No mod content changed. Listed in the agent guide's tool table.

## Unreleased - Cleanup, modkit, undocumented work recorded (on 6.10.0)

Housekeeping after the owner's in-game test. `mod_version` not bumped.

- **Recorded (landed earlier without an entry, owner-tested):**
  - Brass funnel and brass belt funnel (hand-off B2): `BrassFunnelBlock`, `FunnelBlockEntity.supportsFiltering()`
    on for brass, blocks / item / assets / recipe (electron tube + brass ingot + dried kelp).
  - Natural stones and palettes: `content/decoration/palettes/AllPaletteBlocks` registers asurine, crimsite,
    limestone, ochrum, scoria, scorchia, veridium with cut / polished cut / cut bricks / small bricks (stairs, slab,
    wall), layered and pillar (~250 blocks, explicit ids, `ofFullCopy` properties as in Create), creative tab, all
    assets, loot, Create's crafting and stonecutting recipes, crushing and recycling recipes (asurine, crimsite,
    ochrum, veridium). Not yet: connected textures (layered / pillar), stone worldgen, vanilla-stone palettes.
- **Fixes found by modkit:** `crushing/veridium` and `veridium_recycling` named `create:copper_nugget` (does not
  exist; those recipes failed to load) -> `minecraft:copper_nugget`; added Create's
  `textures/block/belt/brass_belt_casing.png` (12 belt casing models referenced it).
- **Tooling:** `tools/modkit/` added (owner's static checker / porting kit, see `tools/modkit/MODKIT.md`), with
  `modkit.json` and project rules `modkit_rules.json` at the repo root. Additions to the kit:
  - `api TYPE [--grep RE] [--inherited] [--fields]`: member signatures of any indexed MC / NeoForge / project type
    (instead of reading the source file).
  - `brief`: project snapshot (versions, registry counts, recipe types, ref content still missing, git, changelog).
  - `refdiff FILE`: port vs Create diff, code only (imports, comments, whitespace ignored).
  - `install DIR [--rm]`: merges a staged resource tree (files + lang keys) into the project.
  - `port-assets` / `port-data` take `--out DIR` (stage into a hand-off folder; files the project already has are
    skipped).
  - `env_defaults` in `modkit.json` (no exports needed with the usual source layout); registry scan follows helper
    methods (`cube(root, "cut_asurine")`, `encasedShaft("brass", ...)`); `sig` understands `x instanceof Foo name`
    pattern variables (3 false NO_MEMBERs gone); `port-data --copy` crash with nothing to copy fixed.
  - 20 port-specific `xform` rules / review flags learned in this port (`modkit_rules.json`).
- **Removed:** `tools/dev/check_imports.py`, `tools/dev/unused_imports.py` (superseded by `modkit imports`).
- **Docs:** CHANGELOG entries since 6.9.0 moved to the archive; `docs/AGENT_GUIDE.md` rewritten (current status,
  modkit workflow); 26.1.2 API notes moved to `docs/PORTING_NOTES.md`; hand-off README switched to modkit staging,
  finished tasks B1 / B2 removed; README rows updated (brass funnel, palettes, fan / chutes, slipping, inventory
  behaviours).
- **Checks run:** `modkit check`: imports 0, sig 0, assets 0 errors (6 lang warnings: encased cogwheel names built with
  a ternary the scan can't follow), json 0.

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

## Unreleased - Fluid pipes, mechanical pump and fluid tank (6.8.0)

Create's fluid transport: pipes, glass and encased pipes, the mechanical pump and the multiblock fluid tank.
`mod_version` 6.7.2 -> 6.8.0. Nothing here is compiled.

- **Network** (`content/fluids`): `FlowSource`, `PipeConnection` (pressure / flow / network layers),
  `FluidTransportBehaviour`, `FluidNetwork`, `FluidPropagator`, `OpenEndedPipe`, `FluidReactions` with Create's
  `api/event/PipeCollisionEvent`, `FluidFX`, `pipes/VanillaFluidTargets`. Same algorithms as Create.
- **Pipes** (`content/fluids/pipes`): `FluidPipeBlock`, `FluidPipeBlockEntity`, `AxisPipeBlock`, `IAxisPipe`,
  `GlassFluidPipeBlock`, `StraightPipeBlockEntity`, `EncasedPipeBlock` (encasing registered with
  `EncasingRegistry`), `FluidPipeBlockRotation`, `TransparentStraightPipeRenderer`, `FluidPipeRenderer`.
- **Pump** (`content/fluids/pump`): `PumpBlock`, `PumpBlockEntity`, `PumpRenderer`; stress impact 4.
- **Tank** (`content/fluids/tank`): `FluidTankBlock`, `FluidTankBlockEntity`, `FluidTankItem` (layer placement),
  `FluidTankRenderer`; multiblocks through Create's `api/connectivity/ConnectivityHandler` and
  `foundation/blockEntity/IMultiBlockEntityContainer`.
- **Shared:** `foundation/fluid/SmartFluidTank` (Create's, on the transfer API), `FluidHelper` gains Create's
  `tryFillItemFromBE`, fill / empty sounds, still / flowing conversion, `isWater` / `isLava` / `isTag`,
  `copyStackWithAmount`, `hasBlockState`; `FluidRenderer.renderFluidStream`; `foundation/lib/data/WorldAttached`
  (Catnip replacement); `AllShapes.PUMP` / `EIGHT_VOXEL_POLE`; partials `mechanical_pump/cog`, `fluid_pipe/casing`
  and the 24 `fluid_pipe/<rim|rim_connector|connection|drain>/<side>` attachments; config `fluids` group
  (`fluidTankCapacity`, `fluidTankMaxHeight`, `mechanicalPumpRange`, `pipesPlaceFluidSourceBlocks`).
- **Data:** blockstates (Create's generated multiparts), models, textures, item models, loot (glass / encased pipe
  drop a pipe), pickaxe tag, lang, recipes (pipe: copper sheets + ingot; pump: cogwheel + pipe; tank: copper sheets +
  barrel).
- **Port changes for 26.1.2:**
  - Transfer API everywhere. `FluidNetwork` moves fluid in two transactions (measure, then commit) instead of
    Create's SIMULATE / EXECUTE pair; inserting into the same handler twice needs no bookkeeping. The open end's
    handler journals what it will do and only changes the world when the transaction commits.
  - `neighborChanged` no longer says which neighbour changed: straight pipes, encased pipes and pumps react in
    `updateShape` (`FluidPropagator.validateNeighbourChange` takes the side and the neighbour's state now).
  - Block removal runs before the block entity goes (`preRemoveSideEffects`): pipes / pumps update the network
    there, tanks split the multiblock there.
  - Rim / drain / connection attachments and the junction casing are drawn by the pipe, glass pipe and pump
    renderers (cached, re-checked twice a second) instead of Create's `PipeAttachmentModel` model data.
  - Pipes, pumps and tanks tick on both sides (the client animates flows, levels, particles).
  - Particles are vanilla block / dripping particles (Create's fluid particle types are not ported); the spout
    now shares `FluidFX`.
- **Not ported yet:** connected textures (tanks and encased pipes draw a frame per block), the boiler, the creative
  tank, brackets, smart pipe, fluid valve, hose pulley, Create's lava interactions with its own fluids, open-pipe
  effect handlers (potions, water splashing entities), advancements, contraption paths.
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, `check_model_uvs.py` 0, all JSON
  valid; `BlockCapabilityCache`, `StacksResourceHandler` / `FluidStacksResourceHandler`, `SnapshotJournal`,
  `ResourceHandler` insert / extract preconditions, `PipeBlock`, `updateShape` / `neighborChanged`, `LevelChunk`
  removal order, `EnvironmentAttributes.WATER_EVAPORATES`, `SoundActions` read in the sources.
- **To test:** water source - pipe - pump - pipe - tank: the tank fills; pump into a spout over a depot; drain into
  a pipe out to a tank (the drain's tank empties); tank 2x2 and 3x3 (place a layer on a wide tank), wrench windows;
  break a tank of a multiblock (fluid stays in the rest); glass pipe shows the flow, wrench it back; encase a pipe
  with copper casing and wrench it off; open pipe end pours water out / sucks a source up; water and lava meeting
  in a pipe; pump flipped with the wrench reverses the flow; lava into a blaze burner's tank through a pipe.

## Unreleased - Belt-fed horizontal crushing wheels (6.7.2)

`mod_version` 6.7.1 -> 6.7.2. Nothing here is compiled.

- **Missed in Z2:** Create's `BeltCrusherInteractionHandler` (`content/kinetics/belt/transport`) is ported and
  called from `BeltInventory` (after the "no movement" check, where Create calls it). A crushing wheel controller
  directly above a belt segment that faces the belt's direction of travel now takes the item in as it crosses the
  segment's middle; items wait there while the controller is busy, then the results come back out onto the belt
  ahead (the controller's existing output). Before this, items slid underneath untouched.
- **Port changes:** insertion through `ItemUtil.insertItemReturnRemaining` into the controller's
  `ProcessingInventory`; the client only holds the item at the entry point and leaves the insertion to the server.
- To test: Create's standard build (belt, gearboxes, vertical-axis wheels beside the block above the belt, turning
  inward along the belt's direction): items stop under the wheels, get crushed, results continue on the belt.

## Unreleased - JEI for crushing, mixing, compacting, filling and emptying (6.7.1)

`mod_version` 6.7.0 -> 6.7.1. Nothing here is compiled.

- **New JEI categories** (`compat/jei/CreateJEI`): Crushing (crushing wheel; the wheel is also a milling catalyst,
  as it runs milling recipes), Mixing (mixer, basin), Compacting (press, basin), Filling by Spout (spout), Item
  Draining (item drain). Create's lang keys (`create.recipe.crushing`, `mixing`, `packing`, `spout_filling`,
  `draining`, `heat_requirement.*`).
- **`ProcessingCategory`** now lays inputs out in rows of three and outputs in two columns, sized from the
  category's maximum slot counts, shows fluid ingredients (every fluid of the ingredient, at its amount) and fluid
  results, and writes the heat requirement (Heated / Super-Heated, in Create's colours) under the arrow. Existing
  categories keep their old shape.
- **Client sync:** crushing, mixing and compacting recipes are now sent to clients too (JEI only; the machines
  run on the server).
- **Agent guide:** new owner rule 11, JEI categories are added with every new recipe type.

## Unreleased - Spout and item drain (6.7.0)

Create's spout and item drain, with the filling and emptying recipe types. `mod_version` 6.6.1 -> 6.7.0. Nothing here
is compiled.

- **Recipe types** (`content/fluids/transfer`): `FillingRecipe` (`create:filling`, 1 item + 1 fluid -> 1 item, a
  sequenced assembly step) and `EmptyingRecipe` (`create:emptying`, 1 item -> item + fluid), registered in
  `AllRecipeTypes` and synced to clients with the other in-world types. `GenericItemFilling` ported on the transfer
  API (scratch one-slot inventory + item fluid handler in a transaction; glass bottle + water -> water bottle,
  250 mB; containers that only take a full amount, like buckets, report it so the spout waits). `GenericItemEmptying`
  now tries emptying recipes first, as Create (also affects the basin and hand emptying: only when such a recipe
  exists).
- **Spout** (`content/fluids/spout`): `SpoutBlock`, `SpoutBlockEntity` (`SmartFluidTankBehaviour` 1000 mB, fluid
  capability except bottom, `BeltProcessingBehaviour` holding the item for 20 ticks and filling at tick 5),
  `FillingBySpout` (assembly step, then filling recipes, then generic filling), `SpoutRenderer` (tank fluid, stream,
  squeezing nozzle partials `spout/top|middle|bottom`). Item is an `AssemblyOperatorBlockItem` (click a belt / depot
  / basin top to place it two up).
- **Item drain** (`content/fluids/drain`): `ItemDrainBlock`, `ItemDrainBlockEntity` (1500 mB, extraction only, item
  rolls in from a side, empties at the centre, rolls out to the next `DirectBeltInputBehaviour` or drops),
  `ItemDrainItemHandler` (transfer API, one slot per horizontal side, journaled), `ItemDrainRenderer`.
- **Shared:** `foundation/blockEntity/ComparatorUtil` (Create's), `IHaveGoggleInformation.containedFluidTooltip` (on a
  transfer API handler), `AllShapes.SPOUT` / `CASING_13PX_UP`, copper metal block properties, lang.
- **Data:** spout / drain crafting (copper casing + dried kelp / iron bars), blockstates, models (Create's, cutout),
  textures, loot, pickaxe tag; `filling/grass_block`, `filling/blaze_cake`, and `compacting/blaze_cake` (egg, sugar,
  cinder flour -> blaze cake base) so the cake chain works. Create's potion / honey / chocolate / tea filling and
  emptying recipes wait for those fluids.
- **Port changes:** the spout fills on the server only (the client keeps holding and gets the result synced);
  particles are vanilla block particles of the fluid's block (Create's fluid particle is not ported); the spouting
  sound is the vanilla bottle fill (Create's sound files are not ported). Not ported: `BlockSpoutingBehaviour`
  (cauldrons and blocks below the spout), advancements, belt funnels, contraption paths.
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, `check_model_uvs.py` 0, all JSON
  valid; transfer API (`BucketResourceHandler`, `ItemAccessResourceHandler`, `SnapshotJournal`), `FluidType`,
  `SizedFluidIngredient`, `FluidIngredient.fluids`, `PotionContents.createItemStack`, `Level.addAlwaysVisibleParticle`
  read in the sources; cross-class member access checked by hand. To test: the spout has no hand interaction
  (as in Create, it is fed by pipes or a tank above, neither ported yet), so fill it with
  `/data merge block <spout> {Tanks:[{TankContent:{id:"minecraft:water",amount:1000}}]}` (the tank level shows once
  it changes); over a belt / depot it fills dirt -> grass and empty buckets / bottles; lava fills blaze cake bases; item drain: belt water buckets into it, empty buckets come
  out the far side, tank fills, comparator; throw an item on a drain; break a drain holding an item; goggles on both.

## Unreleased - Compile fix after the merge pass (6.6.1)

- `AllShapes`: `HEATER_BLOCK_SHAPE` and `HEATER_BLOCK_SPECIAL_COLLISION_SHAPE` restored (Create's boxes). The base
  tree's burner used them but its `AllShapes` had lost them; the liquidburner tree still had them.
- `FilteringBehaviour`: `displayClientMessage(text, true)` -> `sendOverlayMessage(text)` (26.1.2 name).

## Unreleased - Merge pass: three agent trees folded into main (6.6.1)

Three trees from other agents were merged onto main (2578407). `mod_version` 6.6.0 -> 6.6.1. Nothing here is compiled.

- **Base: the "6.6.0 crushing wheel and materials" tree.** It already contains every main commit up to the belt item
  light fix, plus L4 compacting, L2c recipe filter, L5 blaze burner and heat, Z1 zinc, the L5 follow-up, the L5b
  merge pass (6.5.2) and Z2 crushing wheels with the crushed raw metals, cinder flour, powdered obsidian,
  `foundation/damageTypes` and the `hurtServer` fix in `AllFanProcessingTypes`. Checked against main file by file:
  only additions, nothing of main reverted.
- **Dropped: the other 6.6.0 tree's Z2.** It is an earlier variant of the same crushing wheel pass (32 recipes, no
  crushed metals, damage types or fan fix). Its only extra files, `crushing/asurine_recycling.json` and
  `diorite_recycling.json`, need the `create:stone_types/*` tags that do not exist yet; left out as the base tree's
  Z2 entry already decided.
- **Taken from the liquidburner tree (6.3.2): the Liquid Burner work**, which the 6.5.2 merge pass had not
  included. Ported onto the current burner, not copied over it (that tree's burner predates L5c / L5d):
  `api/data/datamaps/BlazeBurnerFluidFuel`; `BLAZE_BURNER_FLUID_FUEL` added to the existing
  `api/registry/CreateDataMaps` (Create's location; the liquidburner tree had its own second `CreateDataMaps`); the
  fuel tank, `tryConsumeLiquid`, `getFluidFuel`, `getFallbackBurnTime`, `getFluidTank`, `registerCapabilities`
  (registered in `Create`), `fallbackBurnTime` / `tank` saving and the three added lines in `tick` in
  `BlazeBurnerBlockEntity`; `data_maps/fluid/blaze_burner_fuel.json` (lava 20000), fluid tags
  `blaze_burner_fuel/regular` (lava) and `/special` (optional `tconstruct:blazing_blood`);
  `licenses/LiquidBurner-NOTICE.md`.
- **Fix while merging:** `BlazeBurnerBlock.useItemOn` fills the tank from a container of fuel fluid, and now also
  claims the click on the client (same fix as the basin), so a bucket of fuel fluid does not also place its fluid in
  the world. Only containers holding a fuel fluid are claimed; a water bucket still places water as before.
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, `tools/check_model_uvs.py` 0
  out-of-range, all JSON valid; `FluidStacksResourceHandler` / `StacksResourceHandler` (`serialize`,
  `deserialize`, `set`, `onContentsChanged`), `ResourceHandler.size` and `FluidUtil.interactWithFluidHandler` read in
  the NeoForge sources. To test: everything in the Z2 entry below; a lava bucket on a lit burner still burns as item
  fuel and hands the bucket back; add `minecraft:water` to the fluid data map, a water bucket on a lit burner empties
  into it and burns (no water placed); save and reload keeps the tank.

## Unreleased - Phase Z2: crushing wheels (6.6.0)

The crushing wheel and its invisible controller are ported, with the `create:crushing` recipe type and the items
its recipes produce. Built on 6.5.2. `mod_version` 6.5.2 -> 6.6.0. Nothing here is compiled.

- **Wheel and controller** (`content/kinetics/crusher`): `CrushingWheelBlock` (a rotated pillar kinetic block, 8 SU,
  drawn by the standard kinetic renderer from Create's OBJ model, `RenderShape.INVISIBLE` as the water wheels),
  `CrushingWheelBlockEntity` (keeps the controllers beside it right on speed changes and every 20 ticks, no drops
  flying from crushed mobs), `CrushingWheelControllerBlock` / `CrushingWheelControllerBlockEntity` (the logic below),
  `CrushingRecipe` (`create:crushing`, up to 7 results). Controller rules are Create's: two wheels two blocks apart on
  the same axis, turning in opposite senses, make a valid controller whose facing is the output side; entities inside
  are caught (not creative players, not players on peaceful), items are pulled in and processed at a speed that
  follows the wheel speed (the whole stack, `rolls` per item), results go to a belt or an inventory in front, or are
  thrown out with the facing's speed (up wards harder); mobs are held and hurt (`crushingDamage`, default 4, new
  server option) until dead, and their drops stay where they died. Hoppers and chutes can insert (not extract)
  through the item capability. Crushing recipes are tried first, then milling recipes.
- **`ProcessingInventory`** (`content/processing/recipe`): Create's 32-slot processing inventory on the transfer API
  (insert only into an empty inventory's slot 0, never extract, insertion callback only for outside inserts, saves
  `ProcessingTime` / `RecipeTime` / `AppliedRecipe`).
- **26.1.2 adaptations:** `onRemove` -> `affectNeighborsAfterRemoval` / `preRemoveSideEffects` (contents drop);
  `entityInside` and `updateShape` new signatures; `AllBlocks.X.has(state)` -> `state.is(block)`;
  `Direction.getNearest` -> `getApproximateNearest`; the controller block overrides `getTicker` so the block entity
  ticks on both sides (IBE's ticker is server only, but a player's pull is client-authoritative); the entity's
  "just released" mark (`BypassCrushingWheel`) is an int array in its persistent data instead of an NBT block pos;
  the mob UUID is saved as a string.
- **Damage:** new `foundation/damageTypes` (`AllDamageTypes.CRUSH`, `CreateDamageSources.crush`), datapack damage type
  `create:crush` (bypasses armor, tag updated) and death messages. **Fix in existing code:** 26.1.2 has no
  `Entity.hurt(DamageSource, float)`; `CreateDamageSources.hurt(entity, source, amount)` wraps `hurtServer` and the
  three fan calls in `AllFanProcessingTypes` (lava, smoke, water on endermen / snow golems / blazes) use it now.
  They would not have compiled before.
- **Items:** nugget of experience (`ExperienceNuggetItem`: right-click turns the stack, or one when sneaking, into XP
  orbs, 3 points each), crushed raw iron / copper / gold (with smelting, blasting and washing recipes, the
  `crushed_raw_materials` tag, crushed gold is piglin loved), cinder flour, powdered obsidian. Textures from Create.
- **Recipes:** 51 of Create's 83 crushing recipes, converted to the 26.1.2 ingredient format (`"item"` -> plain id,
  `"tag"` -> `"#tag"`) and with Create's copper nugget replaced by vanilla's (26.1.2 has one). Held back: the
  ores and raw blocks of metals this port does not have (aluminum, lead, nickel, osmium, platinum, quicksilver,
  silver, tin, uranium: 25 recipes) and everything about asurine, crimsite, ochrum, veridium (their items, and the six
  `*_recycling` recipes that need the `create:stone_types/*` tags) until those stones exist.
- **Port change, flagged:** Create crafts the wheel with a 5x5 mechanical crafting recipe; there is no mechanical
  crafter yet, so `crafting/kinetics/crushing_wheel.json` is a 3x3 stand-in (6 andesite alloy, 2 planks, 1 stone, two
  wheels). Replace it when the crafter lands.
- **Not ported:** the crushing sound (`SoundScapes`), the two advancements, the wheel's per-wheel render bounding box
  (the renderer's inflated box is used), the schematic and ponder bits.
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, all JSON valid; method signatures
  read in the 26.1.2 / NeoForge sources: `DirectionalBlock`, `Block.entityInside` / `updateShape` /
  `affectNeighborsAfterRemoval`, `Entity.hurtServer`, `ItemStacksResourceHandler`, `ValueInput.getFloatOr` /
  `getStringOr`, `CompoundTag.getIntArray`, `ExperienceOrb`, `Item.use`. Things to test: build two wheels two blocks
  apart on one axis, drive them in opposite senses (the controller appears invisible between them; it is `valid`
  only then); drop iron ore between them: crushed iron, experience nuggets and cobblestone come out of the facing
  side; stand a mob between them; a belt under a downward controller takes the items; wool, tuff and blaze rods
  crush; right-click a nugget of experience.

## Unreleased - Merge pass: the L5b branch folded into 6.5.1 (6.5.2)

Three trees existed for the blaze burner: the 6.5.1 tree (L5 complete, zinc, spawner capture, handler, fuel data
maps), the separate L5a / L5b branch (6.3.0 / 6.3.1: burner block, heat plumbing, block entity with fuel, built from
6.2.0 without the L2c filter) and an unfinished L5 plan. They were compared file by file and merged into one tree
on top of 6.5.1, which already contains the L2c filter files byte for byte. `mod_version` 6.5.1 -> 6.5.2. Nothing
here is compiled.

- **Result of the comparison:** every burner file of the L5b branch is a subset of the 6.5.1 one. L5b has no file
  that 6.5.1 lacks, and 6.5.1 adds the renderer, lit burner, blaze item capture, goggles, head animation and
  particles, the egg / splash handler, fuel data maps, the fan checks, the `fan_transparent` / catalyst / passive
  heater tag entries (including the lit burner) and the `blaze_cake` in the special fuel tag. The heat plumbing
  (`HeatCondition.testBlazeBurner(HeatLevel)`, `visualizeAsBlazeBurner`, `BasinBlockEntity.getHeatLevel(Of)` with the
  per-tick cache and `create:passive_boiler_heaters`, `BlockHelper.isNotUnheated`) is the same logic in both.
- **Kept from 6.5.1 over L5b:** `BlazeBurnerBlock.tryInsert` with the fuel container handed back through
  `leftover[0]` (L5b returned an `InsertResult` record; same behaviour, and nothing else calls either), the burner
  block entity with `Goggles`, the data-map-first fuel lookup, and the passive heater tag constant living in
  `BasinBlockEntity`.
- **Taken from L5b:** Create's `FakePlayer` rule. `BlazeBurnerBlock.useItemOn` now passes
  `forceOverflow = !(player instanceof FakePlayer)`, so a deployer or other fake player cannot top regular fuel up
  past the 500 tick threshold, as in Create; every real player still can. 6.4.0 had dropped this rule.
- **Audit of heat consumers (what L5e would add):** Create has six heat-requiring recipes. Present: `lava_from_cobble`
  (superheated). Missing, each for a reason outside this pass: `honey`, `tea`, `chocolate`, `chocolate_melting`
  (need Create's honey / tea / chocolate fluids and the chocolate bar; the port has no fluid registry beyond what
  vanilla provides) and `brass_ingot` (needs the brass ingot, which comes with the brass stage). Potion mixing
  recipes (`PotionMixingRecipes`) also need the potion fluid. None of them needs more burner code: once the fluids or
  brass exist the recipes only have to be added with `"heat_requirement": "heated"`.
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean on the merged tree.
- **Next:** with Phase L and the zinc materials done, the open items are the crushing wheels (Z2, which also unlock
  the zinc crushing recipes), the brass stage (with `brass_ingot`), the fluid registry for honey / tea / chocolate
  (with the three heated mixing recipes) and the list / attribute filter items (L2c-2). First, though, the whole tree
  needs a `./gradlew runClient` compile pass: nothing since phase G has been compiled.

## Unreleased - L5 follow-up: spawner capture, burner handler, fuel data maps (6.5.1)

Done with the NeoForge 26.1.x sources available, which also let the import check run fully. `mod_version` 6.5.0 ->
6.5.1. Nothing here is compiled.

- **Import check:** 0 unresolved against the 26.1.2 and NeoForge sources. The NeoForge calls used by 6.4.0 / 6.5.0
  were read in the sources: `DeferredRegister` `registerBlock` / `registerItem` / `registerSimpleItem` /
  `registerSimpleBlockItem` overloads, `add_features` biome modifier (`biomes`, `features`, `step`), and the
  furnace-fuel data map feeding `level.fuelValues()` (so `burnDuration` sees data-map fuels).
- **Spawner capture:** right-clicking a spawner with an empty burner takes a blaze out when any spawn entry is
  capturable (`create:blaze_burner_capturable`). Create reads the private spawn potentials; here the spawner is
  saved to a temporary tag through its public `save` and read back with `SpawnData` codecs (potentials first, the
  next spawn data when there are none).
- **`BlazeBurnerHandler`:** a thrown egg is eaten as +80 burn time (not on superheated or creative burners); a
  splash of water extinguishes lit burners around the impact. Port change: vanilla's eating sound, as Create's
  `blaze_munch` is not ported.
- **Fuel data maps:** `BlazeBurnerFuel` and `CreateDataMaps` (`regular_` / `superheated_blaze_burner_fuels`) restored
  as Create has them, registered on the mod bus; the burner reads them first, then the tags, then furnace fuel.
  `data/create/data_maps/item/superheated_blaze_burner_fuels.json` (blaze cake, 3200) and
  `data/neoforge/data_maps/item/furnace_fuels.json` (blaze cake 6400, creative cake max).
- **Lit burner:** also put out by any tool with the `create:extinguish_flame` item ability.
- **Still not done:** stock keeper / train hat, contraption movement, fluid tank above the burner, blaze cake
  recipes (cinder flour, filling).
- **Things to test:** empty burner on a blaze spawner; throw an egg at a lit burner; throw a splash water potion
  next to a lit burner; a blaze cake as fuel superheats and is also a furnace fuel.

## Unreleased - Phase Z1: zinc (6.5.0)

Zinc materials, worldgen and their recipes. Crushing wheels (Z2) are the other half of the planned zinc stage and
are not started. `mod_version` 6.4.0 -> 6.5.0. Nothing here is compiled.

- **Blocks and items:** `zinc_ore`, `deepslate_zinc_ore`, `raw_zinc_block`, `zinc_block`; `raw_zinc`, `zinc_ingot`,
  `zinc_nugget`, `crushed_raw_zinc`. Create's models, textures, blockstates and loot tables; Create copies vanilla
  gold / iron block properties, here the values are written out (ore 3/3, deepslate ore 4.5/3, blocks 5/6).
  Tags: `c:` ores, ingots, nuggets, raw materials and storage blocks for zinc, `create:crushed_raw_materials`,
  mineable with a pickaxe, needs an iron tool, zinc block as a beacon base.
- **Worldgen:** `create:zinc_ore` configured and placed feature (8 veins of 12, y -63 to 70) added to the overworld
  by a NeoForge biome modifier. Port change: Create's `create:config_filter` placement (the config switch) is not
  ported, so zinc cannot be turned off in config yet.
- **Recipes** (ingredients rewritten to the 26.1.2 string form): smelting and blasting from ore, raw ore and crushed
  ore; raw zinc and nugget / ingot / block compacting and decompacting; andesite alloy from zinc (crafting and
  mixing); splashing crushed raw zinc.
- **Not done:** the crushing recipes (zinc ore, raw zinc, raw zinc block) wait for the crushing wheel and
  `create:crushing`; the experience nugget item; brass; the copycat stonecutting recipes. Millstone milling of
  raw zinc was not added (Create has no such recipe).
- **Checks run:** import check (only NeoForge imports unresolved), unused imports clean, JSON valid. To test: zinc
  generates underground in a new world (check the biome modifier loads: /locate-free, just dig at y 0 to 60);
  ore drops raw zinc, silk touch drops the ore, fortune works; iron pickaxe needed; furnace and blast furnace
  recipes; nugget / ingot / block crafting; andesite alloy from andesite plus zinc nuggets, by hand and in the mixer;
  splashing crushed zinc gives nuggets.

## Unreleased - Phase L5: the blaze burner and heat (6.4.0)

The blaze burner is ported, so heated and superheated basin recipes can run. Built on the 6.3.0 tree.
`mod_version` 6.3.0 -> 6.4.0. Nothing here is compiled; the NeoForge sources were not available for this pass, so
only Minecraft 26.1.2 signatures were checked (the import checker's remaining unresolved imports are all NeoForge).

- **Burner:** `BlazeBurnerBlock` (with `HeatLevel`: none, smouldering, fading, kindled, seething; state `blaze`),
  `BlazeBurnerBlockEntity` (block entity id `blaze_heater`; save keys `fuelLevel`, `burnTimeRemaining`,
  `isCreative`, `Goggles`), `BlazeBurnerBlockItem` (empty burner captures a blaze entity), `LitBlazeBurnerBlock`
  (flint and steel on an empty burner; soul sand turns the flame soul; a shovel extinguishes), `BlazeBurnerRenderer`
  (head bob, goggles, rod rings, scrolling flame; no Flywheel). Models, textures, blockstates, loot, tags and the
  empty burner crafting recipe are copied from Create; blaze cake base, blaze cake and creative blaze cake are
  items only.
- **Heat:** `HeatCondition.testBlazeBurner` now takes `HeatLevel`. `BasinBlockEntity.getHeatLevel` reads the block
  below (cached per tick); lit campfires, fire, lava and magma count as smouldering through
  `create:passive_boiler_heaters`. The burner notifies the basin above when placed or its heat changes.
  `BlockHelper.isNotUnheated` added. Fan blasting, smoking and haunting get Create's burner checks back, and the
  burners are in the fan catalyst and `fan_transparent` tags.
- **Port differences:** superheated fuel is the item tag `create:blaze_burner_fuel/special` (the blaze cake), not
  Create's data map; normal fuel is the level's vanilla `FuelValues`; any player may overflow-feed (no `FakePlayer`
  rule); the lit burner is put out by a shovel only (no `ItemAbility`).
- **Not done:** stock keeper and train hat, contraption movement, fluid tank above the burner, capturing a blaze
  from a spawner (spawn potentials are private in 26.1.2), the egg-feeding and splash-extinguishing handler,
  blaze cake recipes (need cinder flour and filling).
- **Checks run:** import check (only NeoForge imports unresolved), unused imports clean, JSON valid. Things to test:
  craft or find an empty burner, flint and steel it, shovel it out; right-click a blaze with an empty burner;
  feed coal (kindled), a blaze cake (seething); heat shows on a basin below a mixer, so a heated recipe runs and a
  superheated one only with a cake; goggles on and off the blaze; the flame and rods render; the item models in
  hand and in the inventory; fans over a burner.

## Unreleased - Phase L2c: the basin recipe filter (6.3.0)

`FilteringBehaviour` is ported and the basin has its recipe filter: right-click a side of a basin with an item and
only recipes whose result is that item (or that fluid) run there; an empty hand clears it. Built on the 6.2.0 tree
(L4 compacting). `mod_version` 6.2.0 -> 6.3.0. Nothing here is compiled.

- **`FilteringBehaviour`** (`foundation/blockEntity/behaviour/filtering`), Create's API: `withCallback`,
  `withPredicate`, `forRecipes`, `forFluids`, `onlyActiveWhen`, `showCount` / `showCountWhen`, `setFilter`,
  `getFilter`, `test(ItemStack)` / `test(FluidStack)`, `isRecipeFilter`, the label / tip texts, and the amount board
  (`createBoard`, up to / exactly, `netId() == 1`) for slots that show a count. Saved under Create's keys `Filter`,
  `FilterAmount`, `UpTo` (the stack with `ItemStack.OPTIONAL_CODEC`). It is a `ValueSettingsBehaviour`, so the
  existing hold-right-click machinery (input handler, `ValueSettingsClient`, `ValueSettingsPacket`) drives it
  unchanged: a short click runs `onShortInteract` (sets or clears the filter on the server, with Create's two sounds
  and the "invalid item" message when a `withPredicate` rejects it), holding opens the board when the count is
  visible. The wrench is excluded from short clicks (the mechanical arm will be too, once ported).
- **`FilterItemStack`** (`content/logistics/filter`): plain-item filters only. Items match by item, components
  ignored (components too with `matchNBT`); fluids match the fluid a filter item holds when emptied
  (`GenericItemEmptying`, resolved once), so a lava bucket filters lava. An empty filter passes everything.
  `ItemHelper.sameItem` added.
- **Basin:** `BasinBlockEntity` adds the filtering behaviour (`BasinValueBox`: upper part of each horizontal side,
  as Create), `getFilter()`, clears it in `clearContent`, and when spouting into a block with its own non-recipe
  `FilteringBehaviour` only inserts items that pass it (Create's `tryClearingSpoutputOverflow`).
  `BasinRecipe.match` tests the filter in the matching pass only (never when applying): the first item result must
  pass it, or the first fluid result for a recipe with no item results, as Create. 26.1.2 has no `getResultItem` on
  crafting recipes, so a shapeless / 2x2 / 3x3 crafting recipe is tested on `assemble` of the consumed items.
  Changing the filter marks the basin changed, so the operator above rechecks its recipe.
- **Client:** `FilteringRenderer` (same approach as `ScrollValueRenderer`, no Catnip outliner): while looking at a
  block with a filter slot it draws Create's outline frame on the slot under the cursor (6 px with an item, 4 px
  empty), the amount label for slots with a count, and the tip above the hotbar; `FilteringRenderer.Slots` draws the
  filter item itself into every active side of the block (within the new client option
  `logistics.filterItemRenderDistance`, default 10) and `BasinRenderer` uses it. `ScrollValueRenderer` exposes its
  outline and count-text helpers for this. `CreateLang.translatedOptions` added; lang keys for the filter texts.
- **Not in this step (L2c-2 and later):** the list filter and attribute filter items with their menus / screens and
  package filters (`FilterItem`, `ListFilterItemStack`, `AttributeFilterItemStack`; `FilterItemStack.isFilterItem()`
  is always false until they land, so the refund / drop-on-break paths are in place but idle), `SidedFilteringBehaviour`,
  clipboard copy / paste, the schematic item requirement, the checkered face texture and the chasing outline, flat
  item rendering for contraption controls. Create's `isSafeNBT` has no equivalent in this port.
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, lang JSON valid; the 26.1.2 / NeoForge
  signatures used (`ValueInput.getIntOr` / `getBooleanOr`, `ValueOutput.store` / `putBoolean`,
  `ItemModelResolver.updateForTopItem`, `ItemStackRenderState.usesBlockLight`, `BlockTags.BUTTONS`,
  `FluidStack.isSameFluidSameComponents`) were read in the sources. Things to test: right-click a basin side with
  an item and it shows on all four sides; with a mixer / press above, a basin holding ingredients for two recipes
  only runs the one making the filtered item (try iron ingots + the press: an iron block filter runs, a stick filter
  does not); an empty hand clears the filter; a bucket of lava as filter lets only lava-producing recipes run;
  the filter survives a world reload and is synced to a second client; breaking the basin and `/clear`-ing its
  contents resets it; the hover frame and the tip appear when looking at a side slot; spouting into a funnel-less
  inventory still works (no target filter); the item disappears beyond 10 blocks.

## Unreleased - Phase L4: compacting (6.2.0)

The mechanical press now compacts: with a basin two blocks below it, it presses the basin's contents and applies
the first matching recipe. `mod_version` 6.1.1 -> 6.2.0. Nothing here is compiled.

- **`MechanicalPressBlockEntity` is a `BasinOperatingBlockEntity`** (as in Create; before it was a plain kinetic
  block entity): `tryProcessInBasin` (applies the recipe, then queues the remaining ingredients as particles),
  `onPressingCompleted` (start another stroke if the same recipe still matches and the basin can take outputs,
  otherwise recheck), `startProcessingBasin` (`PressingBehaviour.start(Mode.BASIN)`, not while a stroke is past
  its halfway point), `onBasinRemoved`, `isRunning`, `getRecipeCacheKey`. The world, depot and belt processing
  paths are unchanged.
- **Which recipes the press runs** (`matchStaticFilters`): `create:compacting` recipes, and crafting recipes that
  are a 2x2 or 3x3 of one ingredient (`canCompress`), unless the id ends in `_manual_only`. `canCompress` moved to
  the press as in Create and checks the new config `allowShapedSquareInPress` (in the `kinetics` section next to
  `allowShapelessInMixer`, which is also where that flag lives in this port; default true; when false the press
  skips those recipes and the mixer takes the shapeless ones again). The mixer's public `canCompress` now
  delegates to the press, so its signature is unchanged. Crafting recipes go through `BasinRecipe` (L2d) like the
  mixer's shapeless ones: ingredients from `placementInfo()`, result from `assemble`.
- **`PressingBehaviour` basin mode:** at the bottom of the stroke (`runningTicks == CYCLE / 2`) it calls
  `applyOnBasin` (server only: `tryProcessInBasin(false)`, then `sendData`); the loose-item scan is skipped when a
  basin is two blocks below; the client spawns Create's compacting burst (`makeCompactingParticleEffect`, 20 item
  particles thrown up out of the basin) for the particle items. The head travel of `Mode.BASIN` (22/16) was
  already in the renderer.
- **`CompactingRecipe`** + `AllRecipeTypes.COMPACTING` (`create:compacting`): a `BasinRecipe` like mixing, so it
  supports item and fluid ingredients, fluid results and a heat requirement (heat is 0 until the blaze burner, L5).
- **Recipes ported** (Create's compacting data, in the port's ingredient format): andesite, diorite and granite
  from 2 flint + gravel / calcite / red sand + 100 mB lava, and ice from 9 snow blocks. Skipped: blaze cake
  (needs the blaze burner and cake dough), chocolate and honey (Create fluids not ported).
- **Not in this step:** JEI categories for mixing and compacting (no basin category exists yet), the press's
  advancement and track counter, Create's recipe trie (as in L2d), the recipe filter (L2c).
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, JSON valid. Things to test: a basin
  with 9 iron ingots under a powered press makes an iron block (and 4 ingots do nothing; the 2x2 recipes need 4
  of the same); 2 flint + gravel + 100 mB lava gives andesite; the press keeps pressing while ingredients remain;
  removing the basin stops it; a belt or depot under the press still works; `allowShapedSquareInPress=false`
  stops the crafting-recipe compacting.

## Unreleased - Wrench-rotated kinetic blocks rejoin the network (6.1.1)

- **Bug:** wrenching a gearbox from the Y axis to the horizontal one (gearbox <-> vertical gearbox) left it
  disconnected: it stopped turning, passed nothing on, and stayed that way. Any kinetic block rotated in place by
  the wrench to a different axis had the same problem.
- **Cause:** `KineticBlockEntity.switchToBlockState` clears the block entity's source and network before the
  state change and relies on `tick()` calling `attachKinetics()` afterwards, which only happens while `updateSpeed`
  is true. The block entity survives a state change of the same block, and `attachKinetics()` sets `updateSpeed`
  to false, so nothing set it back. `KineticBlock.onPlace` only wrote `preventSpeedUpdate`, which nothing reads.
- **Fix:** `KineticBlock.onPlace` sets `updateSpeed = true` when the old and new state of the same block are not
  kinetically equivalent, so the next tick re-attaches and propagates into the block with its new connections.
  Equivalent changes (for example an encased cogwheel's shaft-end toggle) are unaffected.
- Checked against this repo's code only (the Create and NeoForge reference sources were not in the uploads), so
  vanilla's handling of a same-block state change and the original Create code were not compared. Not compiled.

## Unreleased - Merge of the basin pass and the fix pass (6.1.0)

Combined `creating-minamalism-main` (L2a basin) with `creating-minamalism` (hydro dam placement / wrench mirror and the
crash, depot, goggles, recipe and compile fixes below). The two sets touch different files; the only shared file is
`AllItems.java` (basin item line and the `HydroDamBlockItem` registration). `mod_version` bumped 6.0.12 -> 6.1.0.
Not compiled.

## Unreleased - Phase L2a: the basin (storage and output)

First of four L2 steps (L2a basin core, L2b renderer, L2c recipe filter, L2d operator and `BasinRecipe`
matching). The basin now exists, stores things, takes items and fluids and delivers outputs; nothing processes
yet and it has no renderer, so its contents are only visible through goggles (and the comparator).
Owner's rule for this and later passes: where it helps, the port may add to base Create behaviour as long as the
public method names and signatures that third-party addons call stay the same. Nothing in this pass changes an
existing signature; the additions are new helper methods only (`ItemHelper.calcRedstoneFromInventory`).

- **`BasinBlock`** (port of Create's): `facing` hopper property (DOWN = own output buffer, horizontal = spouts to
  that side), shapes (`AllShapes.BASIN_BLOCK_SHAPE` / `BASIN_RAYTRACE_SHAPE` / `BASIN_COLLISION_SHAPE`, which item
  entities use so they fall in), items thrown onto it land in the input slots, comparator output from the
  input inventory, wrench (`onWrenched`) picks the spout side / disables a side, and `canOutputTo` allows free
  space next to the basin with a belt (or other direct belt input) below it. Player interaction: held bucket or any
  fluid item (`FluidHelper.tryEmptyItemIntoBE`, `FluidUtil.interactWithFluidHandler`, `GenericItemEmptying`),
  sponge drains all tanks, empty hand returns every item to the player (`useWithoutItem`).
- **`BasinBlockEntity`**: `inputInventory` / `outputInventory` (9 slots, stacks up to 99 even for non-stackable
  items), `inputTank` / `outputTank` (`SmartFluidTankBehaviour`, 2 tanks of 1000 mB each; output tanks refuse
  outside insertion), `DirectBeltInputBehaviour` for belts, capabilities `Capabilities.Item.BLOCK` (input +
  output combined) and `Capabilities.Fluid.BLOCK` (output + input combined) through `CombinedResourceHandler`.
  Output handling as in Create: `acceptOutputs` (simulate or execute), spout buffers (`Overflow`,
  `FluidOverflow`) retried every tick into the target inventory / tank (`tryClearingSpoutputOverflow`), and
  `updateSpoutput` re-targeting (including moving buffered outputs to the new side). `getTanks`, `getInvs`,
  `getTotalFluidUnits` are there for the renderer. Goggles show the basin contents. Same save keys as Create
  (`InputItems`, `OutputItems`, `PreferredSpoutput`, `DisabledSpoutput`, `Overflow`, `FluidOverflow`); the lists
  are codec-encoded instead of NBT lists.
- **`SmartInventory`** (new, foundation.item): Create's class on the transfer API (`ItemStacksResourceHandler`):
  insertion / extraction switches, custom stack size, change callback, and the old stack-style helpers
  (`insertItem`, `extractItem`, `getStackInSlot`, `setStackInSlot`, `getSlots`) as small wrappers over
  transactions. **`BasinInventory`**: one slot per item (unless `packagerMode`), notifies the basin on any change.
- **`FluidHelper`** (new, foundation.fluid): `tryEmptyItemIntoBE`, plus `fill` / `drain` helpers that replace
  `IFluidHandler.fill / drain` with a transaction (`SmartFluidTankBehaviour.Tanks` are filled with
  `forceInsert`, as Create's `forceFill`).
- **Assets and data**: textures `basin`, `basin_canal` and models `basin/block`, `basin/block_directional`
  copied from Create (particle texture changed to the basin texture, `industrial_iron_block` is not ported),
  blockstate, item definition, loot table, crafting recipe (7 andesite alloy), lang ("Basin", goggle header,
  millibuckets unit), pickaxe tag, creative tab entry.
- **Not in this step:** renderer, fluid particles and visualized output animations (L2b); recipe filter value box
  on the basin side (L2c); `BasinOperatingBlockEntity`, the `canSurvive` check that forbids a basin under an
  operator, and `BasinRecipe` matching (L2d); funnels (basin never outputs into one); the contraption movement
  behaviour; Create's `InvManipulationBehaviour` fallback (only block item capabilities are used for target
  inventories); `GenericItemFilling` (filling items from the basin uses NeoForge's `FluidUtil`).
- **Checks run:** `check_imports.py` unresolved 0, `unused_imports.py` clean, `check_model_uvs.py` 0 faces out of
  range, JSON valid. Not compiled. Things to test: place a basin, right-click with a water / lava bucket (fills,
  empties back), throw items onto it, empty-hand click returns them, hopper / belt into it, wrench the sides with a
  belt below a neighbouring block, goggles contents, sponge.

## Unreleased - Hydro dam placement, wrench mirror, crash and asset fixes

Hydro dam (port addition, not in Create):

- **Placement:** the cell the player aims at is now the dam's *front*: the downstream bottom cell, where the water
  leaves. The segment extends back towards the player, so the intake (top, upstream) faces the player and the
  outlet (bottom, downstream) faces away. Facing is unchanged (the way the player looks). New
  `HydroDamBlockItem` moves the placement one block back (the master is the upstream bottom cell) and runs the
  normal placement from there; `HydroDamBlock.masterForFront` holds the offset. `AllItems.HYDRO_DAM` is now a
  `HydroDamBlockItem` (same id, model and lang key as before).
- **Housing:** places the same way when it is not clicked onto an existing dam or housing. Clicking a dam or
  housing still places the new housing beside it, lined up cell for cell, as before.
- **Wrench:** right-click on any cell of a dam or housing mirrors the segment front to back along its 2-block depth
  axis (`HydroDamFlip`). Both ends of the footprint swap, so it keeps the same six cells: the master moves one block
  downstream and the facing flips. The old segment is removed without drops (a flowing dam takes its outlet water
  source with it) and the mirrored one is placed in the same cells; a dam starts with `flowing=false` and picks the
  water up again on its next check (within `CHECK_INTERVAL`). If something blocks the new master the old segment is
  put back. Sneak + right-click picks the whole segment up (a dam now implements `IWrenchable`, its structure blocks
  forward to the master like the housing's do). The housing's wrench used to do nothing; this replaces that.
- Not done: no entity check on the five non-master cells when placing (same as before; the master cell is checked
  by vanilla), and a housing placed next to a differently facing dam/housing still snaps to that facing, which can
  move its footprint away from the aimed front.

Fixes from the 2026-12-10 crash report and log:

- **Crash:** `ValueSettingsClient` cached `Minecraft.getInstance()` in a final field when its static `INSTANCE` was
  created during mod construction, when it can still be null. Every render frame then threw
  `NullPointerException: Cannot read field "options" because "this.mc" is null`. It now fetches the instance where
  it is used.
- `data/create/recipe/crafting/kinetics/belt_connector.json`: shaped recipe keys are plain item id strings since
  1.21.2 (`"D": "minecraft:dried_kelp"`), not `{"item": ...}` objects.
- Goggles: `models/block/goggles.json` used an item-atlas texture (`create:item/goggles_model`) with block-atlas
  textures, so the model failed to bake ("Multiple atlases used in model"). It now uses
  `create:block/goggles_model` (a copy of the texture in `textures/block`).
- Depot: loading a saved item that could not be decoded produced an empty `TransportedItemStack`, and
  `BeltHelper.isItemUpright` then threw from `ItemAccess.forStack` ("Expected stack to be non-empty"), so the depot
  lost its contents. `isItemUpright` returns false for empty stacks, and `DepotBehaviour.read` skips empty held and
  incoming stacks.
- Harmless in the same log: "Missing texture references ... particle" on partial models (belt, gauge dial, press
  head, fan propeller); those models have no particle texture and do not need one.

## Unreleased - Belt item light fix

- Items leaving the end of a sloped belt turned dark for a moment: the light was read from one block below (down
  slopes) or above (up slopes) the next belt, because the segment's height kept stepping past the belt's end.
  The height is now clamped to the belt, as `BeltHelper.getPositionForOffset` does. Create has the same formula;
  this is a port fix to a visual glitch (light only, no movement change).

## Unreleased - Phase L2d + L3: basin recipes and the mechanical mixer

- `BasinRecipe` (Create's matching / application): every item ingredient takes one item from a slot, fluid
  ingredients drain from tanks, heat checked, outputs must fit (`acceptOutputs`). On the transfer API: the
  simulation pass counts, the real pass extracts in one transaction. Shapeless crafting recipes use
  `placementInfo()` ingredients and `assemble` on the consumed items (26.1.2 has no `getIngredients` /
  `getResultItem`); remainders from the crafting recipe, or vanilla's default ones for basin recipes. Recipe types
  `create:basin` and `create:mixing` registered.
- `BasinOperatingBlockEntity` (Create's) + `DeferralBehaviour` (`foundation/blockEntity/behaviour/simple`) +
  `foundation/recipe/RecipeFinder` (server recipes passing a machine's static filter, cached per machine kind,
  cleared on datapack sync). No recipe trie (Create's fast lookup). The basin now wakes the machine above when its
  contents change, and spins its ingredients on the client while the mixer stirs.
- Mechanical mixer (`create:mechanical_mixer`, stress 4, medium speed): Create's block, block entity (lower head,
  mix for a speed / duration dependent time, apply, rise or continue), renderer (cog, pole, spinning whisk head on
  `SuperByteBuffer`), whisk item, recipes (mixer, whisk), loot, lang, mining tags. Runs mixing recipes and, with
  `allowShapelessInMixer` (new config, default true), shapeless crafting recipes with more than one ingredient that
  are not 2x2 / 3x3 of one item (those are left to compacting), skipping `_manual_only` ids.
- Mixing recipes ported: andesite alloy, mud (dirt / coarse dirt / rooted dirt + 250 mB water), lava from cobblestone
  (superheated; will not run until the blaze burner, L5). Skipped: brass and zinc andesite alloy (no zinc), and
  recipes needing Create fluids or items not ported (chocolate, honey, tea, dough, cardboard pulp).
- Placement: `AssemblyOperatorBlockItem` (press and mixer) now also targets basins and flat belts, as in Create;
  the press and mixer cannot be placed directly on a basin (Create's `canSurvive`).
- Port changes: no filter yet (L2c, every recipe passes), no heat yet (L5, `getHeatLevel` is 0), no potion brewing,
  no fluid spill particles, no advancement; the mixing sound is played as Create's two vanilla parts; the client
  runs only the mixer's animation half of the tick.

## Unreleased - Basin bucket fix

- Right-clicking a basin with a bucket placed the fluid in the world as well as into the basin: `useItemOn` returned
  early on the client, so the client went on to the bucket's own use. The basin now answers on both sides, as
  Create does: any fluid container (`FluidHelper.isFluidContainer`, the item's `Capabilities.Fluid.ITEM`) and a
  sponge over a non-empty basin are consumed on the client too; the server does the work. A fluid container that
  cannot be used on the basin (e.g. full basin) also does nothing else, as in Create.

## Unreleased - Belt polish: connector preview, item culling

- `BeltConnectorHandler` (Create's, client tick): with a first shaft chosen, dust particles trace the belt to the
  targeted shaft or block, green if it can connect, red if not; the first shaft sparkles when nothing is targeted.
- `BeltRenderer`: items outside the view frustum are skipped (Create's `shouldCullItem`), using the camera render
  state's cull frustum; matters because the controller draws the whole belt.

## Unreleased - Deprecated API cleanup

- Moved off NeoForge-deprecated vanilla overloads: `getCloneItemStack` (seven blocks) now override NeoForge's
  player-aware version; `BlockState.getSoundType()` -> `getSoundType(level, pos, entity)` (casing interactions,
  encasable blocks, press activation sound); `Block.shouldRenderFace(state, neighbour, face)` -> NeoForge's
  level / position overload (gauge dial faces). No behaviour change.

## Unreleased - Phase L2b: basin renderer

- `BasinRenderer` (Create's): fluids as side-by-side boxes (width by share, height eased by total amount), item
  stacks in a ring that spins while the mixer stirs and bobs on fluid, spouted items tumbling out of the canal (or
  into a neighbouring basin). Extract -> state -> submit; items via `ItemModelResolver` (GROUND, as Create).
- `foundation/lib/render/FluidRenderer.renderFluidBox` (Catnip's name, white-room): fluid box textured with the
  fluid's still sprite from vanilla's `FluidModel` and tinted through its tint source (NeoForge
  `FluidTintSource.colorAsStack`), lit at least at the fluid type's light level, on the translucent block sheet.
  No gas inversion (no ported gases).
- `foundation/lib/data/IntAttached` (Catnip's name).
- `BasinBlockEntity`: Create's `ingredientRotation` / `ingredientRotationSpeed`, `setAreFluidsMoving` (for the
  mixer), `visualizedOutputItems` / `visualizedOutputFluids` (recorded when spouting, synced once as
  `VisualizedItems` / `VisualizedFluids`, animated client-side). `BasinBlock` now ticks on both sides, as Create's
  basin does; the client tick only animates.
- Not yet: fluid particles (Create's `createFluidParticles`).

## Unreleased - FluidHelper fill fix

- `FluidHelper.fill` force-inserted into any `SmartFluidTankBehaviour.Tanks` handler, so the basin pushing fluid
  into a neighbour's tanks would have ignored that neighbour's insertion switch (Create's `fill` respects it). `fill`
  now always respects the handler; machine outputs into their own tanks use the new `FluidHelper.forceFill`
  (Create's `InternalFluidHandler.forceFill`). No current caller changes behaviour.

## Unreleased - Hand-off guide and dev checks

- `docs/AGENT_GUIDE.md`: project rules, status, repo map, where the reference sources come from and how to ask
  for them, static checks, 26.1.2 API notes. Linked from the README.
- `tools/dev/check_imports.py`, `unused_imports.py` (scan all sources by default), `ed.py` (edit helpers).
- Compile fix: `SmartFluidTankBehaviour.TankSegment.read` wrote `StacksResourceHandler.stacks` from outside the
  handler subclass (protected); it now goes through `Tanks.loadFluid`.
- Fixes found by a full scan: `BeltRenderer` imported `CameraRenderState` from the wrong package; two unused
  imports in `foundation.lib.data.Couple`.

## Unreleased - Phase L1: fluid foundation

- `ProcessingRecipeParams` / `ProcessingRecipe`: fluid ingredients (`SizedFluidIngredient`) and fluid results
  (`FluidStack`) as in Create (`Either` lists, `getFluidIngredients` / `getFluidResults`, per-type
  `getMaxFluidInputCount` / `getMaxFluidOutputCount`, validated, synced). Existing recipes unchanged.
  Port JSON: a fluid ingredient is NeoForge's sized form `{"ingredient": "minecraft:water", "amount": 250}`
  (`"#c:milk"` for tags) instead of Create's flat `{"type": "neoforge:single", "fluid": ..., "amount": ...}`;
  fluid results are Create's `{"id": "minecraft:lava", "amount": 50}`.
- `foundation/blockEntity/behaviour/fluid/SmartFluidTankBehaviour` on the transfer API: N equal tanks as one
  `FluidStacksResourceHandler` (`Tanks`, index = tank) for `Capabilities.Fluid.BLOCK`; enforce-variety,
  insertion / extraction switches, `forceInsert` / `forceExtract`; smoothed fill level per tank for rendering;
  lazy client sync (8 ticks); Create's save keys.
- `content/fluids/transfer/GenericItemEmptying` (Create's API) through `Capabilities.Fluid.ITEM` on a one-item
  scratch inventory in a transaction (bucket -> empty bucket, simulation-safe). Belts now wash dye with any item
  that empties water, as in Create.
- Player bucket use on fluid blocks will use NeoForge's `FluidUtil.interactWithFluidHandler`;
  `GenericItemFilling` waits for the spout.

## Plan - Phase L: basin, mixer, compacting, heat

Goal: Create's basin processing (mixing, compacting) and heat, the biggest remaining block of Create's main
recipes. K5 (belt slipping) is shelved as flavour. Sub-steps, each pushed on its own:

- **L1 fluid foundation:** fluid ingredients / results in `ProcessingRecipeParams` (Create's `Either` lists,
  NeoForge `SizedFluidIngredient` / `FluidStack`), `SmartFluidTankBehaviour` on the transfer API
  (`FluidStacksResourceHandler`, `Capabilities.Fluid.BLOCK`), bucket / bottle emptying and filling helpers
  (Create's `GenericItemEmptying` / `GenericItemFilling` subset through `Capabilities.Fluid.ITEM`).
- **L2 basin (all done: L2a block / storage / output, L2b renderer, L2c filter (6.3.0), L2d operator and recipe matching):** `BasinBlock` / `BasinBlockEntity` (9-slot item input / output, 2 input + 2 output tanks, transfer
  API capabilities, outputs spouted to the side or kept, wrench to pick the output side, overflow buffer), the
  deferred `FilteringBehaviour` (recipe filter value box), `BasinRenderer` (items, fluid surface),
  `BasinOperatingBlockEntity` and `BasinRecipe` matching.
- **L3 mixer:** `MechanicalMixerBlock` / block entity / renderer, `MixingRecipe`, automatic shapeless mixing.
- **L4 compacting (done, 6.2.0):** press basin mode (hooks already in `PressingBehaviour`), `CompactingRecipe`, automatic
  2x2 / 3x3 packing.
- **L5 heat:** blaze burner (empty / fed / heated / superheated with blaze cake later), `HeatLevel` checks.

Recipes: Create's mixing / compacting data copied where every ingredient exists in the port. Brass needs zinc,
which is not ported (ore, raw / crushed zinc, ingot, worldgen); that is its own phase after L.

## Unreleased - Phase K4: belt casings, covers and slicer

- Andesite casing on belts (right-click with andesite casing, not consumed, as in Create; wrench removes it):
  static block-state models (`belt_casing/andesite/*`, generated as texture overrides of Create's casing models,
  same rotations as Create's blockstate). Port change: Create's `BeltModel` shifts brass casing UVs to andesite
  through model data; here the andesite look is baked into the block state, and brass waits for brass.
- Covers: a horizontal cased belt under a full block shows Create's andesite cover (`isBlockCoveringBelt`,
  updated from `updateShape`), drawn by the belt renderer instead of `BeltModel`.
- `BeltSlicer` (Create's rules): wrench shortens a belt from either end or splits it (uses a connector and shafts
  from the inventory unless creative, items move to the new controllers); a connector on a belt end extends it or
  merges it with a compatible belt (flipping the other belt and its items if needed). Routed from `onWrenched`
  (the port's wrench uses `onItemUseFirst`) and `useItemOn`. No hover outline feedback yet.
- Not ported: brass casing / cover, contraption transforms.

## Unreleased - Phase K2: belt transport

- `transport/BeltInventory` (Create's, `ValueOutput` / `ValueInput`, same keys): items move along the belt, queue
  behind each other, are caught by processing above (press, and the fan through the existing behaviours), and at
  the end go into the next belt / depot (`DirectBeltInputBehaviour`), stop at a solid face, or are ejected.
- `transport/ItemHandlerBeltSegment` on the transfer API (`Capabilities.Item.BLOCK`, one slot per segment, changes
  journalled so aborted transactions leave the belt untouched): hoppers and other mods insert / extract.
- `transport/BeltMovementHandler`: players and mobs ride belts, up and down slopes; belts tick on both sides as in
  Create.
- `BeltBlockEntity`: controller inventory (saved), side / top insertion (`DirectBeltInputBehaviour` with Create's
  callbacks), `TransportedItemStackHandlerBehaviour` for processing, passengers, items ejected when the belt
  breaks or turns vertical / sideways.
- `BeltBlock`: dropped items landing on a belt are picked up, entities are tracked as passengers (riding entities
  get the full collision shape), empty hand takes the items on a segment (`useWithoutItem` in 26.1.2).
- `BeltRenderer`: the controller draws every item on the belt (Create's layout, slopes, stacks, upright items
  facing the camera); its culling box covers the whole belt.
- Port changes: no item shadows or item distance culling yet; no client server-speed correction; funnels,
  tunnels, crushing wheels and packages are skipped until ported; no cardboard-armour stealth.

## Unreleased - Phase K3: belt rendering

- `BeltRenderer` (Create's non-Flywheel path on the extract -> state -> submit pipeline): top and bottom belt
  partials per segment (diagonal belts one model), Create's transforms, scrolling texture via
  `SuperByteBuffer.shiftUVScrolling` with Create's scroll maths, dyed belts (16 colours), rotating pulleys on
  start / end / pulley segments. First user of `foundation.lib` rendering.
- `AllSpriteShifts` (belt entries, same pairs as Create), belt partials in `AllPartialModels`, dyed scroll
  textures.
- Port change: scroll and pulley angle use the port's kinetic render time (game time), as the other renderers
  do, so the belt stays in step with its shafts.
- Not yet: items on the belt (drawn with K2), casings and covers (K4).

## Unreleased - Phase K1: mechanical belt block and connector

First step of belts (K1 block / placement, K2 transport, K3 rendering, K4 casings / slicer / extras, K5 belt
slipping). Ids, save keys and rules match Create.

- `BeltBlock` (`slope`, `part`, `casing`, `waterlogged`, `facing`), `BeltPart`, `BeltSlope`, `BeltShapes` (on the
  `foundation.lib` `VoxelShaper`): chain walking (`nextSegmentPosition`, `getBeltChain`), `initBelt` from the block
  entity tick, breaking any segment removes the chain and leaves pulley shafts, pulley segments drop their shaft,
  shaft on a middle segment adds a pulley, wrench removes it, dye colours the whole belt (water bucket washes).
- `BeltBlockEntity`: controller / length / index, colour, casing type and cover flag (saved, unused until K4),
  stress counted once on the controller, rotation passed along the chain (`propagateRotationTo`, diagonal
  propagation on slopes), Create's movement-direction helpers for K2.
- `BeltConnectorItem` (`create:belt_connector`, "Mechanical Belt"): two-click placement between in-line shafts,
  Create's `canConnect` rules, first shaft in the `create:belt_first_shaft` data component, sneak-use clears.
- `BeltHelper`: Create's segment / controller / offset helpers.
- Config `maxBeltLength` (20). Recipe (6 dried kelp), loot table, lang, belt models and textures (scroll sheets
  included for K3).
- Port changes: `onRemove` -> `affectNeighborsAfterRemoval`; vanilla `SimpleWaterloggedBlock`; washing dye takes a
  water bucket only; no advancement; no connector preview (Create's `BeltConnectorHandler`).
- Not yet: belts are invisible apart from their outline and particles until K3 (renderer); items / entities are not
  carried until K2; casings, covers, slicer and contraption transforms in K4.

## Unreleased - Phase J.5: `foundation.lib` (Catnip replacement)

Catnip is not ported; `com.simibubi.create.foundation.lib` replaces the parts Create's code leans on, under Catnip's
class and method names so Create files port with an import rewrite. Mapping, differences and how to use it:
`docs/catnip-replacements.md`.

- **Adapted (MIT Catnip via Create Fly's CC0 26.1 port, origin noted in each file, licence in
  `licenses/Catnip-Ponder-LICENSE`):** `math.AngleHelper`, `VecHelper`, `VoxelShaper`, `BlockFace`,
  `data.Couple`, `Pair`, `animation.LerpedFloat`, `AnimationTickHolder` (ticked on `ClientTickEvent.Post`, reset on
  logout), `theme.Color`. NBT-list helpers and Ponder / wrapped-level branches dropped (codecs and `ValueIO`
  instead).
- **White-room, 26.1.2-native:** `render.SuperByteBuffer` (Create's fluent transform / light / colour / overlay /
  UV-shift API over shared baked quads, submitted through `submitCustomGeometry`; no geometry copies, no threads),
  `render.CachedBuffers` (`block`, `partial`, `partialFacing`, cleared on `ModelEvent.BakingCompleted`),
  `render.SpriteShiftEntry` / `SpriteShifter` (lazy block-atlas lookup, re-resolved after reloads).
- `foundation.item.ItemHelper` (`canItemStackAmountsStack`, `addToList`, `dropContents`).
- Duplicated helpers now delegate to these (public signatures kept): `ValueBoxTransform` angle / vector helpers,
  `GaugeBlockEntity.mixColors`, `AirCurrent.alignedDistanceToFace`, `RecipeApplier.addToList`, and the private
  copies in the depot, press, fan processing, rotation particle, water wheel and millstone.
- `tools/port_imports.py`: rewrites Catnip / Flywheel `PartialModel` imports to ours and reports missing classes
  and members.
- Behaviour: unchanged. The water wheel's 90-degree flow rotation and the millstone's output rotation now use
  `Math.sin`/`cos` instead of exact swaps / `Mth`'s table (differences below 1e-6). Existing renderers still use
  `submitBlockModel`; new ports use `SuperByteBuffer`.

## Unreleased - Cleanup pass (no behaviour or API changes)

- Removed an unused import (`MillstoneBlock`), the orphaned `textures/block/hydro_dam_end.png` (unused since the
  dam ends switched to the tiled side sheet), and the committed `tools/__pycache__`; `.gitignore` now ignores
  Python caches.
- Corrected comments that described already-ported features as missing (casing block, shaft placement helper,
  wrench gear, goggle overlay value-box note, AllShapes).
- Reviewed and deliberately left: Create's own TODO / FIXME comments, Create API pieces with no user yet
  (`CenteredSideValueBoxTransform`, `ValueBoxTransform.Dual`, press basin hooks), three unused Create lang keys,
  the extra inputs, `fanParticleDensity` in the common config. Deferred: merging duplicated Catnip-style helpers
  and the per-block client tickers (a Catnip port may replace the helpers).

## Unreleased - Phase J: behaviour layer and belt transport

Goal: Create's block entity behaviour layer and belt item transport, so later machines (belts, deployer, saw,
crushing wheels, chutes, funnels, basin) port without workarounds, and the depot / press / fan stop being special
cases. Pushed in steps (J1-J2 core and transport, J3-J4 depot / press / fan, J5 scroll values).

What landed:
- **Behaviour core:** `foundation/blockEntity/behaviour/BlockEntityBehaviour`, `BehaviourType`;
  `SmartBlockEntity` is Create's container again (`addBehaviours` / `addBehavioursDeferred`, `getBehaviour`,
  behaviours ticked, saved, synced, `destroy()` from `preRemoveSideEffects`, `unload()` from `setRemoved`,
  `notifyUpdate`, `attachBehaviourLate`, `removeBehaviour`); `api/event/BlockEntityBehaviourEvent` for addons.
  Behaviours read / write `ValueInput` / `ValueOutput`. Not ported: virtual mode, advancement behaviours,
  schematic requirements.
- **Belt transport:** `content/kinetics/belt/transport/TransportedItemStack` (same save keys),
  `belt/behaviour/TransportedItemStackHandlerBehaviour`, `BeltProcessingBehaviour`, `DirectBeltInputBehaviour`
  (default insertion through the transfer API; belt funnels not ported), `belt/BeltHelper.isItemUpright` with
  `create:upright_on_belt` / `not_upright_on_belt` item tags (vanilla + optional mod entries; cache cleared on tag
  reload).
- **Depot:** Create's `DepotBehaviour` (held item slides in and settles, merging support, 8-slot output buffer as an
  `ItemStacksResourceHandler`, hands items to a `BeltProcessingBehaviour` two blocks up), `DepotItemHandler` (9
  slots on the transfer API: insert / extract the held item with transaction snapshots, extract outputs),
  `SharedDepotBlockMethods` (take / put down, catches thrown items, comparator), Create's `DepotRenderer` layout
  (items slide from their insert side; outputs ring at seeded random angles; upright items face the camera). Ticks
  on both sides. Port addition kept: manual application, now producing results the way Create's deployer does
  (random angles, extras to the output buffer).
- **Press:** `PressingBehaviour` extends `BeltProcessingBehaviour` again with Create's
  `PressingBehaviourSpecifics` (implemented by the press) and `BeltPressingCallbacks`; registered in the press's
  `addBehaviours`. The depot-polling stand-in is gone; the press skips the ground scan when a transported-item
  handler is below, as in Create.
- **Fan:** `AirCurrent.findAffectedHandlers` / `tickAffectedHandlers` and `FanProcessing.applyProcessing` for
  transported items: depots in (or one below) the current are washed / blasted / smoked / haunted, with client
  particles.
- **Scroll values:** `ValueBoxTransform` (+ `Sided`, `Dual`, Catnip angle / vector helpers inlined),
  `CenteredSideValueBoxTransform`, `ValueSettingsBehaviour` (no clipboard), `ValueSettingsBoard`,
  `ValueSettingsFormatter`, `scrollValue/ScrollValueBehaviour`, `ValueSettingsInputHandler` (RightClickBlock),
  `ValueSettingsClient` (hold-to-edit, hover tip GUI layer `create:value_settings`), `ValueSettingsScreen` (Create's
  board on `GuiGraphicsExtractor`, `foundation/gui/AllGuiTextures` subset with Create's `value_settings.png`),
  `ValueSettingsPacket` on NeoForge payloads (`foundation/networking/AllPackets`), `ScrollValueRenderer` (boxes
  drawn in `SubmitCustomGeometryEvent` with Create's 6 px outline from `icons.png` and 8x-outlined text).
  Creative motor: Create's `KineticScrollValueBehaviour` and `MotorValueBox`; the right-click stepping stays as an
  extra input off the box. Lang: hold-to-edit / release-to-confirm / any.
- **Deferred to their first users** (deployer, funnels, chutes): `FilteringBehaviour` / filter slots and
  `InvManipulationBehaviour` / `CapManipulationBehaviourBase`. Porting them now would leave them untested; they
  need the filter items and the transfer API extraction helpers anyway.
- **Not verified:** nothing compiled or run. Test: items put on a depot slide in; throw items onto a depot; hopper
  into / out of a depot; comparator; press over a depot (single and stack, output buffer ring); manual application
  output shuffle; fan over a depot with water / lava / fire / soul fire; creative motor value box (hover outline,
  tip, hold to open the board, release to set, both directions); saves / reloads of depots and motors.

## Unreleased - Phase I: client feedback (goggles, wrench, particles, placement ghosts)

Design (pushed before coding):
- **Engineer's goggles** (`create:goggles`, Create recipe): head-slot item (26.1.2 `equippable`, worn model picked
  by display context in the item model definition, so no custom baked model). Create's goggle API restored:
  `api/equipment/goggles/IHaveGoggleInformation`, `IHaveHoveringInformation`, `IHaveCustomOverlayIcon`,
  `IProxyHoveringInformation`, `GogglesItem.addIsWearingPredicate`. `GoggleOverlayRenderer` is a NeoForge GUI layer
  (above the crosshair) with Create's layout, fade-in and offsets. Kinetic blocks show stress impact / capacity at
  current speed, gauges their readings, and the hovering overstressed / too-slow warnings show without goggles, as
  in Create. Port addition: client config `overlayWithoutGoggles` (default off).
- **Wrench** (`create:wrench`, Create recipe, static model of Create's handle + gear): Create's `IWrenchable`
  (`IRotate` extends it again, as in Create): right-click rotates, sneak-right-click picks up into the inventory,
  sneak on an encased shaft / cog removes the casing, on an encased cog's axis face toggles that shaft end. Overrides
  as in Create (water wheels, fan, casings, multiblock parts). `create:wrench_pickup` tag (vanilla entries).
  Port change: the wrench runs from `onItemUseFirst` so blocks with an empty-hand action (millstone, gauges) cannot
  take the click first in 26.1.2's interaction order. Other mods' wrenches (`c:tools/wrench`) work through Create's
  `WrenchEventHandler`. The empty-hand casing stand-ins and the stick readout stay as extra inputs.
- **Particles:** Create's `rotation_indicator` (glitter swirl around a block that is placed or whose generated speed
  level changes; visible only with goggles, as in Create) and `air_flow` (fan current; replaces the dust stand-in,
  coloured per processing type through `morphAirFlow`). 26.1.2 `SimpleAnimatedParticle` / `SpriteSet`, registered
  with `RegisterParticleProvidersEvent`.
- **Placement assist ghosts:** Catnip's `PlacementHelpers` (not available for 26.1.2) re-implemented in
  `foundation/placement`: a helper registry, Create's `PoleHelper` (shaft extension along its axis, range from
  config `placementAssistRange`, Create default 12) and the cogwheel helpers registered with it. Client side: a
  translucent ghost of the block that would be placed (`SubmitCustomGeometryEvent`) and a small arrow by the crosshair
  pointing at it (GUI layer). Client config `placementIndicator` (TRIANGLE / NONE) and `ghostPreviews`.

What landed:
- **Goggles:** `api/equipment/goggles/` (`IHaveCustomOverlayIcon`, `IHaveGoggleInformation`,
  `IHaveHoveringInformation`, `IProxyHoveringInformation`); `content/equipment/goggles/GogglesItem`,
  `GoggleOverlayRenderer` (GUI layer `create:goggle_info` above the crosshair, Create's layout and fade, vanilla
  tooltip colours). `KineticBlockEntity` implements both interfaces (Create's overstressed / not-fast-enough hover
  text, kinetic stats); `GeneratingKineticBlockEntity` adds generator stats; gauges add Create's speed / stress
  readouts (stressometer also shows gear slipping). Water wheel and hydro dam housing structural parts proxy the
  overlay to their master. Item: `create:goggles` (Create recipe), worn model `block/goggles` picked for the
  `head` display context in `items/goggles.json` (two glass UVs clamped from 17 to 16 for 26.1.2).
- **Text helpers:** `foundation/utility/LangBuilder` + `CreateLang` (Catnip / Create subset, same method names) and
  `foundation/item/TooltipHelper` (`makeProgressBar`, `cutTextComponent`, wraps by character count).
  `IRotate.SpeedLevel.getFormattedSpeedText`, `StressImpact.getFormattedStressText` restored.
- **Wrench:** `content/equipment/wrench/IWrenchable` (Create's, `IRotate` extends it again), `WrenchItem`
  (`onItemUseFirst`), `WrenchEventHandler` (other mods' `c:tools/wrench`, HIGH priority). Overrides as in Create:
  encased shaft / cog (remove casing via `EncasingRegistry.getBase`, cog shaft-end toggle, shaft swap on rotate),
  fan (`updateAfterWrenched` refreshes the air current), large water wheel (no rotate), water wheel structure
  (redirect to master). Port additions in the same style: hydro dam housing (no rotate) and its structure (redirect),
  depot (`IWrenchable`, sneak pickup as in Create). Casings are Create's `CasingBlock` (no rotate, sneak pickup). Sounds
  play the vanilla events Create's `WRENCH_ROTATE` / `WRENCH_REMOVE` wrap. Data: `create:wrench` (Create recipe,
  composite item model of Create's handle + gear), `c:tools/wrench`, `create:wrench_pickup` (vanilla entries).
- **Particles:** `AllParticleTypes` (`create:rotation_indicator`, `create:air_flow`), `RotationIndicatorParticleData`
  / `RotationIndicatorParticle`, `KineticEffectHandler` (server countdown, `sendParticles`; queued from
  `KineticBlock.setPlacedBy` and on a generator's speed level change), `AirFlowParticleData` / `AirFlowParticle`
  (`AirCurrent` spawns it as in Create; the dust stand-in is gone). Particle JSONs use vanilla `glitter_*` /
  `generic_*` sprites as in Create. Providers registered in `CreateClient`.
- **Placement assist:** `foundation/placement/PlacementHelpers` (registry), `PoleHelper`, `ShaftBlock` pole helper +
  `useItemOn`, cog helpers registered in `CogwheelBlockItem`; `PlacementClient` (client tick target, ghost through
  `SubmitCustomGeometryEvent` with `RenderTypes.entityTranslucent` on the block atlas at 50% alpha fading in over 5
  ticks, crosshair arrow GUI layer `create:placement_indicator`). Config `equipment.placementAssistRange` (common).
- **Configs:** new client config `create-client.toml` (`infrastructure/config/CClient`): `goggles.overlayOffsetX/Y`,
  `enableOverstressedTooltip`, `overlayWithoutGoggles`; `placementAssist.ghostPreviews`, `placementIndicator`.
- Kept as extra inputs: stick readout (now a server-side debug readout), empty-hand casing removal / shaft toggle,
  empty-hand gauge readout.
- **Not verified:** nothing compiled or run. Test: goggles on the head (model position), overlay on a press / fan /
  water wheel / housing / gauges with and without goggles, overstress hint without goggles; wrench rotate on cogs,
  gearbox, press, fan, gauges; sneak-wrench pickup (and casings, redstone); encased cog shaft toggle; placing a
  shaft on a shaft (ghost + arrow), cog on cog; glitter swirl when placing with goggles on; fan wind particles
  coloured in water / lava / fire / soul fire.

## Unreleased - Phase H: encased fan and fan processing

Design (pushed before coding, `61a0b21`):
- Port of Create's `encased_fan` (`EncasedFanBlock`, `EncasedFanBlockEntity`, `IAirCurrentSource`, `AirCurrent`,
  `EncasedFanRenderer`) and fan processing (`FanProcessingType`, `FanProcessingTypeRegistry`,
  `AllFanProcessingTypes`, `FanProcessing`, `SplashingRecipe`, `HauntingRecipe`), keeping Create's API, ids,
  registry key (`create:fan_processing_type`, a NeoForge custom registry so other mods can register fan types the
  Create way), tags (`create:fan_processing_catalysts/*`, `create:fan_transparent`) and config defaults
  (push/pull 20, block check 30 ticks, argmax 256 RPM, processing time 150, 2 SU/RPM).
- Catalysts are Create's: water = washing (`create:splashing`), lava = blasting (smelting or blasting recipe),
  fire / campfire = smoking, soul fire / soul campfire = haunting (`create:haunting`). Tags drop entries for
  blocks that are not ported (blaze burner, bars, copycats, sail frame).
- Items in the air current are processed after `fanProcessingTime` (longer for bigger stacks); entities are pushed /
  pulled and affected (burning, extinguishing, endermen hurt, horses haunted into skeleton horses).
- Port changes: the air flow particle is drawn with vanilla dust coloured per processing type (Create's custom
  AirFlowParticle is not ported yet); fan damage uses datapack damage types `create:fan_fire` / `create:fan_lava`
  as in Create. Not ported: belt/depot processing under the fan (needs Create's transported item behaviour),
  chutes, nozzle, the flying wind sound, advancements, Ponder.
- New item `create:propeller` (Create recipe). JEI: washing and haunting categories; the fan is added as a
  catalyst to JEI's vanilla smoking and blasting categories.

What landed:
- `api/registry/CreateRegistries`, `CreateBuiltInRegistries` (NeoForge `RegistryBuilder`, announced in
  `NewRegistryEvent`): `create:fan_processing_type`. `AllFanProcessingTypes.REGISTER` (DeferredRegister) holds
  blasting / haunting / smoking / splashing; other mods add types with their own DeferredRegister on the same key.
  `FanProcessingTypeRegistry` sorts by priority lazily on first use.
- `content/kinetics/fan/`: `EncasedFanBlock` (client ticker added), `EncasedFanBlockEntity`, `IAirCurrentSource`,
  `AirCurrent`, `EncasedFanRenderer` (half shaft + propeller, lit from the blocks behind / in front);
  `processing/`: `FanProcessingType`, `FanProcessingTypeRegistry`, `AllFanProcessingTypes`, `FanProcessing`,
  `SplashingRecipe`, `HauntingRecipe`.
- `RecipeApplier.applyRecipeOn(level, stack, AbstractCookingRecipe)` for vanilla cooking recipes.
- Config `encasedFan` section (Create defaults) + `fanParticleDensity`; `stressImpact.encased_fan = 2`.
- Data: catalyst tags, `fan_transparent`, damage types `create:fan_fire` / `fan_lava` (+ `bypasses_armor`,
  `is_fire`), 9 washing and 19 haunting recipes (vanilla-only ones), propeller + fan crafting, loot, lang.
- Recipe sync: splashing and haunting are sent to clients (JEI).
- JEI: "Bulk Washing" and "Bulk Haunting" categories with the fan as catalyst; the fan is also a catalyst on JEI's
  vanilla smelting, smoking and blasting tabs.
- **Not verified:** nothing compiled or run. Test: fan pushes / pulls items and mobs (range grows with RPM);
  gravel through water -> flint; raw iron through lava -> ingot; raw food through fire or a campfire -> cooked;
  soul sand through soul fire; burning mobs extinguished by water; horse in soul fire turns into a skeleton horse.

## Unreleased - Phase G: encasing and live casing swaps

**Rule (author):** port additions must not change base Create behaviour or API, so the base port can keep
following Create and anyone building against Create's API is not trapped. Additions sit on top.
(A first version, `80ff3a9`, made one encased block with a `casing` state; it changed Create's block ids and
encasing API and could not be extended by other mods, so it was replaced the same day.)

**Create, ported as-is:**
- `EncasableBlock`, `EncasedBlock` (`getCasing()`, `handleEncasing`), `EncasingRegistry.addVariant(base,
  encased)` / `getVariants(base)`: Create's API, only 26.1.2 type changes (`ItemInteractionResult` ->
  `InteractionResult`, PASS_TO_DEFAULT_BLOCK_INTERACTION -> TRY_WITH_EMPTY_HAND).
- Create's blocks and ids, one block per casing: `andesite_encased_shaft`, `andesite_encased_cogwheel`,
  `andesite_encased_large_cogwheel` (`EncasedShaftBlock`, `EncasedCogwheelBlock` with `top_shaft` /
  `bottom_shaft`). Block entity types `encased_shaft`, `encased_cogwheel`, `encased_large_cogwheel` as in Create.
  Stone properties, no occlusion, drop the base part, axe + pickaxe, Create's blockstates and models.
- Shaft / cogwheel / large cogwheel `useItemOn` call `tryEncase` (Create; sneaking or no build permission skips).
  Right-click with a casing encases; the casing is not used up. Encased cogs pick up shaft ends from
  neighbouring shafts.
- Renderers: `EncasedShaftRenderer` (turning shaft), `EncasedCogRenderer` (shaftless cog + half shafts;
  large cogs turn the halves at the shaft angle). New partial `cogwheel_shaftless`.
- `create:copper_casing` (Create block) + `item_application/copper_casing_from_log|wood`.

**Port additions (not in Create), purely additive:**
- `EncasingRegistry.addVariant(Supplier, Supplier)` (declare during registration, resolved on first lookup)
  and `EncasingRegistry.getBase(encased)` (reverse lookup). Create's methods are untouched.
- `copper_encased_shaft`, `copper_encased_cogwheel`, `copper_encased_large_cogwheel`: registered exactly like
  Create's own variants (separate blocks, same classes, same block entity types). Side textures generated from
  the andesite ones with `tools/recolor_casing.py`.
- `CasingInteractions` (a `PlayerInteractEvent.RightClickBlock` listener, so no Create class is changed and it
  works for any encased block registered through `EncasingRegistry`, including other mods' casings):
  - **live casing swap:** right-click an encased block with the casing of another registered variant of the
    same base -> becomes that variant, all shared block state carried over (`BlockHelper.copyProperties`).
    Own casing or sneaking = untouched (normal placement, as in Create). The swap changes the block, so the
    network re-attaches like any Create encasing does;
  - **remove casing:** sneak + empty main hand -> back to the base block (Create's sneak-wrench stand-in);
  - **shaft end toggle:** empty main hand on an encased cog's axis face (Create's wrench stand-in).
  When the wrench is ported, these stay as extra inputs.
- **How another mod (or a later port step) adds a casing:** register its encased blocks the Create way
  (`EncasedShaftBlock(props, casingSupplier)` etc., `EncasingRegistry.addVariant(base, encased)`), add them to the
  block entity types' valid blocks, give them blockstates/models. Encasing, swapping and removal then work
  without further code. Brass will be done this way when brass is ported.
- **Not verified:** nothing compiled or run. Test: encase shaft / cog / large cog with andesite and copper;
  swap between them on a turning network; sneak + empty hand removes; axis-face toggle on encased cogs;
  breaking drops the base part.

## Unreleased - Gear tooth skipping

- New config (`kinetics` section): `gearSlipping` (default **true** for testing, planned to ship false) and
  `gearSlipThreshold` (default 1.25). With it on, a network loaded above 100% but at most 125% of its capacity
  does not overstress: the first gear mesh out from the strongest source slips. Blocks between that source and
  the mesh keep full speed; everything else turns at capacity / stress (e.g. 120% load = 83% speed). Blocks on
  both sides of the slipping mesh give heavy smoke and a grinding sound. If the strongest source reaches every
  block through shafts alone there is nothing to slip and the network overstresses as in Create; above the
  threshold it overstresses as in Create.
- **Mesh:** any gear connection (small/small, small/large, large/large, cog-like blocks such as the millstone),
  any diagonal / custom connection, and every connection leaving a gearbox. Shaft-to-shaft or shaft-into-cog
  along the axis is not a mesh.
- **How it is kept safe for code built on Create's assumptions** (decided before writing it):
  - It rides on Create's own overstress mechanism. `getSpeed()` (effective speed: 0 when overstressed, now x the
    slip factor past the mesh) changes; `getTheoreticalSpeed()` never does. Create's propagation, speed-conflict
    checks and stress accounting all use theoretical speed, so slipping cannot break blocks, cause conflicts or
    re-propagate. (This replaces the earlier plan of splitting the network at the mesh: same result, no changes
    to propagation at all.)
  - No feedback loop: stress is counted at theoretical speed, so slowing down never lowers stress and the slip
    cannot flicker on and off.
  - Changes are announced exactly like overstress changes (`onSpeedChanged` + `sendData`), so machines (press,
    millstone), gauges and renderers slow down without knowing about slipping.
  - State (`SlipFactor`, `SlipEmitter`, network `Slipping`) is saved and synced per block entity, and
    recomputed whenever the network re-syncs, when a block joins a slipping network and when one leaves it.
  - Off = `GearSlipping.update` only clears state; the network behaves exactly like Create's.
  - Rule for future ports (already Create's convention): `getSpeed()` for how fast something works,
    `getTheoreticalSpeed()` for anything about network structure. Helpers: `getSlipFactor()`,
    `isNetworkSlipping()`, `isSlipEmitter()` on `KineticBlockEntity`.
- Code: new `content/kinetics/slip/GearSlipping`; small hooks in `KineticNetwork` (sync/add/remove),
  `KineticBlockEntity` (getSpeed, updateFromNetwork, read/write, setSlipState, emitter tick) and two public
  helpers in `RotationPropagator` (`getConnectedNeighboursOf`, `isMeshConnection`).
- Stressometer reading shows "Gears slipping: X% speed past the slip"; the stick readout shows the slip too.
- **Not verified:** nothing compiled or run. Test: a cog network at ~110% keeps turning slower past the first cog
  mesh with smoke there; a shaft-only network at 110% stops; >125% stops; gearbox counts as the mesh; turning
  the config off makes it stop as before.

## Unreleased - Millstone (phase E)

- Ported Create's millstone (`MillstoneBlock`, `MillstoneBlockEntity`, `MillstoneRenderer`): small cog with a
  shaft input from below, 4 SU/RPM impact, Create's models, recipe (cogwheel / andesite casing / `#c:stones`),
  processing speed (`|RPM| / 16` per tick, at least 1), Create's milling durations and chances, grinding
  particles, stops while any output slot holds 64. JEI: millstone is the milling category's machine and icon.
- **Inventory, Create's rules:** 1 input slot, 9 output slots. Items thrown on top go in. Through the item
  capability (hoppers, chutes, other mods) only millable items can be inserted, only into the input, and only
  outputs can be extracted. Contents drop when the block is broken.
- **By hand:** empty-hand right-click is Create's: takes all outputs, or the input when there are no outputs.
  **Sneak + empty hand** (author's request) takes outputs and input at once.
- **26.1.2 transfer API:** NeoForge's IItemHandler / ItemStackHandler are replaced by `ResourceHandler<ItemResource>`
  (`Capabilities.Item.BLOCK`, registered in `Create`); inventories are `ItemStacksResourceHandler`s that save,
  sync and mark dirty on change; Create's `MillstoneInventoryHandler` is a `CombinedResourceHandler`.
- Not ported: belt input (no belts), milling ambience sound, advancement.
- **Not verified:** nothing compiled or run.

## Unreleased - Speedometer and stressometer

- Ported Create's gauges: `create:speedometer` and `create:stressometer` (`GaugeBlock`, `GaugeBlockEntity`,
  `SpeedGaugeBlockEntity`, `StressGaugeBlockEntity`, `GaugeRenderer`) plus `DirectionalAxisKineticBlock`.
  Create's models, blockstates, texture, recipes (compass over andesite casing; the two convert into each other),
  placement rules (snap the shaft to the block clicked), dial behaviour, colours, dust particles and
  comparator output are unchanged.
- **Reading values:** goggles are not ported, so right-click a gauge with an empty hand to get the exact
  reading in the action bar. Speedometer: the speed at that gauge (after any gearing), coloured by speed level.
  Stressometer: the network's used / total stress in SU, percent, and remaining capacity (or Overstressed /
  No Rotation).
- Port changes: shapes are built from the model boxes with the blockstate rotations (Create's VoxelShaper /
  GaugeShaper not ported); the dial animates from a client ticker; ComputerCraft peripherals, display
  sources and advancements are left out.
- **Not verified:** nothing compiled or run.

## Unreleased - Hydro dam spillway (looks first)

### Phase 6b (part 2) - housings generate from chained dams
Author's numbers: speed = a small water wheel's; stress = 2x a large water wheel's base; dams chain
indefinitely like shafts and water wheels.
- **Chain:** the unbroken row of dam and housing masters with the same facing along the width axis (any mix,
  any order, followed up to 1024 segments each way, never into unloaded chunks). Each housing re-counts its
  chain every 20 ticks (`HydroDamHousingBlockEntity.scanChain`).
- **Output:** every dam in the chain with `flowing=true` adds 128 SU/RPM (new config entry
  `stressCapacity.hydro_dam`, same number as the large wheel). The chain's total is split evenly between its
  housings. Each housing turns at **8 RPM** (the small wheel's speed) while its chain has at least one flowing
  dam, so each flowing dam = **1024 SU** (large wheel: 128 x 4 RPM = 512 SU). Housings side by side are one
  network; housings separated by dams are separate networks, each with its share.
- Direction is fixed (+8 along the shaft axis) so every housing in a row turns the same way and they never fight.
- `HydroDamHousingBlockEntity` is now a `GeneratingKineticBlockEntity`; chain counts are saved with it.
- **Not verified:** nothing compiled or run. Check: dry dams = no rotation; one flowing dam + one housing =
  8 RPM, 1024 SU; adding dams to the row adds 1024 SU each; two housings in the chain split it.

### Phase 6b (part 1) - housing snaps to dams, visible shaft
Author's notes on 6a: looks good, but it must auto-place to connect properly to the dam, and the shaft must be
visible when placed, like Create's blocks with shafts inside.
- **Snapping:** new `HydroDamHousingBlockItem`. Clicking any cell of a dam or housing (master or structure)
  places the housing beside that segment's master, same facing, so all six cells line up. The side is the
  clicked end face; on the top / upstream / downstream faces it is the half of the face you clicked. Fails if
  the spot is taken. `HydroDamHousingBlock.getStateForPlacement` also copies the facing of a dam or housing
  master directly beside it along the width (`snapFacing`), so placing it by hand next to one lines up too;
  otherwise facing = the way the player looks, as before.
- **Kinetics (relay only):** the housing master is now a `KineticBlock` + `IBE` with a new
  `HydroDamHousingBlockEntity` (plain `KineticBlockEntity`) and block entity type `create:hydro_dam_housing`.
  Rotation axis = the width axis; shaft connections on both end faces, so rows of housings and any shaft / cog
  at a row end join one network. No generation yet (stress impact 0, no capacity).
- **Shaft render:** `HydroDamHousingRenderer` draws a normal Create shaft through the centre of the master cell
  and turns it with the network. The master model `d0h0` now has a 4x4 channel (y 6-10, z 6-10, full width)
  so the shaft shows in the groove and through square holes in both end faces, like Create's machines.
- The master is now `noOcclusion` so light reaches the shaft inside (an opaque full block has light 0 inside
  and the shaft would render black).
- **Still to do (6b part 2):** generation while the adjacent dam has `flowing=true`, speed / capacity numbers.
- **Not verified:** nothing compiled or run.

### Phase 6a - hydro dam housing (looks and multiblock only)
Author's brief for taking stress out of the dam (screenshot confirmed phase 5 works in game): a separate
**housing** block, **2x3x1 like a dam segment**, placed next to a dam on either side; a powered (water-passing)
dam powers the housing with nothing moving between them; the housing looks like **weathered metal from Rust and
Rebar**; it must show a **visible moving part**; how stress leaves it was left to the assistant.
Decision (phase 6b implements it):
- **Output = a drive shaft along the width axis**, through the centre of the master (bottom upstream) cell, with
  standard shaft ends on both width faces. Housings next to each other join into one network automatically (shaft
  ends face each other) and add their capacities; a housing at the end of a row has a free end where any shaft or
  cog can be attached. Housings are only powered by the dam directly next to them (same facing).
- **Moving part = that same shaft**, seen rotating inside a groove across the housing's upstream face at the
  bottom, running the full width, so a row of housings shows one continuous turning driveshaft. Real rotating
  shaft model, not a texture. (Chosen over an embedded gear / chain drive because the shaft and the output
  connection are then the same object, so what you see is what connects.)
This pass (no kinetics yet):
- New blocks `create:hydro_dam_housing` (master, bottom upstream cell) and `create:hydro_dam_housing_structure`
  (five other cells, same `HydroDamPart` layout and `facing` convention as the dam, so a housing placed by the
  same player from the same spot lines up with a dam). `HydroDamHousingBlock`, `HydroDamHousingStructuralBlock`:
  placement needs all six cells free, breaking any cell breaks all, the master drops the item, full-cube
  hitboxes, `PushReaction.BLOCK`, pickaxe tag, lang, item, creative tab.
- **Textures** (Rust and Rebar, 128 px sheets, tiled across the row by `TiledBlockStateModel`): sides and ends
  `riveted_rusted_plating` (grey plates with rust), top `tread_plate`. New 16 px dark groove textures
  `hydro_dam_housing_groove_back/side` (the plating darkened) for the groove interior; 16 px crops for the icon.
- **Groove:** in the master cell's upstream face, 6 px tall (y 5-11 of the cell), 6 px deep, across the whole
  width, so it continues from housing to housing. The shaft will sit at y 8, 8 px behind the face (its front
  face flush with the groove's back wall at z 10), 4 px square like Create's shaft.
- Models `models/block/hydro_dam_housing/d{0,1}h{0,1,2}.json`, blockstates for both blocks, item model with the
  whole assembly.
- **Next (6b):** `HydroDamHousingBlockEntity` (a `GeneratingKineticBlockEntity` like the creative motor),
  shaft connections on the two width faces, generated speed/capacity only while the adjacent dam has
  `flowing=true`, a renderer that turns the shaft in the groove, a block entity type + renderer registration,
  and numbers for speed and stress capacity per housing.
- **Not verified:** nothing compiled or run.

### Phase 5 - water pass-through, plain concrete ends
Author's verdict on phase 4: the look is good (bay size, recess darkness and parapet height all fine). Asked
why the segment had "random fake rebar" on its sides, and to read Rust and Rebar's models more closely.
- **What the rebar in Rust and Rebar is** (read from its blockstates/models): `rebar_concrete` is six random
  faces per block: each face is picked from 8 weighted variants, 6 plain `face_0/1` and 2 `face_broken_0/1`.
  A broken face is a spalled pocket 10 x 8 px and 3 px deep (texture `rebar_concrete_broken`) with two rebar rods
  inside (`rebar_rod`: one horizontal, one vertical or a second horizontal). Those are the small window-like
  rectangles with brown bars in the author's screenshot. `weathered_concrete` is a plain cube_all. Slabs, stairs
  and walls have `*_stubs` models: rod ends sticking out of tops and post ends. Rust-brown comes from the
  rod / bundle / cage textures only, never from the concrete sheets.
- **Where the fake rebar on our block came from:** it was mine, not Rust and Rebar's. The row-end texture
  `hydro_dam_end.png` (four rebar stubs in dark pockets, made in phase 1) was a guess. Removed: the ends now use
  the same tiled `hydro_dam_side` sheet as the faces, so they are plain concrete. `hydro_dam_end.png` is deleted
  (delete it from your own project too if you extracted over it). R&R's random broken-face pockets are NOT used
  (the author wants low noise); they could become an optional variant later.
- **Pass-through (`HydroDamBlock`):** new `flowing` boolean state. The master polls with a scheduled tick every
  10 ticks. If the block touching the intake (the one upstream of the top cell, `master + 2 up - facing`) has any
  water (`FluidTags.WATER`, source or flowing), a water SOURCE block is placed at the outlet (`master + 2 *
  facing`, the block in front of the bottom downstream cell) if that spot is replaceable, and `flowing` becomes
  true. That source then flows away like normal water. When the intake has no water and `flowing` is true, the
  outlet source is removed again (only if it is a water source) and the water recedes on its own. Breaking
  the dam also removes its outlet source. Never forces chunks to load (skips if the intake or outlet is unloaded).
- **Notes:** nothing is taken from the reservoir (the outlet source is new water, as if the water flowed
  through); chained dams work because flowing water counts as intake water. `isRandomlyTicking` + `randomTick`
  re-schedule the poll if a tick was lost, so dams placed before this phase start working by themselves.
- **Blockstate:** `blockstates/hydro_dam.json` now has `facing` x `flowing` (8 entries, same model for both
  values for now; the "flowing" model is where the animated water in the recesses will go).
- **Not verified:** nothing compiled or run. Things to check in game: dry intake does nothing; water next to
  the intake produces a water source in front of the outlet; removing the water or the dam removes it; two dams in
  a row pass water along; no water appears when the outlet is blocked by a solid block.

### Phase 4 - rectangular box with fake-recess intake and outlet (replaces the phase 3 profile)
Author's answers to the mockup (`docs/hydro_dam_mockup.png`): the bay size is fine as drawn, lay segments out
square side by side for now (stairs-style placement variants such as an arch may come later, players can fake
curves themselves), no rail or lamp blocks, as little visual noise as possible, and the interior should NOT be
hollow - fake it with a recess of darker pixels (small, rarely looked at up close).
- **Shape:** every segment is now a plain 16 x 48 x 32 px box (2 deep x 3 high x 1 wide). Nothing else
  sticks out. `HydroDamProfile` is rewritten: the old 16-column height table and the stepped shapes are gone.
- **Hitboxes:** full cubes, except the two top cells: the walkway sits 2 px below the top (y = 14/16) with a
  4 px parapet on the upstream edge (D0 cell) and on the downstream edge (D1 cell). The recesses are not in
  the shape (they are decoration), so collision stays a simple box.
- **Intake (D0H2, upstream face):** a recess 12 px wide (x 2-14, i.e. 2 px piers each side, 4 px between
  neighbours), 10 px tall (y 34-44 of the 48 px height), 4 px deep. Water level in the reservoir is meant to sit
  just above the slot's top edge.
- **Outlet (D1H0, downstream face):** same recess, 12 px wide, y 2-12, 4 px deep, with a 2 px floor so nothing
  shows through to the ground.
- **Fake interior:** the recess back and sides use two new 16 px textures, `hydro_dam_recess_back.png`
  (concrete at about a third brightness, darker towards the top) and `hydro_dam_recess_side.png` (darker still),
  both made from a crop of `weathered_concrete`. No real interior, no channel, no sloped chute.
- **Models:** `models/block/hydro_dam/d{0,1}h{0,1,2}.json` regenerated. D0H0, D0H1 and D1H1 are single
  full cubes, D1H2 is deck + parapet, D0H2 and D1H0 are built from a back block plus a ring of piers, sill and
  lintel around the recess. D1H2 now has geometry (before it was empty). `models/block/hydro_dam.json` and
  `models/item/hydro_dam.json` are the whole assembly again (16 elements; the item uses 16 px item textures).
- **Unchanged:** the multiblock logic (`HydroDamBlock`, `HydroDamStructuralBlock`, `HydroDamPart`), blockstates,
  the tiling wrapper and the 128 px sheets: the big concrete faces still tile across the whole chain, the
  recess textures are 16 px and are not tiled.
- **Not verified:** nothing compiled or run. Check in game that the chain reads as one wall, that the recess
  depth/darkness looks right, and that the parapet / walkway heights feel good to walk on.

### Design correction (superseded by phase 4)
After seeing phases 1-3 in game the author said the look is wrong. What was built: a stepped ogee profile,
so each block's silhouette was a wedge. What is wanted: **a self-contained rectangular 2 deep x 3 high x 1 wide
box** that, placed side by side, forms a long chain whose combined look is a hydro dam. Reference photos
received this pass: an arch dam with stepped chutes and buttress ribs, a wall of piers with openings at the
waterline, a hollow buttress dam with an internal chute, and a gated spillway with piers and water curtains.
Working interpretation (mockup `hydro_dam_mockup.png`, not yet confirmed by the author):
- every block is a full rectangular box; nothing sticks out of the 16 x 48 x 32 px envelope;
- water passes THROUGH the box: an intake slot in the upstream face near the top (water level just under its
  top edge), an internal chute (flat run, slope, level run), an outlet mouth in the downstream face at the
  bottom, where flowing water leaves;
- 2 px piers on each side of every block, so neighbours form 4 px piers and the bays repeat like the photos;
- flat walkway deck with a low parapet on both edges, kept inside the 3-block height.
Open questions for the author: bay width (6 of 8 voxels in the mockup), deck details (rail / lamp blocks from
Rust and Rebar?), and whether the intake and outlet should be arched or square.
The phase 3 profile (`HydroDamProfile`, cell models) will be replaced once the author confirms the look; the
tiling, placement, break and multiblock code stays.

### Phase 3 - 2 deep x 3 high x 1 wide multiblock with the spillway profile (look superseded by phase 4; the multiblock logic stays)
Footprint decision (left to the assistant by the author): **2 deep x 3 high x 1 wide**, replacing the README's
older 2x2x1. Three high gives crest / chute / foot zones like the reference dam photos.

- **Profile** (`HydroDamProfile`): 16 columns of 2 px along the flow (32 px = 2 blocks, upstream first), each
  giving the concrete's top height out of 48 px: `40 40 40 39 38 36 35 32 30 27 25 22 18 15 12 10`. Flat crest
  (a few px under a source block's water surface), ogee chute, small lip at the foot. The block models were
  generated from these numbers, and the hitboxes are built from them, so the two always match. If the profile
  is changed, regenerate the six cell models.
- **`HydroDamPart`** enum: the six cells D0H0..D1H2 (D = depth, 0 upstream; H = height, 2 = crest).
  `offset(facing)` gives a cell's position relative to the master.
- **`HydroDamBlock`** (master = bottom upstream cell, D0H0), now with:
  - `facing` = the direction the water leaves (the way the player looks when placing);
  - `getStateForPlacement` returns null (placement fails) unless all five other cells are replaceable and
    inside build height (water counts as replaceable);
  - `onPlace` (server) fills the five other cells with structure blocks;
  - `affectNeighborsAfterRemoval` clears the structure blocks again;
  - profile-based `getShape`; `rotate` / `mirror` deliberately do nothing (they would orphan the structure);
  - registered `noOcclusion` + `PushReaction.BLOCK` (stepped shape, no piston moving).
- **`HydroDamStructuralBlock`** (`create:hydro_dam_structure`): properties `facing` and `part` (the five
  non-master parts). Own shape per part, drawn by its own block model (unlike the water wheel's invisible
  fillers). Breaking any cell destroys the master (which drops the item); in creative nothing drops.
  Middle-click gives the dam item. No loot table.
- **Models:** `models/block/hydro_dam/d{0,1}h{0,1,2}.json` (one per cell, facing north; merged runs of equal
  height, so 1-3 elements per cell), `blockstates/hydro_dam.json` (master) and `hydro_dam_structure.json`
  (4 facings x 5 parts). `models/block/hydro_dam.json` is now the whole assembly in one model, and
  `models/item/hydro_dam.json` is the same assembly with 16 px item textures and display transforms, so the
  inventory icon shows the entire spillway.
- **Known / by design:** the top downstream cell (D1H2) has no geometry (the chute is below 32 px there), so
  it has an empty shape and cannot be clicked; it is reserved for the falling water. Structure blocks are
  checked only when something is removed (no neighbour-update validation yet).
- Registered `hydro_dam_structure` in `AllBlocks`; lang entry "Hydro Dam"; added to the pickaxe tag.

### Phase 2 - tiled 128 px texture sheets (port of Rust and Rebar's TiledModel)
- Rust and Rebar's concrete textures are 128x128 sheets = 8x8 blocks of 16 px, made so a wall shows one
  continuous, randomised-looking surface across many blocks (not meant for a single block). Its 1.21.1
  `TiledModel` recomputes each face's UVs from the block's world position.
- **`foundation/model/TiledBlock`**: marker interface for blocks that use sheets.
- **`foundation/model/TiledBlockStateModel`**: 26.1.2 port. A `DelegateBlockStateModel` (NeoForge) that wraps
  each `BlockStateModelPart`, and for every quad whose sprite is in the `create` namespace and wider than 16 px
  (square), rebuilds the four packed UVs from `pos + quad position`: across/down chosen by face axis (Z faces:
  x,-y; X faces: z,-y; Y faces: x,z), the face's centre picks the tile, `floorMod` wraps it over the sheet.
  Items and falling blocks have no position and use the sheet's first tile. Returns no geometry key (the
  default), so it is never cached.
- **`CreateClient.wrapTiledModels`** (`ModelEvent.ModifyBakingResult`): wraps the baked model of every state of
  a `TiledBlock`. **Assumption to verify:** the `blockStateModels()` map must be writable in that event; if
  startup throws, another hook is needed.
- Textures that must not tile (the row-end texture and the item icon textures) are plain 16 px.

### Phase 1 - the placeable block
- New block/item `create:hydro_dam` (first a single textured cube; replaced by the multiblock in phase 3):
  `HydroDamBlock`, registered in `AllBlocks`, `AllItems`, the creative tab; blockstate, block/item models,
  `items/hydro_dam.json`, loot table, pickaxe tag, lang.
- Textures from the Rust and Rebar assets, copied under new names:
  - `hydro_dam_top.png` (128, from `weathered_concrete`) for tops and bottoms;
  - `hydro_dam_side.png` (128, from `rebar_concrete`, the cracked one) for upstream/downstream faces;
  - `hydro_dam_end.png` (16 px, a crop of `weathered_concrete` with four dark pockets holding rebar ends
    taken from `rebar_bundle_top`) for the ends of a row;
  - `hydro_dam_item_top.png` / `hydro_dam_item_side.png` (16 px crops) for the item icon.

### Reference material received
- Rust and Rebar source + assets (`rustandrebar.zip`, `assets.zip`), NeoForge 26.1.x source
  (`NeoForge-26_1_x.zip`), decompiled 26.1.2 Minecraft (`26_1_2-source.zip`; `minecraft_decompiled.zip` is the
  old 1.21.1 decompile and is not used), three spillway reference photos (crest with stepped sill teeth,
  piers with water sheets, a full gravity dam).

### Still to do for the hydro dam (in order)
1. Water is passed through as a source at the outlet (phase 5); still to do: animated fake water in the
   recesses, and placement variants like stairs (e.g. arched layouts) - not now.
2. Rotation and stress via the housing (phase 6b, see above).
3. Then gear tooth skipping and the rest of the README's planned list.

## 0.1.0 - first pass (before this changelog)
Shaft, cogwheels, gearbox / vertical gearbox, water wheels, creative motor, andesite alloy and casing, depot
(plus manual depot application), mechanical press, sheets and flour, the stress network, recipe types
(item application, deploying, sequenced assembly, pressing, milling) and optional JEI categories. See the
README feature table.
