# Changelog

Newest first. Every pass adds an entry here; when the file passes ~300 lines, move the oldest entries unchanged to
[`docs/changelog-archive.md`](docs/changelog-archive.md). State: everything up to commit `eb309d0` (filters, modkit env fix, honey / chocolate, drill + cobblegen, girders,
waterlogging, M4, C0) was compiled and tested in game by the owner on 2026-12-14; earlier entries were tested on
2026-12-13. Entries after `eb309d0` are untested until he says so.

## Unreleased - Sliding doors and trapdoors (6.11.0)

- D8: andesite, brass, copper, train and framed glass sliding doors (andesite and copper fold), train and framed glass
  trapdoors, the door block entity with its slide / fold renderer, `SlidingDoorMovementBehaviour` for contraptions, the
  framed glass trapdoor's connected texture, and `TrapdoorMovingInteraction` for both trapdoors. `mod_version` 6.11.0.
- Doors on a contraption only follow their in-world state: the elevator and train-station `DoorControlBehaviour` sources
  (`SlidingDoorMovementBehaviour.findDoorControl`) and the station widget are added with elevators (C5) and trains.
- The first D8 merge (`8c0bf817`) removed `handoff/D8` without applying it; this entry's commit applies it.

## Unreleased - Fluid recipes on a cold start

- Fluid results of processing recipes are `FluidStackTemplate`s, made into stacks on first use: on the first data
  load of a session (a cold start, always on a dedicated server) fluid components aren't bound yet, so
  `mixing/lava_from_cobble`, `mixing/chocolate`, `mixing/honey` and `emptying/honey_bottle` failed to load.
- `compacting/honey`, `filling/honey_bottle` and chocolate's milk input use 26.1.2's sized fluid ingredient form;
  `chain_from_zinc` makes `minecraft:iron_chain`. Same ingredient fix in staged job Q7; `modkit resfix` does both.
- Owner-confirmed 2026-12-16: no Create recipe errors on a cold start.

## Unreleased - Hose pulley (F1), contraptions after a cold start, loot / recipe data fixes

Staged job F1, merged with its `apply.py` (0 conflicts, idempotent; folder removed after merge). `compileJava` 0
errors; tested in game by the owner (2026-12-16).

- **Hose pulley**: lowers a hose and drains or fills bodies of fluid through pipes. Bodies of 10,000+ blocks count
  as bottomless ("Bottomless Supply" goggle hint; water and lava by the `create:bottomless/allow` tag). New server
  configs: `hosePulleyRange`, `hosePulleyBlockThreshold`, `fillInfinite`, `bottomlessFluidMode`,
  `fluidFillPlaceFluidSourceBlocks` (Create's defaults).
- `FluidDrainingBehaviour` / `FluidFillingBehaviour` / `FluidManipulationBehaviour` ported; the hose pulley's fluid
  handler is on the transfer API (world changes on commit) and starts its search when a pump probes it.
- Differs from Create (owner request): no particles when draining; the drain / fill sound at most every 2 s per
  pulley. Not ported: advancements, ponder, Flywheel visual.
- **Contraptions after a cold game start**: a moving structure had no render and no hitbox after restarting the game
  (the client discarded it because its pulley / piston block entity hadn't arrived yet); the client now waits, only
  the server removes contraptions. Warnings added on the paths that drop a contraption.
- **Data**: rope and pulley magnet loot tables (dropped `minecraft:air`, which 26.1.2 rejects) are empty; sticky
  piston and super glue recipes use `c:slime_balls` (they never loaded); same fixes in staged jobs C7, D10, K3, T1,
  C11, P2. `modkit resfix` now does both.

## Unreleased - Rope pulley (C4) and tool lessons

Staged job C4, merged with its `apply.py` (0 conflicts, idempotent; folder removed after merge). `compileJava` 0
errors; tested in game by the owner (2026-12-16).

- **Rope pulley, rope, pulley magnet**: lowers and raises a glued structure (`PulleyContraption`, a translating
  contraption), max length from the new server config `maxRopeLength` (384); rope and magnet are climbable.
- `AbstractPulleyRenderer` in the extract/submit style (scrolling coil, rope segments with per-block light); the
  hose pulley (F1) will extend it.
- Mirror pulleys, the threshold-switch value (`pulley_y_level`), breaking the rope resets the pulley. Not ported:
  threshold-switch link (no `ThresholdSwitchObservable` yet), ponder, Flywheel visuals.
- Fixed before merge: the rope's shape was looked up in an axis-keyed map with a `Direction` (null shape, load crash).

Tools (`tools/lessons-c3-c4`): the C3/C4 hand fixes are now automatic. Map overrides (`SLIMEBALLS` ->
`SLIME_BALLS`, `onRemove` / `neighborChanged` hints), `getLightColor` templates, xform rules (`isVirtual` with a
receiver, `playOnServer`, `AssemblyException` read/write, static `getDefaultState`, `::has`, axis-map lookups,
`getCloneItemStack`), the new `modkit traps` lint inside `check`, and `modkit draft` applying today's rules.

## Unreleased - Mechanical piston (C3)

Staged job C3, merged with its `apply.py` (0 conflicts, idempotent; folder removed after merge). `compileJava` 0
errors; tested in game by the owner (2026-12-16).

- **Mechanical and sticky pistons, extension poles, piston head** (sticky: slime ball on a mechanical piston).
- **Translating contraptions** (`TranslatingContraption`, shared with the future rope pulley and gantries): terrain
  collision (`ContraptionCollider.collideBlocks` / `isCollidingWithWorld`; drills and saws break what they can),
  contact motion, pole limit (`maxPistonPoles`), new server config `stabiliseStableContraptions`.
- Pistons carried by other contraptions bring their poles and head; moving pistons can't be carried; poles and heads
  don't support blocks on their sides; super glue sticks to the sticky piston's face.
- As in Create, a retracting structure also takes blocks directly in its path (owner test: a motor right behind a
  block on the structure was carried one block). Not ported: goggle pole counter, advancements.
- Sources start from `modkit draft` (Create's code), not the fly reference; `convert` had mapped
  `Tags.Items.SLIMEBALLS` to a wrong tag (26.1.2: `SLIME_BALLS`).

## Unreleased - Metal bars, ladders, scaffolding, brackets (D7)

Staged job D7, merged with its `apply.py` (0 conflicts, idempotent on a second run; folder removed after merge).
`compileJava` 0 errors; tested in game by the owner (2026-12-16).

- **Ladders** (andesite, brass, copper): hang from the ladder above; right-click a ladder with a metal ladder to extend
  the column up or down (placement assist; no extendo grip bonus, as elsewhere in the port).
- **Bars** (andesite, brass, copper) as vanilla `IronBarsBlock`s; **weathered iron block**.
- **Scaffolding** (andesite, brass, copper): vanilla-style placement, climbable, no collapse, half-slab shape when not
  standing on anything, connected textures on the sides (`MetalScaffoldingCTBehaviour`).
- **Brackets** (wooden, metal) on shafts, cogwheels and pipes (`BracketedBlockEntityBehaviour`): wrench removes them,
  breaking the block drops them, bracketed pipes keep their shape, girders join brackets, brackets turn with
  contraptions. Rendered through the shaft / pipe block entity renderers (`BracketRenderer`) instead of Create's model
  wrappers. No schematic item requirements (not ported).
- All blocks in the holder `MetalDecorationBlocks`; tags from Create's generated data (none had been staged).

## Unreleased - Cogwheel and shaft placement gaps

Found while comparing shaft / cogwheel placement with Create 6.0.10 (owner report: attaching things to shafts feels
harder than in Create). Tested in game by the owner (2026-12-16); the original issue could not be reproduced
afterwards, so it is marked possibly fixed, with a programmatic recheck in `docs/handoff/ROADMAP.md` (final checks).

- **Integrated cog helpers:** clicking a machine with a built-in cog (mixer, millstone, pump, mechanical arm, encased
  cogwheel) with a cogwheel places it around the machine meshing with that cog, with the ghost preview (Create's
  `IntegratedSmallCogHelper` / `IntegratedLargeCogHelper`, missing until now).
- **Powered shafts:** the shaft line extender counts and extends through steam engine shafts (also shows its preview
  on them), and a shaft placed at an engine's shaft position becomes a powered shaft right away (Create's
  `ShaftBlock.pickCorrectShaftType`, on normal placement and through the extender).

## Unreleased - Copper shingles and tiles (D6)

Staged job D6, merged with its `apply.py` (0 conflicts, idempotent on a second run; folder removed after merge).
`compileJava` 0 errors; built and marked complete by the owner.

- **D6:** copper shingles and tiles (`CopperBlockSet` without Registrate, holder `CopperPaletteBlocks`): block, slab and
  stairs in all four weather states, plain and waxed (48 blocks). Weathering, honeycomb waxing and axe scraping use
  vanilla `WeatheringCopper*` blocks plus NeoForge `oxidizables` / `waxables` data maps. Tags (pickaxe, stone tool,
  stairs, slabs), creative tab entries before Create's stones.
- **D6 roof textures:** connected tops like Create (`RoofBlockCTBehaviour`, ROOF / ROOF_STAIR sheets per weather state in
  `AllSpriteShifts.COPPER_SHINGLES` / `COPPER_TILES`, wired in `AllCTBehaviours`; the 8 `*_top_connected` textures from
  Create 6.0.10). Shingles, tiles, slabs and upright stairs join across neighbouring copper roof blocks. Tested in game by the owner (2026-12-16).
  `modkit check` reports the 48 ids as unknown because they are built in a loop (its scanner reads literals only).

## Unreleased - Contraption hooks (C2f, C2b, C2t, C2m) and decoration palettes (D4, D5)

Staged jobs merged with their `apply.py` scripts (0 conflicts, idempotent on a second run; folders removed after merge).
`modkit check`: 0 holder / lang / json findings, 0 missing textures. Not compiled with `compileJava`, not tested in game.

- **C2f:** funnels (andesite, brass) pick up and drop items on contraptions; depot mounted storage keeps the held item.
  `PackageEntity` pickup waits for P1 (`// P1:` comment marks the spot).
- **C2b:** basin movement behaviour (dumps its items once when flipped) and blaze burner movement + render behaviour
  (head turns to the camera, goggles, rods). Trains are not ported, so the conductor hat is dropped.
- **C2t:** fluid tank mounted storage and tank movement behaviour (animated fluid level). Creative tank storage is left to F3.
- **C2m:** bell and campfire behaviours; dispenser / dropper mounted storage, movement behaviours and dispense behaviours.
- **D4:** vanilla-stone palettes (`VanillaPaletteBlocks`, 7 stones x 18 blocks), creative tab entries, connected textures, vanilla tags.
- **D5:** windows and connected glass (`WindowPaletteBlocks`, 36 blocks, `WindowSpriteShifts`, CT behaviours, tags). Creative tab
  order: windows, vanilla stones, Create stones.

## Unreleased - Moving parts of saws and drills on contraptions (R1a)

Compiled and tested in game by the owner (saw blades, drill heads, FPS with a wall of drills). Staged job R1a, merged
with `handoff/R1a/apply.py`.

- **Actor rendering hook:** `ContraptionEntityRenderer` now asks a `MovementRenderBehaviour` per actor block (registry
  `AllMovementRenders`, client only, filled in `CreateClient`'s client setup) for a `MovementRenderState` and submits
  it after the moved blocks. Create's `MovementBehaviour` API is unchanged (Create-Fly's `attachRender` is not used).
- **Saw:** the blade shows its active / inactive model by Create's rule (stalled and horizontal, or moving forward),
  all six facings, vertical saws turned by `axis_along_first`; the shaft half is drawn too (static).
- **Drill:** the head turns with `MovementContext.getAnimationSpeed()` and render time, and stands still when the drill
  trails the motion. As in Create, a drill exactly on the bearing's axis has no motion and does not turn.
- **Differences from Create:** light is read once per actor at its block (not per vertex); render states hold plain
  data and build their cached buffers inside `submit` (the port's `SuperByteBuffer`s are shared and reset on submit).
- **Comments:** the "no moving-part drawing yet" notes on `MovementBehaviour`, `SawMovementBehaviour`,
  `DrillMovementBehaviour`, the `ContraptionEntityRenderer` / `SawRenderer` / `DrillRenderer` javadocs, the C1a row's
  follow-up in `docs/handoff/README.md` and the status line in `docs/AGENT_GUIDE.md` now point at the new classes.
- Still not drawn on contraptions: block entities (chests, signs), other kinetic parts, the deployer arm (R1b).

## Unreleased - Bearing contraptions: contraption core, mechanical + windmill bearing, saw / drill actors (C1a)

Compiled (`compileJava`, `modkit check` clean), not tested in game.

- **Bearings:** mechanical bearing and windmill bearing (blocks, items, block entities, `BearingRenderer` with the
  turning top plate and back shaft half, recipes, loot, lang, creative tab). The mechanical bearing turns what is
  glued / chassis-built / sticky in front of it and puts it back (snapped to 90 degrees) when the rotation stops; the
  windmill bearing assembles on right-click and generates stress from its sails (`minimumWindmillSails`,
  `windmillSailsPerRPM`, capacity 512 as Create).
- **Contraption core:** `Contraption` (structure search, capture, save / load in Create's format, removal from and
  placement back into the world, glue / chassis / slime / double chests, actors), `AbstractContraptionEntity`,
  `ControlledContraptionEntity` (`create:stationary_contraption`), `BearingContraption`, `ContraptionType` registry +
  `AllContraptionTypes.BEARING`, `ContraptionHandler` (server / client tick, entity join), `AssemblyException`
  (shown on goggles), `ContraptionWorld`, packets `contraption_stall`, `contraption_disassembly`,
  `contraption_block_changed`. Configs `maxBlocksMoved`, `noDropWhenContraptionReplaceBlocks`,
  `minimumWindmillSails`, `windmillSailsPerRPM` (and `maxPistonPoles`, unused until pistons).
- **Actors:** `MovementBehaviour` API (registry), `MovementContext`, `BlockBreakingMovementBehaviour`; saws on a
  contraption fell whole trees (`TreeCutter`), drills mine (`AllMovementBehaviours`, registered at common setup).
- **Rendering (no Flywheel):** `ContraptionEntityRenderer` draws every moved block from its block-state model under
  the bearing's rotation, lit from the world where each block is now; the per-block models are cached per structure in
  `ClientContraption`. Not drawn yet: block entities on contraptions (chest lids, signs, the blade of a saw / the head
  of a drill riding it, shafts' spinning parts), and faces between moved blocks are not culled.
- **Kinetics:** Create's `KineticBlock.updateIndirectNeighbourShapes` / `KineticBlockEntity.warnOfMovement` and the
  "don't read kinetic data after movement" branch in `read` are restored, so kinetic blocks put back by a contraption
  rejoin the network cleanly. This hook runs on every kinetic block state change, as in Create.
- **Cut (each marked in the code):** seats / passengers, moving interactions and collision (players standing on it:
  C1b), mounted storage (`MountedStorageManager` is a pass-through: inventories ride along inside the block data,
  actors drop into the world), stabilized sub-contraptions, contraption controls, pistons / pulleys / gantries /
  minecart / train / elevator cases, `ContraptionSyncLimiting`, copycat sails, advancements.
- **modkit:** portfix no longer strips methods taking `MovementContext` / `AbstractContraptionEntity` /
  `ContraptionWorld` (ported now); the `alltags` / `wrappedlevel` REVIEW notes say what exists; `errcount --by-file`.

## Unreleased - Contraption parts (C1p): chassis, super glue, sails

Compiled (`compileJava`, `modkit check` clean), not tested in game.

- **Chassis:** linear, secondary linear and radial chassis (`AbstractChassisBlock`, `ChassisBlockEntity` with the
  range scroll value, `ChassisRangeDisplay` outlines), sticky sides with slime balls / glue, Create's linear chassis
  connected textures (`AllCTBehaviours`), `kinetics.maxChassisRange` config.
- **Super glue:** item (99 uses), `SuperGlueEntity` (`AllEntityTypes`, Create's id / settings, never drawn),
  area selection (`CreateClient.GLUE_HANDLER`: tick + use / attack input), placing blocks with glue in the off hand,
  removal; packets `glue_in_area`, `glue_removed`, `glue_effect`; `slime_added` sound.
- **Sails:** sail frame, white sail and the 15 dyed sails (`AllBlocks.DYED_SAILS` map), dyeing / placement helper,
  `windmill_sails` tag, sail frame in `fan_transparent`.
- **API:** Create's `BlockMovementChecks` + `BlockMovementChecksImpl` (cases for unported blocks left out and listed
  in the class doc), `ContraptionMovementSetting`, `RaycastHelper`, Catnip `RayTraceLevel`,
  `LangBuilder.sendStatus / sendChat`.
- Recipes, loot tables (dyed sails drop a white sail), lang, models, textures.
- Not here: the mechanical / windmill bearing (their block entities are the contraption controllers: C1a), sticker,
  advancements, schematic requirements.
- **modkit:** `port-assets` also copies a texture's `_connected` CT sheet; `port-data --glob` takes shell globs
  (`*chassis*,*sail*`) as well as a regex.

## Unreleased - List filter and attribute filter

Tested in game by the owner (2026-12-14).

- **Items:** `create:filter` (List Filter) and `create:attribute_filter`, Create's recipes (nugget-wool-nugget: iron
  for the list filter, brass for the attribute filter), the clear-by-crafting recipes, models, textures, creative tab, all of
  Create's filter / item-attribute lang keys.
- **Menus / screens:** Create's `MenuBase` / `GhostItemMenu` / `HeldItemGhostItemMenu` (`foundation/gui/menu`),
  `FilterMenu` / `AttributeFilterMenu`, `AllMenuTypes` (ids `filter`, `attribute_filter`; NeoForge
  `IMenuTypeExtension`), screens from Create-Fly's 26.1 code (`AbstractSimiContainerScreen`, `Label`,
  `AbstractFilterScreen`, `FilterScreen`, `AttributeFilterScreen`) bound with `RegisterMenuScreensEvent`. The big item
  beside the screen is drawn as a scaled GUI item (no Catnip `GuiGameElement`). No JEI ghost-item drag handler yet.
- **Packets:** `FilterScreenPacket` (`configure_filter`), `GhostItemSubmitPacket` (`submit_ghost_item`),
  `ClearMenuPacket` (`clear_container`), registered in `AllPackets`.
- **Data:** `AllDataComponents` `filter_items`, `filter_items_respect_nbt`, `filter_items_blacklist`,
  `attribute_filter_whitelist_mode`, `attribute_filter_matched_attributes` (Create's ids and codecs).
- **Item attributes:** `create:item_attribute_type` registry (`CreateBuiltInRegistries`, synced) with all 25 of
  Create's types (`AllItemAttributeTypes`, DeferredRegister). 26.1.2 changes: equipable from the `equippable`
  component, fuel from `level.fuelValues()`, smeltable / smokable / blastable from the recipe property sets, crushable
  through `CreateRecipeAccess` (works on the client), fluid contents through `Capabilities.Fluid.ITEM`, "added by"
  through `getCreatorModId(registries, stack)`.
- **FilterItemStack:** Create's list / attribute wrappers (`FilterItemStack.of` picks them); `isFilterItem()` is real
  now. `FilteringBehaviour` refunds a replaced filter item and uses up the applied one (Create's rules), and short
  clicks ignore the mechanical arm as in Create.
- Not ported: the package (address) filter, `ItemCopyingRecipe` (copying a filter's contents by crafting).
- **modkit:** `.modkit_env.sh` (per-machine kit paths) is untracked and gitignored, as the docs already said; a
  committed copy pointing at another machine's kit made `check` report ~120 false `UNRESOLVED` and the BASIN wiring
  errors. `sig` / `wiring` now print one `ERR SKIPPED ... run modkit env` line when the source dirs are missing.
  Three unused `Nullable` imports removed.

## Unreleased - Honey and chocolate fluids, pump honey, lava stone generation

Tested in game by the owner (2026-12-14).

- **Fluids:** `AllFluids` with Create's honey and chocolate: source + flowing fluid, placeable liquid block, bucket
  (dispensers place it and keep the empty bucket, as Create), Create's viscosity / density / flow settings, still /
  flow textures (26.1 `FluidModel`, `CreateClient.registerFluidModels`; textures added to the block atlas), `c:honey` /
  `c:chocolate` fluid tags, `c:buckets/*` item tags, lang, creative tab. Custom fog colour is not ported (vanilla fog).
- **Stone generation (Create's lava interactions):** flowing honey meeting lava makes **limestone**, flowing
  chocolate meeting lava makes **scoria**, source blocks make obsidian (`FluidInteractionRegistry`), so drills see
  them as generators too (cobblegen optimisation). Same results where these fluids meet lava in pipes and at open pipe
  ends (`FluidReactions`).
- **Pumps / open pipe ends:** pull 250 mB of honey from a full beehive or bee nest and empty it (`VanillaFluidTargets`).
- **Milk:** NeoForge's milk fluid is switched on, as Create does (chocolate mixing).
- **Recipes:** mixing honey block -> 1000 mB honey and cocoa + sugar + milk -> chocolate (heated); compacting 1000 mB
  honey -> honey block; emptying / filling honey bottles. Not ported (their items aren't): bar of chocolate, honeyed
  apple, chocolate glazed berries.
- **modkit check:** sees ids that one helper / constructor registers several times (`AllFluids.Placeable`: fluid,
  block, bucket) and `noLootTable` inside helpers.

## Unreleased - Mechanical drill + cobblestone generator optimisation

Tested in game by the owner (2026-12-14).

- **Landed:** `content/kinetics/drill/`: `DrillBlock` (stationary drill: breaks the block in front, hurts entities
  inside (`create:mechanical_drill` damage, bypasses armour), line placement helper; **waterloggable**, as Create),
  `DrillBlockEntity`, `DrillRenderer` (head turns; extract / submit), block, item, block entity type, stress impact
  4, renderer, recipe, loot, models, textures, lang (name, death messages). Contraption drilling is not ported.
- **Cobblegen optimisation (Create 6.0.10):** `CobbleGenOptimisation` + `CobbleGenLevel`. A drill facing a block that a
  fluid interaction keeps regenerating, with a belt / depot / hopper under the target or an upward chute above it,
  hands the drops straight to that inventory and never breaks the block: no block update, no fluid tick, no
  regeneration. The result block is worked out by running NeoForge's registered fluid interactions against a level
  wrapper that only records writes. Port change: NeoForge's private `FluidInteractionRegistry.INTERACTIONS` is read
  by reflection (no mixins); if that ever fails the drill just breaks blocks normally. Cache cleared on world unload.
- **Catnip:** `foundation/lib/levelWrappers/WrappedLevel` + `DummyLevelEntityGetter` (from Create-Fly's 26.1.2 Catnip,
  MIT; NeoForge `dragonParts` signature; `addFreshEntity` does not re-home the entity).
- **Saw:** uses `DrillBlock.getDamage` (its temporary copy removed), as in Create.

## Unreleased - Waterlogging pass

Compiled (`compileJava`, `modkit check` clean), not tested in game. Every ported block that Create makes waterloggable
now is, checked against Create's class tree (directly or by inheritance).

- **Added (were missing):** shafts and cogwheels (`AbstractShaftBlock`: shaft, cogwheel, large cogwheel), powered shaft
  (steam engine; keeps the water when it turns back into a shaft and when a shaft becomes one), depot. Same as Create:
  `WATERLOGGED` state, water fluid state, water ticks from `updateShape`, waterlogged when placed in water.
- **Fixed:** placement helpers (shaft / cog line placement, girders, every `PlacementOffset.placeInWorld`) now waterlog
  the placed block in water, as Catnip does; waterlogged glass fluid pipes schedule water ticks (Create misses this
  one, so water around them did not flow).
- **Shaft + metal girder:** using a girder on a horizontal shaft makes a girder encased shaft, keeping the water (Create's
  `ShaftBlock.useItemOn`).
- Already right, unchanged: belts, chutes, funnels (all kinds), fluid pipes, pump, steam engine, girders.
- Not waterloggable in Create, so not here either: encased shafts / cogs, gearbox, casings, the hydro dam (port addition,
  full blocks).

## Unreleased - Metal girders

Tested in game by the owner (2026-12-14).

- **Landed:** `content/decoration/girder/`: `GirderBlock` (beams, poles, top / bottom caps, waterlogging, joins walls,
  lanterns, chains, ceiling / floor attached blocks, chutes and full faces), `GirderEncasedShaftBlock` (use a shaft on a
  girder; wrench gives it back), `GirderPlacementHelper` (line placement), `GirderWrenchBehavior` (wrench toggles the
  vertical joins; preview outline is the port's Outliner placeholder), `GirderCTBehaviour` + `ConnectedGirderModel`
  (pole CT and side brackets, as `collectParts`). Blocks `metal_girder`, `metal_girder_encased_shaft` (on the
  `ENCASED_SHAFT` block entity type), item, creative tab, recipe (8 from 3 iron plates + 3 andesite alloy), loot,
  models, textures, lang. `AllShapes.GIRDER_BEAM` / `GIRDER_BEAM_SHAFT` / `GIRDER_CROSS`, `AllSpriteShifts.GIRDER_POLE`,
  `AllPartialModels.METAL_GIRDER_BRACKETS`, `Iterate.directionsInAxis`, `AllBlocks.softMetal`.
- **Not joined yet** (their blocks are not ported): nixie tubes, placards, flap displays, brackets, girdable tracks.
  No Extendo Grip range bonus, no schematic item requirement.
- **modkit:** `resfix` no longer writes item definitions for sub-folder item models (it made `items/wrench/gear.json`).

## Unreleased - Addon API, round 2

Compiled (`compileJava`), not tested in game. Create's own blocks behave as before except where marked "new in game".

- **Addon hooks:** `AllCTBehaviours.connectedTextures` / `casingConnectivity` / `blockModel` / `casing` (Create's Registrate
  CT hooks, for addon blocks); `AllPartialModels.DirectionalPartial.of` / `.horizontal`.
- **Item descriptions (new in game):** every Create item gets its hold-Shift description (`CreateClient.onClientSetup`, as
  Create's registrate tooltip factory); 18 `*.tooltip.*` lang keys for the 6 ported items that have one. `KineticStats`
  not ported.
- **Spouting (new in game):** `api/behaviour/spouting` (`BlockSpoutingBehaviour`, `StateChangingBehavior`,
  `CauldronSpoutingBehavior`), `AllBlockSpoutingBehaviours`; the spout fills cauldrons, water cauldron levels, farmland
  moisture and dirt to mud two blocks below, as Create. No Tinkers' casting compat.
- **Open pipe effects (new in game):** `api/effect/OpenPipeEffectHandler`, `impl/effect` water (puts out fires and burning
  entities), lava (sets entities alight), milk (clears effects; port change: all effects, NeoForge 26.1 has no
  `EffectCures`), `AllOpenPipeEffectHandlers`; applied when the open end's fill commits. No potion / tea handlers (no
  such fluids yet).
- **Tooling / docs:** `modkit addon-gap SRC` (`tools/modkit/addongap.py`); `docs/ADDON_GUIDE.md`; AGENTS.md row.
- **From the addon scans (Creative Engineering, unpublished_work, Cog & Cultivar):** `AllSpecialTextures` + `textures/special/`;
  rules `ctmodel_import` / `ctmodel` (Create's `CTModel` -> `CTBlockStateModel`).

## Unreleased - Addon API for Blightworks

Compiled (`compileJava`), not tested in game. Nothing in Create's own behaviour changes.

- **Landed:** `api/registry/SimpleRegistry` + `impl/registry/SimpleRegistryImpl`, `TagProviderImpl` (as Create; `get(StateHolder)`
  handles block and fluid states, no mixin accessor). `BlockStressValues.IMPACTS` / `CAPACITIES`: a registered value wins, else the
  stress config as before. `foundation/item/TooltipModifier` + `ItemDescription` (hold-Shift summaries), run from
  `CreateClient.onTooltip`; lang `tooltip.holdForDescription` / `holdForControls` / `keyShift` / `keyCtrl`.
  `foundation/lib/lang/FontHelper.Palette`, `TooltipHelper.cutStringTextComponent`. `HorizontalAxisKineticBlock`.
  `AllPartialModels.Partial.of(id)` (Flywheel's `PartialModel.of`). Create's `bracket_metal` / `bracket_plate_metal` textures.
- **modkit:** rules `dirprop_create`, `bet_builder`, `deferred_props`, `lightblock_override`, `skylight_override`, `maxlight`;
  `structural.py` writes `net.minecraft.world.level.redstone.@Nullable Orientation` (was a javac error).
## Unreleased - Contraption prep: collision, SimpleRegistry, structure transforms (C0)

Not compiled in game: `modkit check` clean, javac 0 errors (`errcount`). Branch `handoff/C0` (on
`plan/contraption-prep`, which is on `handoff/M4`). Nothing new to place: plumbing for the contraption core.

- **Landed (Create classes, same packages):** `foundation/collision/` (`Matrix3d`, `OrientedBB`,
  `ContinuousOBBCollider`, `CollisionList`); `foundation/utility/ServerSpeedProvider`; `api/registry/SimpleRegistry`
  + `impl/registry/SimpleRegistryImpl`, `TagProviderImpl`; `api/contraption/transformable/` (`TransformableBlock`,
  `TransformableBlockEntity`, `MovedBlockTransformerRegistries`); `content/contraptions/StructureTransform`;
  `foundation/block/WrenchableDirectionalBlock`, `IHaveBigOutline`; `BulkScrollValueBehaviour`; `AllTags` with
  `AllBlockTags.BRITTLE`, `MOVABLE_EMPTY_COLLIDER`, `NON_MOVABLE` (Create's enum shape) and their tag files.
- **ServerSpeedProvider wired:** clientbound `server_speed` payload in `AllPackets`; server tick from `Create`
  (`ServerTickEvent.Post`), client tick from `CreateClient`; config `server.tickrateSyncTimer` (20, min 5, as Create);
  `BeltInventory` scales client-side item movement by it again (Create's line). As in Create, the factor starts at 0,
  so belt items stand still client-side for about two sync intervals after joining.
- **Retrofit:** Create's contraption `transform` is back on `DirectionalAxisKineticBlock`, `EncasedCogwheelBlock`,
  `ChainDriveBlock`, `BeltBlock` (+ `transformInner`), `FluidPipeBlock`, `EncasedPipeBlock` (+
  `FluidPipeBlockRotation.transform`), `SequencedGearshiftBlock`, `ArmBlockEntity` (+ `ArmInteractionPoint.transformPos`,
  on the port's codec-stored relative `Pos`). Javadoc "not ported" notes updated.
- **Differences from Create:** `SimpleRegistryImpl` reads a state's owner with `getBlock()` / `getType()` (no mixins);
  `ChainDriveBlock.transform` skips the mirror when the transform has none (Create passes the null mirror to `mirror`,
  which would throw); `FluidPipeBlockEntity` gets no transform (it only moves brackets, not ported); `AllTags` holds
  only the three contraption tags (the port's earlier tag keys stay where they are).
- **Tools:** `port-data --optional-missing` (tags: unported entries written `required: false`) and `check` skips
  such optional entries; learned call rewrites with a `Type.$n` argument (e.g. `Direction.$3`) now only fire on a
  constant argument (`port` had turned `rotationAxis` into `Direction.rotationAxis`); `modkit add-import FILE FQN..`
  (sorted insert, nothing else moves; for shared files).
- **Open questions:** none.

## Unreleased - Hand crank, valve handles, sequenced gearshift, rotation speed controller (M4)

Not compiled in game: `modkit check` clean, javac 0 errors (`errcount`), model UVs clean. Branch `handoff/M4` (on
`fix/ibe-client-tick`; no per-block `getTicker` overrides).

- **Landed:** `content/kinetics/crank/` (`HandCrankBlock(Entity)`, `ValveHandleBlock(Entity)`, `HandCrankRenderer` for
  both), `content/kinetics/transmission/sequencer/` (block, BE, `Instruction`, `SequencerInstructions`,
  `InstructionSpeedModifiers`, `OnIsPoweredResult`, `SequencedGearshiftScreen`, `ConfigureSequencedGearshiftPacket`),
  `content/kinetics/speedController/` (block, BE, renderer), `content/kinetics/base/HorizontalAxisKineticBlock`.
  Registered: blocks, items (creative tab after the chain gearshift / creative motor), BE types (valve handle type
  covers copper + 16 dyed), renderers (sequencer uses `SplitShaftRenderer`), partials, `cranking` sound,
  `crankHungerMultiplier` config, stress capacity 8 for crank / valve handles, payload, mineable tags, lang. Staged
  `handoff/M4` assets / recipes / loot / tags installed; Create's dye recipes (`<colour>_valve_handle_from_other_valve_handle`, `copper_valve_handle_from_others`) copied with `port-data` (they were not staged).
- **Create API restored:** `KineticBlockEntity.sequenceContext` (+ `copySequenceContextFrom`, `syncSequenceContext`,
  save key `Sequence`), `RotationPropagator` large cog <-> speed controller link (and `isConnected`),
  `CogWheelBlock` placement axis on a speed controller.
- **Foundation (reusable):** `foundation.lib.gui.AbstractSimiScreen`, `TickableGuiEventListener`,
  `widget.AbstractSimiWidget`, `element.ScreenElement` (Catnip, from Create Fly's 26.1 code); Create's
  `foundation.gui.widget.ScrollInput`, `SelectionScrollInput`, `IconButton`; `AllGuiTextures` sequencer + button
  regions (`sequencer.png`, `widgets.png` copied); `AllIcons` is a `ScreenElement`; `AllShapes.CRANK`,
  `VALVE_HANDLE`, `SPEED_CONTROLLER`; `AllBlocks.softMetal` (gold block properties).
- **Port changes (26.1.2):** crank "lost its support" check in `updateShape` (breaks with drops; `neighborChanged`
  has no neighbour position), likewise the speed controller's bracket refresh; render shape `INVISIBLE` for crank /
  valve (renderer draws the model); renderers on extract / render state / submit, no Flywheel visuals; cranking sound
  from `tick()` on the client (port KBE has no `tickAudio`); valve recolouring keeps the BE through
  `shouldChangedStateKeepBlockEntity`; valve right-click handler registered in `Create` (`EventPriority.LOW`);
  `SequenceContext` and the instruction list stored through codecs with Create's keys; the sequencer screen draws the
  5x item with `GuiGraphicsExtractor.item`; `ScrollInput` has no `writingTo(Label)` yet.
- **Not ported:** ComputerCraft peripherals (sequencer, speed controller), advancements, extendo grip hunger
  exemption, `brittle` tag / `TransformableBlock` (contraptions), generator-speed goggle hints.
- **Tools:** `modkit tidy-imports` (dedupe / drop unused / group imports after hand edits); the asset scan now sees ids
  registered in a `DyeColor` loop (`colour.getSerializedName() + "_x"`) and their block items; `register` output
  `softMetal(p)` now resolves (helper added); rule `renderShape_animated` (`ENTITYBLOCK_ANIMATED` -> `INVISIBLE`).
- Dyed valve handles are in creative search only (`SEARCH_TAB_ONLY`, as in Create); the tab shows copper.
- **Open questions:** the valve handle sets a `sequenceContext` that nothing reads until contraptions exist.

## Unreleased - Block entities tick on both sides (fix/ibe-client-tick)

Not compiled in game: `modkit check` clean, javac 0 errors (`errcount`, JDK 25). Branch `fix/ibe-client-tick`.

- **Fix:** `IBE.getTicker` now ticks every `SmartBlockEntity` on both sides, like Create's `SmartBlockEntityTicker`
  (sets the level if missing, then `tick()`). The arm's client-side angle code now runs, so it animates.
- **Audit:** every `tick` / `lazyTick` / `initialize` in the port compared with Create 6.0.11. Two classes would have
  done server work on the client and are fixed: millstone (Create's `if (level.isClientSide()) { spawnParticles();
  return; }` restored; it would have run recipes client-side) and encased fan (`tickAirCurrent(!level.isClientSide())`).
  The rest already guard as Create does.
- **Removed `getTicker` overrides** that only re-added ticking: basin, chute, depot, funnel, pump, spout, fluid /
  glass / encased pipes, fluid tank, item drain, crushing wheel controller, deployer, saw, belt, steam engine,
  powered shaft, press, mixer, millstone, gauge, fan. Their client-half methods went with them: press /
  millstone / fan `clientTick` (now inside `tick()`), the mixer's sound is now in `tick()` (client only), and the
  gauge dial is in `GaugeBlockEntity.tick()` (both sides, as in Create).
- **Kept:** `BlazeBurnerBlock.getTicker` (port addition: no ticker for an empty burner, `HEAT_LEVEL NONE`; otherwise
  `IBE.super`).
- **Tools:** `modkit check` (wiring) replaces `CLIENT_TICK` with `TICKER_OVERRIDE` (WRN: a `getTicker` override that
  re-adds a tick) and `IBE_TICK_SIDE` (ERR: IBE made one-sided again). `errcount` picks a JDK 25 javac itself (Java 21
  `javac` gives ~8.6k bogus errors on 26.1.2 jars). `docs/PORTING_NOTES.md`: "SmartBlockEntities tick on both sides".
- **Behaviour change to watch:** kinetic blocks that never ticked on the client now do (shafts, cogs, gearboxes, motors,
  water wheels, vault, chain drives, hydro dam housing). Their tick code is Create's or guarded; no visible change expected.

## Unreleased - Mechanical arm (M3)

Not compiled and not tested (no build in the hand-off sandbox): `modkit check` is clean, nothing more. Branch `handoff/M3`.

- **Landed:** `content/kinetics/mechanicalArm/` - `ArmBlock` (floor / ceiling, goggles, take the held item), `ArmBlockEntity`
  (same logic, ids and save keys as Create; scroll option behaviour `SelectionMode`), `ArmItem`, `ArmRenderer`,
  `ArmAngleTarget`, `ArmInteractionPoint` / `ArmInteractionPointType`, `AllArmInteractionPointTypes`,
  `ArmInteractionPointHandler` (client selection + outline), `ArmPlacementPacket`. Registered: block, item (creative
  tab after the item vault), block entity type, shapes, `ARM_*` partials, `mechanicalArmRange` (5) and stress impact 2
  (`mechanical_arm`), mineable by pickaxe / axe, renderer, payloads, lang. Staged `handoff/M3` assets installed.
- **Targets ported:** belt, depot, chute, funnel, basin, blaze burner, deployer, crushing wheels, millstone, jukebox,
  composter, campfire, respawn anchor, saw (M2 is merged; spinning, facing up), any inventory. Not ported (their
  blocks are not in the port): crafter, packager / repackager, weighted ejector / track station as depot targets, and the "not under a belt
  tunnel" condition of the belt target (no tunnels in the port).
- **Outliner:** main's same-API placeholder `foundation.lib.outliner.Outliner` now draws `showAABB` (12 vanilla edge
  lines on `SubmitCustomGeometryEvent`, `ttl` ticks, fixed 3 px; `lineWidth` kept but unused); `tickOutlines()` and
  `submit(event)` are called from `CreateClient`. Other outline kinds are still no-ops; not Create-Fly's (Flywheel-bound).
- **Port changes (26.1.2):** NBT with `ValueInput` / `ValueOutput` (interaction points are a `List<CompoundTag>` stored with
  `CompoundTag.CODEC`); item access on the transfer API (`ResourceHandler<ItemResource>`, `ItemHelper.insertItemStacked`,
  `ArmInteractionPoint.extractFrom`); arm interaction point types in an id-keyed map in `ArmInteractionPointType`
  (ids `create:basin` ... as in Create; sorted once in common setup by `AllArmInteractionPointTypes.init()`), no custom
  registry; campfire through 26.1.2's `placeFood`, composter through NeoForge's `ComposterWrapper`; blaze burner through
  `BlazeBurnerBlock.tryInsert(..., leftover[])`; no Flywheel (`ArmVisual`): one renderer path (Create's non-Flywheel
  one) as `extract -> render state -> submit`; `canAttackBlock` is `Item.canDestroyBlock`; the render box is
  `ArmRenderer.getRenderBoundingBox` (inflate 3); `ArmPlacementPacket` is a NeoForge payload and the server ignores it
  from a spectator / player who cannot build / player over 64 blocks away (Create trusts the client).
- **Not done:** the rainbow tint of the dancing arm (movement is kept; no per-part colour in the port), advancements
  (Busy Hands, Combust-o-Tron, Organize-o-Tron, Musical Arm), contraption movement and `transform`, schematic
  `writeSafe`, ponder text, the other arm lang keys (ponder, advancement).
- **Test:** place an arm, hold it before placing and right-click a depot (blue) and a chest (yellow twice) - outlines in
  the mode colours, status text, left-click deselects; place: items move depot -> chest; belt -> belt; arm feeding a
  basin / deployer; wrench on the placed arm shows its selection; the three modes via the value panel; out-of-range
  points are dropped with a message; redstone lock; goggles on the claw; right-click takes the held item; break the arm
  with an item (drops it); a jukebox target with a record makes it dance.
- **Open questions:** none blocking. If the dancing arm should be tinted, the port needs a per-part tint (a tint
  index in the arm partial models would do it).

## Unreleased - Marble (port addition)


- **Blocks (19):** `marble` (four natural base variants, picked per block like asurine / crimsite / ochrum / veridium),
  cut, polished cut, cut bricks, small bricks (each with stairs, slab, wall), layered, pillar. Same patterns, recipes
  (stonecutting from the `create:stone_types/marble` tag, crafted stairs / slab / wall, slab recycling), drops (itself),
  pickaxe / stairs / slabs / walls tags and connected textures (layered, pillar, caps) as the other palette stones.
  Properties are diorite's (hardness 1.5, resistance 6, stone sound), map colour quartz.
- **Textures (15, all new):** a cool white-grey ramp with grey veins, made from limestone's structure (grout, bevels, the
  connected-texture sheets) so it fits the set. Veins are on the base, cut, polished, bricks and slab and tile without a
  seam; polished and slab have a diagonal sheen; layered / pillar / caps are recoloured only (veins would break at every
  connected join). `tools/marble/marble_textures.py` makes them.
- **Worldgen:** its own feature `create:striated_marble` (Create's `striated_ores_*` data is untouched): overworld,
  1 in 60 chunks, y -30..70, size 32, the same `create:layered_ore` blobs and the same `worldgen.disableWorldGen` switch.
  Pattern: marble (weight 4, 2-5 thick) banded with calcite (2, 1-3), Create's limestone (1, 1-2) and stone / deepslate
  (1, 1-2), so the blob grades into the surrounding rock. For scale, each of Create's six overworld patterns is about
  1 in 108 chunks.
- **Tooling:** `tools/marble/gen_marble.py` clones asurine's JSON set as marble (156 files), adds marble to the shared
  tag lists and `en_us.json`, writes the textures and worldgen JSON, adds `Stone.MARBLE` and the registrations to
  `AllPaletteBlocks`, and these docs. Re-runnable; shared files are patched in place. `AllCTBehaviours` picks marble up
  from `Stone.values()`.
- **Not done:** no crafting route to marble (only found in the world, like Create's natural stones); no marble-specific
  recipes beyond the palette set; the textures are generated and may want a hand pass.
- **Test:** new world; the creative tab shows 19 marble blocks between limestone and ochrum; place each (the base picks a
  random variant, the pillar rotates, layered / pillar connect, polished slab and stairs look right); stonecut a marble
  block into every other marble variant; explore caves y -30..70 for banded white blobs with calcite and limestone
  bands; set `worldgen.disableWorldGen = true` and make a new world: no marble.

## Unreleased - foundation.lib: NBTHelper, Lang, CatnipServices, TransformStack (for M3 and later tasks)

Code added, not used by any block yet (compiles; nothing to test in game until a ported feature calls it).

- `foundation.lib.nbt.NBTHelper` (Catnip API + ValueInput/ValueOutput overloads, item lists on 26.1 codecs),
  `foundation.utility.Lang`, `foundation.lib.platform.CatnipServices`, `foundation.lib.transform.*` (Flywheel's
  TransformStack family; `licenses/Flywheel-LICENSE` added). Create uses NBTHelper ~290x, Lang.asId 78x and
  TransformStack chains in most renderers, so ported files now only need an import change.
- `foundation.lib.codecs.CatnipStreamCodecs`/`CatnipStreamCodecBuilders` (adapted; `VEC3`, `VEC3I`, `ROTATION` restored).
- `foundation.lib.outliner.Outliner`: same-API placeholder that draws nothing (highlights invisible until the renderer is ported).
- Rule `catnip_packet_base_imports` deletes Catnip packet-base imports (port packets are NeoForge payload records).
- Mechanical arm trial (convert drafts + port_imports + xform, ArmVisual dropped): 149 -> 66 errors; what's left is
  registrations, unported block types (crafter, tunnel, StructureTransform) and a few 26.1 leftovers.
- `tools/port_imports.py` maps `net.createmod.catnip.lang.Lang` and `dev.engine_room.flywheel.lib.transform.*`;
  `docs/catnip-replacements.md` updated.

## Unreleased - modkit fixes from an M3 (mechanical arm) trial

Tooling only. Trial on M3 with the new tools (not a port): `needs` gives the arm's full vanilla/NeoForge change list
without reading sources; compiled against the port, the stored `convert` drafts leave 259 errors, `modkit port` 151,
`port` on top of the `convert` drafts 149. For Create classes `port` stays the starting point: what remains is
Create infrastructure, not 26.1 (registrations, Flywheel visuals, Catnip helpers the port lacks).

- **`oldcp`** passes `--no-configuration-cache` (this repo has the cache on; the classpath task failed).
- **Rules `award` / `awardables`** leave `; // ... removed` instead of deleting the line: the call can be the whole
  body of a brace-less `if` (ArmBlockEntity), which left invalid code.
- Create drafts regenerated with the fixed rules.

## Unreleased - portdata: Create 1.21.1 indexed for agents; curated map overrides

Tooling and data only.

- **`tools/modkit/portdata/create-1.21.1.jsonl.gz`** + `docs/porting-data/CREATE_API_CHANGES.md`: Create 6.0.11 resolved
  with javac against its 1.21.1 classpath (Registrate and CC: Tweaked unavailable in the sandbox: refs through them are
  skipped), every changed MC/NeoForge member and class per Create class (1,239 classes) with lines, status, top
  replacement. `modkit needs <Class>`.
- **`tools/modkit/portdata/create-1.21.1-drafts.tar.gz`**: `convert` drafts of the 1,681 unported Create classes + the
  full report. `modkit draft <Class>`.
- **`tools/modkit/mapdb/overrides.json`**: curated mappings loaded before the computed ones (ItemInteractionResult ->
  InteractionResult and its constants, GuiGraphics -> GuiGraphicsExtractor + drawString/renderItem,
  LightTexture.FULL_BRIGHT). Add one whenever the same hand fix comes up twice.
- `convert/usage.py`: the usage index builder, for any resolved mod.
- **NBT templates** (`convert/templates.json`): `CompoundTag`/`ListTag` getters that now return Optional ->
  `getIntOr(k, 0)` / `getBooleanOr(k, false)` / `getCompoundOrEmpty(k)` / `getListOrEmpty(k)`... (same defaults as
  1.21.1), `contains(k, type)` -> `contains(k)`. On Create: 798 template edits; flagged lines 7,623 -> 5,588 with the
  overrides.
- **More templates**: `getUUID` / `putUUID` / `hasUUID` -> `UUIDUtil.CODEC` read/store (same format),
  `NbtUtils.writeBlockPos` -> the `IntArrayTag` it used to write.
- **mapdb**: a class whose simple name moved to exactly one new package counts as moved at >= 0.88 even when its
  members changed (RenderType, BlockAndTintGetter, AbstractMinecart, BakedQuad: ~580 uses in Create); member changes
  are flagged per member. Create flagged lines now 4,672; Hallmarked tool-only 172 -> 163; Workbench Wisdom 82.
- **Fixer `block_overrides_26_1`**: `updateShape` (LevelReader + ScheduledTickAccess + RandomSource, reordered;
  `level.scheduleTick` -> `tickAccess.scheduleTick`; super calls reordered; writes through the level flagged) and
  `neighborChanged` (neighbour BlockPos -> `@Nullable Orientation`; uses of the old position flagged). 104 headers in
  Create. Header patterns skip the `// PORT` notes convert puts on header lines.

## Unreleased - modkit: trial port of Workbench Wisdom; fixers, templates, resfix, shims

Tooling and docs only. Trial: kragnoth/workbench-wisdom ported to 26.1.2 with the toolkit (branch `26.1.2`, builds
clean). Tool-only errors 192 -> 82 (Hallmarked 196 -> 172 with the same changes).

- **`convert/structural.py`**: fixers run by `convert`: Recipe classes (assemble, generic getSerializer/getType,
  placementInfo / recipeBookCategory / showNotification / group, dropped @Override), anonymous RecipeSerializer ->
  record, SimpleJsonResourceReloadListener (codec + FileToIdConverter), JEI 19 -> 29 (gated on JEI's import).
- **`convert/templates.json`**: expression templates for exact old members (`Ingredient.getItems()`).
- **`modkit resfix`**: recipe ingredients -> strings / `"#tag"`, missing item definitions.
- **`tools/modkit/shims/ItemKinds.java`**: ArmorItem / TieredItem / Tiers / Equipable -> data components.
- **Rules**: `ItemStack.STRICT_CODEC`, `renderErrorIcon`, `super.renderLabels`, `blitSprite` pipeline. Rules now
  run on code only (PORT notes no longer rewritten into false claims), and `xform` outside this repo loads them.
- **mapdb**: a member that still exists but vanilla stopped using keeps `callers_moved` (was mislabelled
  `resignatured`, e.g. `ItemStack.STREAM_CODEC`).

## Unreleased - AGENTS.md, modkit oldcp / errcount

Tooling and docs only.

- **`AGENTS.md`** (repo root): the entry point for every agent: what lives where in `tools/modkit/` (API map,
  converter, rules, learned data), and the recipe for porting any mod 1.21.1 -> 26.1.2. README, `docs/AGENT_GUIDE.md`
  and `docs/handoff/README.md` point to it; the guide's tool table lists `map`, `convert`, `oldcp`, `errcount`.
- **`modkit oldcp PROJECT --out cp.txt`**: compile classpath of a Gradle project (old or new branch of a mod) through
  an init script (the project isn't edited); runs `createMinecraftArtifacts` first.
- **`modkit errcount SRC --cp @cp.txt`**: javac error count + kinds + missing symbols for a tree.

## Unreleased - modkit: convert (javac-exact resolver + mapdb rewriter)

Tooling only.

- **`modkit convert SRC --out DIR --cp @old_cp`**: `convert/Resolve.java` attributes the old source tree with javac
  against the old classpath and emits every Minecraft/NeoForge reference exactly (owner, descriptor, spans, receiver
  type, arguments, variables in scope, overrides, imports, type uses). `convert/convert.py` applies the mapdb by
  confidence (renames, class renames + imports, field -> accessor, moved statics, added/dropped parameters,
  override renames), only where the old code would not compile; the rest becomes `// PORT?` lines and a report.
  Then the xform rules run.
- mapdb: ships the new version's class hierarchy (`*.hier.tsv.gz`) so a method now declared on a new supertype
  (Registry -> HolderGetter) is recognised; body-overlap candidates with a different return type lose 0.2.
- Hallmarked 1.21.1 -> 26.1.2: 456 -> 196 javac errors in 8 s, 291 flagged lines, no wrong edits in the audit.

## Unreleased - modkit: mapdb, a permanent 1.21.1 -> 26.1.2 API map

Tooling only.

- **`tools/modkit/mapdb/`**: `Extract.java` (ASM) dumps classes, members and every method's references from the
  compiled jars; `build.py` classifies every used member: 12.2k removed, 1.9k resignatured, 417 inherited (now on a
  supertype), 243 private, 64 newly deprecated, 42 still present but abandoned by vanilla's own callers, 41k
  unchanged (`.same.tsv.gz`), plus 1.2k class rows with 58 detected renames (ResourceLocation -> Identifier...). Evidence: vanilla/NeoForge call sites that switched to something
  else, same name with a new signature, body overlap (renames), deprecation penalty, package moves. Rebuilding takes
  ~13 s.
- **`modkit map <Member...>`**: look up what replaced a member. **`modkit mapdb-build`**: rebuild for a version pair.
- **migrate / port** use the map as evidence (classes, methods, fields); same-arity renames at >= 0.90 are applied.
  On five Hallmarked 1.21.1 files: confident suggestions 14 -> 16 of 25 breaks, no break left without a candidate
  (EntityType.create(Level) -> create(Level, EntitySpawnReason) at 0.99, getOwnerUUID -> getOwnerReference,
  DataComponentPatch.get -> NeoForge's getPatch). Biggest gain is for mods modkit hasn't learned from yet.
- Checked against tonight's hand fixes: hurt -> hurtServer, moveTo -> snapTo, registryOrThrow -> lookupOrThrow,
  hasPermissions -> permissions().hasPermission, Inventory.items -> getNonEquipmentItems(), withPermission(int) ->
  withPermission(PermissionSet), setProfession/setLevel -> withProfession/withLevel, ResourceKey.location ->
  identifier: all ranked first.

## Unreleased - modkit: 26.1 GUI rules, moved-method guard (from the Hallmarked port)

Tooling only. Found while porting Hallmarked (a non-Create mod) with modkit.

- **Rules** (`modkit_rules.json`): screens / GUI (`GuiGraphics` -> `GuiGraphicsExtractor`, `drawString` -> `text`,
  `blit` gets `RenderPipelines.GUI_TEXTURED`, `render` / `renderBg` / `renderLabels` / `renderTooltip` -> the
  `extract*` methods, `renderBg` becomes a public `extractBackground` calling super for the dimmed background,
  `mouseClicked` review note), `EventBusSubscriber` `bus =` attribute removed, `Ingredient.CODEC_NONEMPTY`,
  `getIngredientItems()`, `sidedSuccess` (nested arguments), `sendOverlayMessage(x, true/false)`, `MobSpawnType`,
  `ResourceLocationArgument`.
- **migrate:** a method that vanished from a class but exists with the same name and signature on another class is
  now proposed as moved (95) and no longer auto-renamed to a same-signature sibling (it turned
  `PacketDistributor.sendToServer` into `sendToAllPlayers`: client packets would have gone nowhere).
- **render_port:** an `ItemRenderer` kept in a field (`this.items = context.getItemRenderer()`) is converted too.

## Unreleased - modkit: predictive porting tools

Branch `tooling/predictive`. Not compiled. Measured by replaying ports from scratch and counting `modkit check` errors
before any hand edit: M2 (saw, from the pre-M2 commit) 129 -> 15; M3-M6 (not tuned on) 54 / 90 / 64 / 45 -> 41 / 67 /
47 / 23.

- **Learned ports:** Sophisticated Storage, Sophisticated Backpacks, Mekanism and AE2 (1.21.1 -> 26.1.2) added to
  `learned_ports.json` (renames 170 -> 303, call rewrites 37 -> 88, override changes 293 -> 567); project file
  re-learned including M2. Their BE renderers gave the 26.1.2 conversion table `render_port.py` uses.
- **`port`:** new `portfix.py` step (ProcessingInventory receiver renames, strips contraption / ponder / JEI-animation
  methods, Catnip packets -> NeoForge payloads, auto imports, dead imports) and `render_port.py` (renderSafe
  renderers -> extract / state / submit drafts that keep Create's body). About 40 new rules in `modkit_rules.json`
  (config accessors, advancements, isVirtual, entityInside / fall-on, ItemStack NBT, crafting remainder, playAt,
  hurt, ItemInteractionResult, CatnipServices.NETWORK sends, nested-argument `has` / `isIn` / `hasBlockSolidSide`).
- **New commands:** `register` (registry wiring from Create's Registrate entries, see MODKIT.md), `task` (a hand-off
  job end to end), `wiring` (also in `check`: recipe sync / JEI coverage, client tickers).
- **Port code (Create API restored, used by converted drafts):** `IBE.withBlockEntityDo` / `onBlockEntityUse` /
  `onBlockEntityUseItemOn` / `getBlockEntityOptional`; `KineticBlockEntityRenderer.shaft` /
  `kineticRotationTransform` / `standardKineticRotationTransform` / `renderRotatingBuffer` (26.1.2 shapes: submit +
  partial tick; no overstress colouring).
- **Not done (by design, token cost vs gain):** AllTags (no M3-M6 class uses it), custom Create registries
  (ARM_INTERACTION_POINT_TYPE), NBT list / ValueIO conversions (case by case), dyed variant blocks registered in loops.

## Unreleased - Mechanical saw (M2)

Branch `handoff/M2`. Not compiled or tested in game.

- **What landed:** Create's mechanical saw, stationary (block, block entity, renderer, filter slot, `create:cutting`
  recipe type, tree cutter, block breaking). Facing up it cuts what belts, funnels, chutes or thrown items bring in and
  hands the results to the next belt / depot / funnel in its direction, or drops them; facing sideways it breaks the
  block in front and fells whole trees (drops are flung away from the saw). Hurts entities inside (`create:mechanical_saw`
  damage type, bypasses armour, Create's death messages). 4 SU, axe or pickaxe. Creative tab after the deployer.
- **Recipes:** `create:cutting` registered like milling, synced to the client (`Create.onDatapackSync`). The 32 staged
  cutting recipes and the saw's crafting recipe / loot table installed from `handoff/M2`. Create builds its vanilla
  wood cutting recipes at load time (`RuntimeDataGenerator.cuttingRecipes`); the port has no dynamic pack, so
  `tools/gen_wood_cutting.py` writes the same recipes (same ids, under `cutting/runtime_generated/compat/minecraft/`)
  as static JSON from the 26.1.2 item list (154 files). Stonecutting runs on the saw while `allowStonecuttingOnSaw` is
  on (new config, default true, as Create); `bulkCutting` (default false) as Create.
- **JEI:** "Sawing" category (`create:cutting`, saw as catalyst); the saw is a catalyst of the vanilla stonecutting
  category (Create's separate "Block cutting" category is not ported).
- **Shared code:** `BlockBreakingKineticBlockEntity`, `AbstractBlockBreakQueue` (for the drill later), Create's
  `BlockHelper.destroyBlock` / `destroyBlockAs`; block tags `create:roots`, `create:solid_crops`,
  `create:tree_attachments` (as Java `TagKey`s on `TreeCutter`, the port has no `AllTags`). Sounds
  `saw_activate_wood` / `saw_activate_stone` (vanilla events, as Create's `playExisting`).
- **Port changes (26.1.2):** transfer-API `ProcessingInventory` (inserts through a transaction), `ValueOutput` /
  `ValueInput` NBT (same keys), new `entityInside` / `updateEntityMovementAfterFallOn` signatures, renderer on
  extract -> state -> submit (blade, shaft, items, filter item; no Flywheel visual), Create's `RecipeConditions`
  inlined in `SawBlockEntity` (26.1.2 recipes have no generic ingredient / result getters; stonecutting results via
  `SingleItemRecipe.assemble`), block entity ticks on both sides (particles, sounds), `DrillBlock.getDamage` copied
  into `SawBlock`, saw models carry `"render_type": "minecraft:cutout"` (Create: cutout-mipped layer).
- **Not ported:** contraption movement (`SawMovementBehaviour`, visuals, `renderInContraption`), ponder, advancements,
  package unboxing (no packages yet), dynamic trees compat (always off), modded wood cutting recipes.
- **Tooling:** modkit now indexes fields NeoForge patches add to vanilla classes (`Level.restoringBlockSnapshots` was a
  false NO_MEMBER), and flags imports of nested classes of a missing class (`com.simibubi.create.AllTags.AllBlockTags`
  passed before).
- **Test:** saw facing up between two belts: oak logs -> stripped oak logs; stripped logs -> 6 planks; stone with a
  stone brick stairs filter -> stairs only, no filter -> it cycles through the stonecutting results; the result lands on
  a depot at the far end. Reverse the speed: items travel the other way, reversed blade model. Saw facing sideways at a
  tree: the whole tree drops (logs + leaves drops), and a pumpkin / cactus / sugar cane in front breaks. JEI: Sawing
  category with the saw, and the saw listed on stonecutting. Walk into a running saw (damage, death message).
- **Belt / depot:** as in Create, no belt / depot callbacks (the task file's suggestion): the saw is fed directly
  (belt end, funnel, chute, thrown) and outputs onto the next belt or depot. Owner: same behaviour as Create only.

## Unreleased - Stone worldgen (W1)

Branch `worldgen`. Not compiled or tested in game. Create's own worldgen, for the natural stones the port already has.

- **What generates:** Create's striated blobs. Overworld (rarity 1 in 18 per chunk, y -30..70, `#minecraft:is_overworld`):
  scoria (with tuff / andesite / diorite), crimsite (tuff / deepslate / limestone), asurine (tuff / deepslate / calcite),
  veridium (tuff / andesite / smooth basalt), limestone (calcite / diorite / stone), ochrum (tuff / deepslate /
  dripstone). Nether (1 in 18, y 40..90, `#minecraft:is_nether`): scoria (blackstone / basalt) and scorchia (soul soil /
  soul sand / magma / basalt). Each blob is size 32, runs a random pattern, stacks along a random direction that tends
  to be horizontal, and is skipped at or above the ocean floor so it stays underground. Step `underground_ores`.
- **Ported classes** (`infrastructure/worldgen`, Create's package and names): `LayeredOreFeature` (`create:layered_ore`,
  algorithm and constants unchanged), `LayeredOreConfiguration`, `LayerPattern` (codec + weighted roll),
  `ConfigPlacementFilter` (`create:config_filter`), `AllFeatures`, `AllPlacementModifiers`.
- **Config:** `worldgen.disableWorldGen` (Create's `CWorldGen.disable`), read by `create:config_filter`, the last
  placement step of every feature. Zinc's placed feature now ends with it too, as in Create (it was missing here).
- **Data:** `data/create/worldgen/{configured_feature,placed_feature}/striated_ores_{overworld,nether}.json` and
  `neoforge/biome_modifier/striated_ores_*.json`. Byte-identical to Create's datagen output.
- **Tooling:** `tools/worldgen/gen_worldgen.py` holds Create's definitions (`AllLayerPatterns`, `AllConfiguredFeatures`,
  `AllPlacedFeatures`, `AllBiomeModifiers`) and writes the JSON; `--check` compares every file with Create's generated
  data in the Create snapshot (all 9 identical). Change a pattern, height or rarity there and re-run it.
- **Port changes (26.1.2):** Create's `LayerPattern.Builder` and `AllLayerPatterns` are not Java here (they only fed
  Create's datagen, which the port has no equivalent of; they live in the script). `OreConfiguration.TargetBlockState`
  has a private constructor and `OreFeature.canPlaceOre` is a public static on a class `LayeredOreFeature` does not
  extend, so the two small checks are kept in the feature. The data format needed no change from 1.21.1.
- **Not done:** vanilla-stone palettes; the generated world needs new chunks (existing chunks are untouched).
- **Test:** make a new world and explore caves / ravines at y -30..70: banded blobs of asurine, crimsite, veridium,
  ochrum, scoria and limestone between tuff, deepslate, calcite and so on; in the Nether, scoria / scorchia bands in
  netherrack; nothing bulging out at the surface. Then set `worldgen.disableWorldGen = true` and make another new world:
  no blobs and no zinc ore. The log should show no feature / codec errors at world load.

## Unreleased - Hydro dam and housing looks (clean Create style)

Merged to main. Compiled and tested in game by the owner (2026-12-13). Not in Create (port addition). Looks only; no change to the
water pass-through or kinetics.

- **Dam:** downstream crest set back 6 px above a sloped face (one element turned 20.556 degrees about x; 26.1.2
  takes any angle), an arched outlet in the bottom downstream cell, a grated deck (`hydro_dam_deck`, dark steel from
  Rust and Rebar's `rusted_grate_fresh`) between concrete curbs with iron railings (`hydro_dam_rail`) on both edges,
  faint panel joints every block on the concrete sheet. Spray (splash) and mist (cloud) particles at the outlet
  while the dam passes water (`HydroDamBlock.spawnSpray`, from every cell's `animateTick`).
- **Housing:** clean dark riveted steel (procedural, on Rust and Rebar's 32 px panel grid; replaces the rusted
  sheet), brass corner strips and top frame (`brass_block`), a gauge on the downstream face, a read-out on the top, a
  copper pipe down the front; the shaft groove is unchanged.
- **Shapes:** `HydroDamProfile` follows the new crest (set back, curbs) and the slope (two steps); the railings are
  in the collision shape only (1.5 blocks, like a fence; `HydroDamStructuralBlock.getCollisionShape`), the outline
  stays within the block.
- **Tooling:** `tools/hydrodam/` - `gen_models.py` writes all twelve cell models and both item models (items leave
  out parts above the -16..32 model box: railings, top frame); `gen_textures.py` makes the textures (needs a Rust and
  Rebar checkout); `preview.py` renders a dam row + housing offline for a quick look without the game.
- **Test:** a row of dams with a housing: slope, arches, deck and railings line up across segments; you can't walk
  through the railings but can walk the deck; spray at each outlet while water passes, none when dry; housing trim,
  gauge, read-out and pipe; item icons.

## Unreleased - modkit: override access, generic returns, unknown constants, lang, sounds / particles, env (tooling)

Merged to main. No mod content changed. From the M1 pass: three compile errors got past `check`.

- **New `sig` codes** (`jx.py`; the index now keeps method access and raw generic types): `OVERRIDE_ACCESS` (override
  narrower than any method it overrides: M1's `protected getLightCoords` over `SimpleAnimatedParticle`'s public one),
  `OVERRIDE_RETURN` (generic return type checked against the supertype's with its type parameters bound down the
  extends / implements chain: a block under `IBE<SimpleKineticBlockEntity>` returning
  `BlockEntityType<? extends KineticBlockEntity>`), `UNRESOLVED_NAME` (ALL_CAPS value that is no local, field,
  constant, static import or type: `WATERLOGGED` on a block without it). All three M1 errors are caught when put back;
  the whole project and the M1 branch check clean; `selftest` covers the access and constant codes.
- **`modkit lang [--copy]`** (also in `check`, warnings only): literal lang keys used in Java but missing from
  `en_us.json`, flagged when Create has them; `--copy` appends them without reformatting the file.
- **`port-assets --sound ID.. --particle ID..`**: sounds.json entries (appended, formatting kept) + `.ogg` files +
  subtitle keys; particle definitions + their `textures/particle` sprites. `install` merges staged `sounds.json` keys.
- **`modkit env PATH`**: links the kit's `env.sh` into the gitignored `.modkit_env.sh`, read on every run (also
  `MODKIT_ENV_FILE` / `env_files` in modkit.json), so new shells need no `source`. `modkit env` lists the paths.
- **`api`** prints access when it isn't public (`protected int getLightCoords(float)`).
- Docs: `MODKIT.md` (commands, sig codes, setup), agent guide tool table, setup line and an override lookup note.
## Unreleased - Fixes: pipe hit box, pumps pulling from the world, steam engine arm

Merged to main. Tested in game by the owner (2026-12-13).

- **Fluid pipes couldn't be targeted or broken** (waterlogged or not): 26.1.2's `PipeBlock` takes the core width in
  pixels, the port passed Create's 1.21.1 apothem (`4 / 16f` blocks), so the outline / hit box was a 0.25 px speck.
  Now `8` px, Create's size. Commit `dd7d4fd`, on main's code only.
- **Pumps didn't pull from the world:** Create's `FlowSource.provideFluid` simulates a 1 mB drain of any fluid, which
  makes an empty open pipe end offer the world's source block. The transfer-API port only offered fluid already in
  the end's buffer, so nothing ever flowed. `OpenEndedPipe.provideFluid` now offers the world's fluid when its buffer
  is empty (same commit).
- **Steam engine arm (piston / linkage / connector) and steam not drawn:** the powered shaft only ticked on the
  server, so its client copy kept the 3-tick `Warmup` it was first synced with and never counted as powered; the
  engine found no shaft on the client. `PoweredShaftBlock` now counts the warm-up down on the client too.
- **Test:** pipes outline / break / connect normally (also waterlogged); pump with an open pipe end in water fills a
  tank (the source turns to flowing water, as Create); a running engine shows its moving arm and steam.

## Unreleased - Steam engine and boiler (M1)

Merged to main (with the fixes above). Compiled and tested in game by the owner (2026-12-13). `mod_version` not bumped. Ported from the kit's Create snapshot (6.0.11).

- **Landed:** `create:steam_engine` and `create:powered_shaft` (`content/kinetics/steamEngine`: `SteamEngineBlock(Entity)`,
  `PoweredShaftBlock(Entity)`, `SteamEngineRenderer`, `SteamEngineValueBox`, `SteamJetParticle(Data)`), the boiler
  (`content/fluids/tank/BoilerData`, `BoilerHeaters`, `SoundPool`, `api/boiler/BoilerHeater`) re-added to
  `FluidTankBlockEntity` (tick / lazy tick, `Boiler` save key, capability switch, wrench window lock, goggle status)
  and `FluidTankBlock` (heat update from below, static `updateBoilerState`), the boiler gauge in `FluidTankRenderer`.
  Registered: blocks (engine: copper metal; powered shaft: stone / metal, drops a shaft), block entity types, engine
  item + creative tab (after the tank), renderers, `AllShapes.STEAM_ENGINE(_CEILING / _WALL)`, partials
  `steam_engine/{piston, linkage, shaft_connector, gauge, gauge_dial}`, particle type `steam_jet` (23 sprites),
  sound `create:steam`, stress capacity `steam_engine` = 1024 (config), heaters at common setup (blaze burner +
  `create:passive_boiler_heaters`), pickaxe tag, blockstates / models / textures / loot / recipe / lang (boiler,
  rotation direction, subtitle). Create's numbers unchanged (boiler levels, 10 mB/t per level, engine efficiency,
  16-64 RPM, passive 1/8).
- **Port changes (26.1.2):** `BoilerHeater.REGISTRY` is a small plain-map registry (same `register` /
  `registerProvider` / `get`) instead of Create's `SimpleRegistry`. The boiler's fluid handler is a transfer API
  `ResourceHandler` that takes any amount of water into the supply, journaled per transaction. `PoweredShaftBlock`
  extends `RotatedPillarKineticBlock` with `IBE<PoweredShaftBlockEntity>` (the port's `AbstractShaftBlock` is typed to
  `SimpleKineticBlockEntity`); no waterlogging on it (the port's shafts have none). The engine ticks on both sides
  (own `getTicker`); `onRemove` -> `affectNeighborsAfterRemoval`; new `updateShape` signatures (engine and tank).
  Renderers use extract -> state -> submit (no Flywheel visuals); the steam jet is four `extractRotatedQuad`s on the
  opaque particle layer. `getTargetAngle` takes partial ticks. `RotationDirection` lives in a placeholder
  `content/contraptions/bearing/WindmillBearingBlockEntity` (enum only, until contraptions are ported). Catnip
  `Pointing` added to `foundation/lib/math`; `LangBuilder` / `CreateLang.translateDirect` resolve `LangBuilder`
  arguments (Catnip's `resolveBuilders`; the boiler tooltip needs it).
- **Not ported:** steam whistles (never counted; `Whistles` key still saved), creative tank supply, advancements
  (`STEAM_ENGINE`, `STEAM_ENGINE_MAXED`, `PIPE_ORGAN`), Flywheel visuals, display link source, contraption handling of
  the powered shaft, the engine's item tooltip speed range (`setGeneratorSpeed`).
- **Checks:** `modkit check` imports / sig / holders / json / texcheck 0 findings (assets: the 6 existing
  encased-cogwheel `LANG_UNREGISTERED` warnings only); `check_model_uvs.py` 0. Not checked: compile, rendering,
  particle orientation, sounds.
- **Open questions:** none.
- **Test:** 1-block tank + water piped in + lit blaze burner under it + engine on a side + shaft two blocks out:
  the shaft becomes a powered shaft and turns (goggles: 1024 SU at the engine's level); passive heater (e.g. magma /
  campfire) gives the passive 1/8; bigger tank, more heat (seething = 2 per burner) and more engines raise the boiler
  level; the gauge dial on the tank sides; no water / no heat -> stops; goggles on the tank show the boiler status;
  wrench on the tank can't add windows while it is a boiler; the engine's value box flips direction; steam jets and
  puff sounds while running; break the engine -> the shaft turns back into a normal shaft.

## Unreleased - Shared UI / packets (M0)

Merged to main. `mod_version` not bumped. Ported from the kit's Create snapshot (6.0.11).

- **Landed:** `foundation/gui/AllIcons` (all of Create's icon constants on `textures/gui/icons.png`, already in the
  repo; the staged copy was identical), `scrollValue/INamedIconOptions`, `scrollValue/ScrollOptionBehaviour` (enum
  options on a value box), `ValueSettingsFormatter.ScrollOptionSettingsFormatter`, icon mode in `ValueSettingsScreen`
  (wide milestones, no label column, icon cursor, option name under the bar), icon value boxes in
  `ScrollValueRenderer` (Create's `IconValueBox`), and the generic packet bases
  `foundation/networking/BlockEntityConfigurationPacket` (client to server) and `BlockEntityDataPacket` (server to
  client). No blocks, no new ids.
- **Port changes (26.1.2):** `AllIcons` has no Catnip `ScreenElement` / `asStencil()` and no `bind()`
  (`RenderSystem.setShaderTexture` is gone); GUI icons blit with `GUI_TEXTURED`, plus a tinted
  `render(graphics, x, y, argb)` (from Create-Fly) that replaces Create's `setShaderColor` around the screen's cursor
  icon; `submit(SubmitNodeCollector, PoseStack, color)` draws the world-space quad for the port's
  `SubmitCustomGeometryEvent` renderers. The packet bases are plain NeoForge `CustomPacketPayload`s, bounded by
  `SmartBlockEntity` (the port has no `SyncedBlockEntity`); subclasses register in `AllPackets` with the bases'
  static handlers (`BlockEntityConfigurationPacket::handle` / `BlockEntityDataPacket::handle`; see the `AllPackets`
  javadoc). Range check uses `isWithinBlockInteractionRange` (Create: `canInteractWithBlock`). The data packet
  reads the block entity from the context player's level rather than `LocalPlayer.clientLevel` (no client class in
  common code). `ScrollOptionBehaviour.getClipboardKey()` is kept but overrides nothing (no clipboard support yet).
- **Not ported yet:** clipboard copy of value settings, bulk scrolling, the wrench gear bump. `ValueSettingsPacket`
  stays a standalone record (not moved onto `BlockEntityConfigurationPacket`; out of scope).
- **Checks:** `modkit check` imports / sig / holders / json 0 findings (assets: the 6 existing encased-cogwheel
  `LANG_UNREGISTERED` warnings only); `check_model_uvs.py` 0. Not checked: compile, rendering, packet round trips.
- **Open questions:** none.
- **Test:** it still loads and existing value boxes (creative motor, funnels, etc.) look and work as before. M1 / M3 /
  M6 are the first users of the icon boxes and packets.

## Unreleased - Item vault (V1)

Branch `handoff/V1` (test branch `vault`). Untested; not compiled. `mod_version` not bumped.

- **Landed:** `create:item_vault` (`ItemVaultBlock`, `ItemVaultBlockEntity`, `ItemVaultItem`, `ItemVaultCTBehaviour`) in
  `content/logistics/vault/`: a multiblock (up to 3x3 wide, length up to 3x the width, horizontal or vertical) with one shared inventory, exposed as `Capabilities.Item.BLOCK` on every block (hoppers,
  funnels, chutes, belts). Registered: block (gold-block strength, `TERRACOTTA_BLUE`, netherite sound, explosion
  resistance 1200, pickaxe tag), block entity type, item, creative tab (before the funnels), capability event in
  `Create`, config `logistics.vaultCapacity` (20 stacks per block, 1-2048), CT in `AllCTBehaviours` + `AllSpriteShifts.VAULT_*`
  (small / medium / large textures), blockstate, models, loot, recipe (2 iron plates + barrel), lang.
- **Port changes (26.1.2):** each block has its own `ItemStacksResourceHandler`; the controller combines them (Create's
  order) in NeoForge's `CombinedResourceHandler` (instead of `SameSizeCombinedInvWrapper`) and every member block returns
  it. Members drop their own share and split the multiblock in `preRemoveSideEffects` (as the fluid tank). Comparator
  reads `ItemHelper.calcRedstoneFromInventory` over the shared handler. Saving: ValueInput / ValueOutput with Create's
  keys (`Size`, `Length`, `Controller`, `LastKnownPos`, `Inventory`, `StorageType`).
- **Not ported:** contraption mounted storage, packager `InventoryIdentifier`, item version tracking, symmetry wand
  check, clean-up of copied block entity data on pick-block'd vaults.
- **Tooling (modkit):** `modkit_rules.json` gained rules from this pass: `super.read/write(.., registries, ..)`,
  `NBTHelper.readBlockPos` / `NbtUtils.writeBlockPos` -> `BlockPos.CODEC`, `getCompound` -> `childOrEmpty`, handler
  `serializeNBT` / `deserializeNBT` -> `serialize` / `deserialize`, 3-argument `getAnalogOutputSignal`, `Capabilities.ItemHandler` /
  `FluidHandler` -> `Item` / `Fluid`, jetbrains -> jspecify `Nullable`, plus review flags for `contains`, `isVirtual` and
  multiblock `splitMulti`. `modkit scope` now accepts repo-style paths (`Create/src/main/java/...`) and names same-named classes.

- **Fixes after first run:** vault connected textures pointed at non-existent `vault_*_connected` files (magenta-black
  in game): `AllSpriteShifts.vault` now calls `CTSpriteShifter.getCT` with the exact `vault_*_small / _medium / _large`
  names as Create does; `Level.neighborChanged` takes a nullable `Orientation` (passes `null`, as vanilla's
  `updateNeighbourForOutputSignal`).
- **Tooling:** new standalone `tools/texcheck.py` (any Create-style mod): resolves sprite-shift texture names (follows the
  file's helper methods, string concatenation, ternaries) and reports missing texture files as `MISSING_TEXTURE`; run by
  `modkit check`. Verified: flags the old vault bug, passes the fixed file.
- **Test:** place vaults side by side (join up to 3 wide); hopper in / out on any block; funnel and chute in / out; break
  one block (rest keeps its share, the broken block's items drop); wrench on top / bottom face splits a lone vault;
  comparator reads fill level; save / reload keeps contents; shift-place does not join.

## Unreleased - Brass amalgam

Branch `handoff/dusts`. Untested; not compiled. `mod_version` not bumped.

- **Landed:** item `create:brass_amalgam` (texture from the dust kit, model, lang, creative tab after the dusts).
  Shapeless craft: 1 copper dust + 1 zinc dust (`#c:dusts/copper`, `#c:dusts/zinc`) -> 1 amalgam. Smelts (200) and
  blasts (100) to 1 brass ingot. Lossy against Create's mixing (1 copper + 1 zinc -> 2 brass).



## Unreleased - Natural material dusts

Branch `handoff/dusts`. Untested; not compiled. `mod_version` not bumped.

- **Landed:** 35 dust items `create:<material>_dust` (`AllItems.*_DUST`, list `AllItems.DUSTS`, creative tab after powdered
  obsidian), textures from `tools/material_dust_kit` (`create:item/<material>_dust` targets added to `materials.json`),
  item definitions, models, lang, tags `c:dusts` and `c:dusts/<material>`. Metals: iron, gold, copper, zinc, tin, lead,
  silver, nickel, aluminum, uranium, osmium, platinum, iridium, cobalt, titanium, tungsten, chromium, magnesium.
  Gems / minerals: diamond, emerald, lapis, quartz, coal, amethyst, ruby, sapphire, peridot, sulfur, saltpeter, salt,
  fluorite, certus quartz, apatite, cinnabar, graphite. Not added: alloys, charcoal, silicon, netherite, ender pearl
  (made or dropped, not mined), redstone and obsidian (already exist).
- **Port changes (owner decision):** washing crushed raw iron / copper / gold / zinc now gives 1 dust of that metal
  instead of 9 nuggets (the bonus outputs are unchanged). Iron, copper, gold and zinc dust smelt (200 ticks) and blast
  (100) to their ingot like the crushed raw materials. This differs from Create, where washing gives nuggets.
- **Not done yet:** dusts of tin, lead, silver, nickel, ... have no recipe (no ingots / ores in the port yet; compat in a
  later pass). No processing chain for gem dusts. No crushing / milling recipes make dusts; only washing does.
- **Test:** wash each crushed raw in a fan (1 dust + the old bonus), smelt and blast each dust, creative tab shows 35
  dusts with textures and names.

## Unreleased - Chain drives (C1)

Hand-off C1 (branch `handoff/C1`). Untested; not compiled. `mod_version` not bumped.

- **Landed:** `content/kinetics/chainDrive`: `ChainDriveBlock`, `ChainGearshiftBlock`, `ChainGearshiftBlockEntity`
  (drafted with `modkit port`). Blocks `encased_chain_drive` (stone, `noOcclusion`, `PODZOL`) and
  `adjustable_chain_gearshift` (`NETHER`), items, creative tab (after the clutch), axe + pickaxe tags, stress impact
  0. The chain drive uses the `ENCASED_SHAFT` block entity type; the gearshift has its own type
  `adjustable_chain_gearshift`, both drawn by `EncasedShaftRenderer`. `RotationPropagator` has Create's "Attached
  Encased Belts" connection again. Staged C1 assets / data installed (multipart blockstates, part models, item
  models, loot, 3 recipes, lang).
- **Port changes:** `ChainDriveBlock`'s connection logic is Create's `updateShape` body moved to `connectTo`, called
  by 26.1.2's `updateShape` and by placement / wrenching as before. `Lang.asId` -> `toLowerCase`. Contraptions are
  not ported, so `TransformableBlock.transform` is dropped (rotate / mirror kept). `ChainGearshiftBlock`:
  `neighborChanged` takes an `Orientation`; block entity looked up inline (no `withBlockEntityDo`). BE save / load via
  `ValueOutput` / `ValueInput`, key `Signal` unchanged. `EncasedShaftRenderer` made generic over the block entity
  (as Create's `ShaftRenderer`) so both types can use it.
- **Gear slipping (owner decision):** chain drives never slip; they are one interlinked chain, and slipping would
  break their function. `RotationPropagator.isMeshConnection` returns false for a connected chain link (port
  addition, documented in its javadoc).
- **Not done:** nothing in the task left over.

## Unreleased - Connected textures (T1)

Hand-off T1, merged in `3930c51`. **Compiled and tested in game by the owner (2026-12-13).** `mod_version` not bumped.

- **Landed:** Create's connected-texture system (`foundation/block/connected`: `CTType`, `AllCTTypes`,
  `CTTypeRegistry`, `CTSpriteShiftEntry`, `CTSpriteShifter`, `ConnectedTextureBehaviour` (+ `Base`), `Simple` /
  `Horizontal` / `RotatedPillar` / `GlassPane` behaviours), `EncasedCTBehaviour` + `CasingConnectivity`
  (`CreateClient.CASING_CONNECTIVITY`), `EncasedCogCTBehaviour`, `FluidTankCTBehaviour`, the CT entries of
  `AllSpriteShifts` (casings, encased cog sides, fluid tank). Wired to: andesite / copper / brass casing (omni),
  encased cogwheels and large cogwheels (Create's side shifts and casing predicates), palette layered (horizontal +
  cap) and pillar (rotated pillar + cap) for all 7 stones, the fluid tank (rectangle, from the multiblock, inner faces
  between blocks of one tank left out as in Create's `FluidTankModel`). Staged `_connected` textures installed.
- **The 26.1.2 hook:** `foundation/model/CTBlockStateModel`, a NeoForge `DelegateBlockStateModel` (same pattern as
  `TiledBlockStateModel`): `collectParts(level, pos, ...)` computes the per-face index, its parts move the UVs of
  quads whose sprite is the shift's original onto the `_connected` sheet. Not cached (reads neighbours).
  `content/fluids/tank/FluidTankModel` extends it. Blocks get their model from the client table `AllCTBehaviours`
  (replaces Registrate's `connectedTextures` / `casingConnectivity` / `blockModel` hooks), applied in
  `CreateClient.wrapConnectedTextureModels` (`ModelEvent.ModifyBakingResult`).
- **Port changes:** no Catnip (`Lang.asId` -> `toLowerCase`; `CTSpriteShifter` has no client check);
  `CTSpriteShifter.invalidateAll()` re-resolves CT sprites after a reload (`SpriteShiftEntry.invalidate` made public).
  Pillars are plain `RotatedPillarBlock`s (no `ConnectedPillarBlock` side flags), so `RotatedPillarCTBehaviour`
  treats every side connection as off: pillars connect along their axis only, never to a neighbouring column. Copycat
  checks dropped. Copper encased cogwheel side shifts are a port addition. No atlas JSON needed: vanilla's `blocks`
  atlas is a `directory` source for `textures/block`, so the `_connected` sheets are already in it.
- **Tooling:** modkit's patch scan now picks up record components added by NeoForge patches (e.g.
  `BakedQuad.bakedNormals()` / `bakedColors()`), which `check` used to flag as NO_MEMBER.
- **Second pass:** encased shafts (all three casings), gearbox and encased fluid pipe added with Create's
  `EncasedCTBehaviour` and casing predicates, so they join neighbouring casings.
- **Not done:** creative tank / casing, railway casing, windows, framed glass,
  shingles (not ported). Item models unchanged (no CT in the inventory, as in Create).
- **Open questions:** port Create's `ConnectedPillarBlock` (block-state side flags, so side-by-side pillar columns of
  equal length join)? That changes the pillar blocks' states, so left out here.

## Unreleased - Create-Fly as a pinned reference (tooling)

- `tools/fly/fetch.sh`: fetches Create-Fly (ZurrTum, Fabric port of Create on MC 26.1.2) at commit `797422d` into
  `MODKIT_FLY` (`/home/claude/src/create-fly`). Reference only, never a build dependency.
- `modkit fly REGEX [--show | --copy DIR]`: finds Fly classes (Catnip 167 files, Ponder 210, Flywheel 460, Create on
  26.1 rendering) under their original package names and copies one out with packages mapped back
  (`net.createmod.catnip/ponder`, `dev.engine_room.flywheel`, `com.simibubi.create`), listing Fabric imports.
- Agent guide rule 8: Catnip / Ponder / Flywheel stay out as dependencies; tasks may take code from Fly
  (MIT libraries, Fly's own changes CC0) with credits.

## Unreleased - Deployer belt processing (D3)

Hand-off D3 (branch `handoff/D3`, from main after D2). Untested; not compiled. `mod_version` not bumped.

- **Landed:** `BeltDeployerCallbacks`; `DeployerBlockEntity` registers Create's `BeltProcessingBehaviour` with it, so
  a deployer facing down onto a belt or depot applies `create:deploying`, `create:item_application`,
  sequenced-assembly deploying steps and `create:sandpaper_polishing` to the item below (held item used up / damaged
  / remainder returned as in Create). `DeployerApplicationRecipe.convert` + `SANDPAPER` tag key: JEI lists sand paper
  polishing under deploying, as Create does. `ItemApplicationRecipeParams.of(..)` builds params in code (Create's
  `ItemApplicationRecipe.Builder`). Manual depot application unchanged.
- **Port changes (26.1.2):** crafting remainders are `ItemStackTemplate`s; advancements (deployer, casing awards)
  dropped; recipes applied through the port's `RecipeApplier` (`ProcessingRecipe`). Drafted with `modkit port`
  (9 flagged lines, fixed in place).
- **Fix (owner compile):** `SoundEvents.ITEM_BREAK` is a `Holder` in 26.1.2 (`.value()`). modkit `check` now has a
  HOLDER_ARG lint for this (sig doesn't check argument types).

## Unreleased - Deployer renderer (D2)

Hand-off D2 (branch `handoff/D2`, from main after D1). Untested; not compiled. `mod_version` not bumped.

- **Landed:** `DeployerRenderer` (registered in `CreateClient`): rotating shaft, pole and hand partials (pointing /
  punching / holding by mode and held item) sliding along the facing with `getHandOffset`, held item (block items
  larger, punching pose, display mode spinning on top of an idle upward deployer). `DeployerBlock.getTicker` now ticks
  the block entity on both sides (the client runs the timer the animation reads).
- **Port changes (26.1.2):** extract -> render state -> submit (`DeployerRenderState extends KineticRenderState`);
  Catnip `SuperByteBuffer` transforms written as the same `PoseStack` rotations; item via `ItemModelResolver` and
  `ItemStackRenderState`, Create's `BakedModel.isGui3d` check is `usesBlockLight`; spin uses
  `KineticBlockEntityRenderer.getRenderTime`; render box = block inflated by 3 (Create's). Not ported: Flywheel
  `DeployerVisual`, contraption rendering, `SafeBlockEntityRenderer`.
