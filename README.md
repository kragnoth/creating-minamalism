# Creating Minimalism

> Agents / LLMs: start at [`AGENTS.md`](AGENTS.md) (tool map, API map, whole-tree converter, porting other mods),
> then [`docs/AGENT_GUIDE.md`](docs/AGENT_GUIDE.md) for this repo.

A minimal working copy of [Create](https://github.com/Creators-of-Create/Create), ported from the
`mc1.21.1/dev` source to **Minecraft 26.1.2 / NeoForge 26.1.2.130** (Java 25, ModDevGradle).

The mod keeps Create's `create` namespace and `com.simibubi.create` package layout. That way Create's
asset, data and recipe IDs drop in unchanged, and each ported class can be diffed against its upstream file.

## First pass: what's in

| Content | Notes |
|---|---|
| Shaft, Cogwheel, Large Cogwheel | Full rotation propagation (shaft, 1:1 cog, 2:1 large/small, large-to-large). Clicking a cog with a cog places it meshed (Create's CogwheelBlockItem helpers); sneak to place normally |
| Gearbox, Vertical Gearbox | As in Create, incl. conversion recipes and vertical-gearbox drops |
| Gearshift, Clutch | Create's split shafts: powered, the gearshift reverses and the clutch cuts the half away from the source; rotation re-propagates on every change |
| Encased Chain Drive, Adjustable Chain Gearshift | Create's chain drives: a line passes rotation sideways 1:1; the gearshift changes the passed speed by redstone signal strength (up to 2x). Chain links never slip |
| Water Wheel, Large Water Wheel | Create's flow detection (8 / 4 RPM, 32 / 128 SU capacity). Always spruce - the plank re-skin isn't ported yet |
| Creative Motor | Create's value box on the motor's sides: hold right-click on it to pick the speed and direction (1-256 RPM). Extra (not in Create): right-click elsewhere with an empty hand steps the speed, sneak to step down / reverse |
| Hand Crank, Valve Handles (M4) | Create's crank: hold right-click to turn a shaft (32 RPM, 8 SU capacity), sneak to reverse; costs hunger. Copper valve handle (+ 16 dyed, dye in hand to recolour): turns its network by the set angle (value box, -180..180 deg) and stops. Handle animation, cranking sound. Not yet: extendo grip exemption, contraptions |
| Sequenced Gearshift (M4) | Create's sequencer: right-click for the instruction screen (turn angle, turn distance, delay, await redstone pulse, end; speed modifier per step), runs when powered, comparator output = current step. Distance / angle limits on contraptions need contraptions (not ported) |
| Rotation Speed Controller (M4) | Create's controller: sets the RPM of a large cogwheel placed on top (value box, -256..256), bracket drawn while one is there. No ComputerCraft |
| Andesite Alloy | Item + recipe |
| Andesite Casing | Right-click a stripped log / stripped wood with andesite alloy (Create's `create:item_application`) |
| Mechanical Belt (K1, in progress) | Belt connector (6 dried kelp) joins two in-line shafts, straight, vertical or 45 degrees, up to `maxBeltLength`; the chain carries rotation, pulleys can be added / wrenched off, dyeing works. Drawn with Create's scrolling (and dyed) belt textures and rotating pulleys; carries items (hoppers / transfer API, depot and next-belt hand-off, press and fan processing on the belt) and rides players and mobs. Andesite casing and covers; wrench shortens / splits, connector extends / merges (Create's slicer) |
| Deployer | Create's deployer: USE / PUNCH (wrench on the front toggles), filter slot, redstone stops it, held item swap by hand, overflow items, hoppers insert / extract the held item, fist bumps. Pole / hand animation and held item rendered. Facing down onto a belt or depot it processes the item below: deploying, item application, sequenced-assembly steps and sand paper polishing (held stack used up one per item) |
| Mechanical Saw (M2) | Create's saw, stationary. Facing up: items fed in by a belt, funnel, chute or thrown on top are cut (`create:cutting`, and stonecutting recipes while `allowStonecuttingOnSaw` is on; the filter picks the result, otherwise it cycles through the matching recipes) and pass on to the next belt / depot / funnel or drop out; sequenced-assembly cutting steps. Facing sideways: breaks logs, leaves, crops like pumpkins / melons, cactus, sugar cane, bamboo, kelp and chorus, and fells the whole tree. Hurts entities inside it. 4 SU. Blade model follows the speed / direction. JEI: Sawing category, saw listed for stonecutting. Vanilla wood cutting (log -> stripped -> planks -> stairs, slabs ...) as static recipes. Not yet: contraptions, modded woods |
| Depot | Create's DepotBehaviour: items slide in and settle, an 8-slot output buffer, items thrown on top are caught, comparator output, item capability (hoppers etc. through NeoForge's transfer API); right-click to take / put down. Processing machines above (press) and fans work on it as in Create |
| Basin (L2a) | Create's basin: 9 input and 9 output item slots, 2 input and 2 output fluid tanks, items thrown or piped in, buckets and fluid items fill / empty it, outputs spout to a belt / inventory / tank on a wrench-chosen side or stay in the basin, comparator output, goggles show contents. Renders its items and fluids; runs recipes for the machine above it (mixer, press). Recipe filter: right-click one of its sides with an item (empty hand clears) and only recipes making that item, or that fluid (a bucket works), run; the item shows on all four sides |
| Mechanical Mixer | Create's mixer over a basin: mixing recipes and shapeless crafting recipes (not 2x2 / 3x3 of one item, the press compacts those). 4 SU, medium speed. Click the top of a basin with it to place it two blocks up. Heated recipes need a blaze burner below the basin |
| Spout | Create's spout: a 1000 mB tank (pipes / fluid handlers on every side but the bottom, buckets through the capability) that fills the item on the belt or depot two blocks below in 20 ticks: sequenced assembly filling steps, `create:filling` recipes (dirt + water -> grass, blaze cake), then any fluid container item (buckets, water bottles). Animated nozzle, fluid stream and tank level; comparator output; goggles show the tank. Not yet: filling cauldrons / blocks below |
| Item Drain | Create's item drain: items from a belt, hand, hopper side or thrown on top roll across it and are emptied into its 1500 mB tank (`create:emptying` recipes, then the item's own fluid), then roll out onto the next belt / depot / drain or drop. Tank drained from every side but the top; comparator output; goggles |
| Fluid Tank | Create's tank: tanks join into multiblocks up to 3x3 wide and `fluidTankMaxHeight` high (8 buckets per block, config), fill level and light from bright fluids, windows toggled with the wrench, layer placement, comparator output, goggles. As in Create, buckets only work on it in creative; fill it through pipes. Connected textures across the whole tank (T1). Becomes a boiler with steam engines attached (M1). Not yet: the creative tank |
| Steam Engine + boiler (M1) | Create's steam engine: on the side, top or bottom of a fluid tank with water piped in and heat below (blaze burner levels, or passive heaters from `create:passive_boiler_heaters`), it turns a shaft two blocks out into a powered shaft (1024 SU capacity per engine, config `steam_engine`; 16-64 RPM by boiler level). Create's boiler levels (size / water / heat), tank gauge, goggle status, steam jets and sounds; the engine's value box picks the direction. No steam whistles yet |
| Fluid Pipes | Create's pipes: six-way fluid pipes that connect to pipes, tanks, basins, spouts, drains, burners and cauldrons; the wrench makes a straight pipe a glass pipe (shows the flowing fluid) and back; copper casing encases them. Flows, pressure, fluid networks and open ends (pipes pour into and drain from the world, water + lava in a pipe makes cobblestone) as in Create. Rim / drain attachments are drawn by a renderer instead of being baked into the model. Not yet: brackets, smart pipe, valve |
| Mechanical Pump | Create's pump: pushes fluid out of its front and pulls it in at the back, up to `mechanicalPumpRange` (16) pipes each way, speed sets the flow rate; flips with the wrench; places itself to connect to pipes. 4 SU |
| Andesite Funnel | Create's andesite funnel and belt funnel: collects into / extracts from the inventory behind it (wrench toggles), redstone pauses it, belt funnels take from / push onto belts and depots, depots and basins output into funnels, flaps animate. No filter (see Brass Funnel) |
| Brass Funnel | Create's brass funnel and brass belt funnel: the andesite funnel with an item filter and an extraction amount (scroll on the filter slot). Crafted from an electron tube, brass ingot and dried kelp |
| Filters | Create's list filter and attribute filter: right-click to open (ghost slots, allow / deny list, respect / ignore data; attribute filter: reference item, attribute picker incl. inverted, any / all / deny modes). Put into any filter slot (funnels, deployer, saw, basin ...) by right-clicking; the old one is refunded, broken blocks drop it. Crafting one alone clears it. All of Create's item attributes (tags, mod, creative tab, enchants, colour, fluid, fuel / washable / crushable / smeltable ..., shulker fill, book author / copy) |
| Mechanical bearing (C1a) | Create's mechanical bearing: powered, it turns the structure in front of it (glued, chassis-built, slime / honey, attached blocks) as a rotating contraption at its speed, and puts the blocks back, snapped to 90 degrees, when the rotation stops or on wrench. Saws on it fell whole trees, drills mine. Not yet: standing / riding on it, opening chests on it, block entities drawn on it |
| Windmill bearing (C1a) | Create's windmill bearing: right-click to assemble the sails in front of it (8+ sail blocks; sails, sail frames and wool count); generates stress (512 capacity, speed from the sail count), wrench to disassemble |
| Chassis + super glue (C1p) | Create's linear, secondary linear and radial chassis (slime ball / super glue makes a side sticky, scroll the range, ctrl to set all connected, range shown while holding a wrench; connected textures) and super glue (click two corners to glue an area, glue on blocks placed with it in the off hand, attack to remove). Bearings (C1a) move what they hold together |
| Windmill sails (C1p) | Create's sail frame and white sail (dye in hand colours it, 16 colours, any colour drops the white sail; placement helper extends rows). Windmill bearings (C1a) turn them |
| Chute | Create's chute: items fall through, from the inventory above to the one below; window (wrench), encased (industrial iron), diagonal chutes; encased fans push items up or pull from a belt / the ground below. No smart chute, no air particles |
| Item vault | Create's item vault: placed side by side they join (up to 3 wide, any length) into one shared inventory (20 stacks per block, config `vaultCapacity`) on every block; hoppers, funnels, chutes and belts work on any block; comparator output; connected textures. No contraption storage |
| Mechanical arm | Create's mechanical arm: hold the arm item and right-click blocks to select them as inputs (blue) / outputs (yellow), right-click again to toggle, left-click to deselect (selection outlined, range config `mechanicalArmRange`); once placed it moves items from the inputs to the outputs, round robin / forced round robin / prefer first (value panel), redstone stops it after the current cycle, goggles go on its claw, right-click takes the held item. Targets: belts, depots, chutes, funnels, basins, blaze burners, deployers, crushing wheels, millstone, jukebox, composter, campfire, respawn anchor, any inventory. Not yet: crafter, saw, packager targets, advancements, contraption movement. |
| Sand Paper / Red Sand Paper Deployers above a belt or depot polish too (JEI lists sand paper under deploying). | Create's sandpaper: right-click with an item that has a `create:sandpaper_polishing` recipe in the other hand, or look at one on the floor, and hold for 1.6 s to polish it (the item shows on the paper); letting go gives it back. Right-click a block to scrape oxidation or wax off it, like an axe. 8 uses, takes Unbreaking. Craft: paper + sand / red sand. JEI category included. Deployers above a belt or depot polish too (JEI lists sand paper under deploying). |
| Rose Quartz / Polished Rose Quartz / Electron Tube | Items only: rose quartz is crafted from a quartz and 8 redstone dust, polished with sand paper (`create:sandpaper_polishing`), and an electron tube is polished rose quartz over an iron sheet (Create's shaped craft). Not yet: rose quartz lamp; the machines that use electron tubes |
| Rose Quartz Block / Tiles / Small Tiles | Create's rose quartz block (a pillar, placeable on any axis) and the two tile blocks. Stonecut from rose quartz (block) or polished rose quartz (tiles), 2 per item; the two tile types convert into each other in the crafting grid |
| Natural stones and palettes | Create's asurine, crimsite, limestone, ochrum, scoria, scorchia and veridium, each with cut, polished cut, cut bricks and small bricks (stairs, slab, wall each), layered and pillar variants; Create's crafting and stonecutting recipes, crushing / recycling recipes. Layered and pillar blocks use Create's connected textures (pillars join along their axis only, T1). Generated underground as Create's striated blobs (see Stone worldgen). Not yet: the vanilla-stone palettes (cut andesite, granite, ...) |
| Zinc | Zinc ore (stone and deepslate), raw zinc, ingot, nugget, crushed raw zinc, storage blocks; overworld worldgen; smelting, blasting, compacting and andesite alloy recipes; ores and raw zinc crush into crushed raw zinc, nuggets of experience and cobblestone |
| Stone worldgen (W1) | Create's striated stone blobs: the `create:layered_ore` feature stacks noise-bent layers of the natural stones with vanilla stones in a random direction (mostly flat), size 32, never at the surface. Overworld (1 in 18 chunks, y -30..70): scoria, crimsite (with limestone), asurine (with calcite), veridium (with smooth basalt), limestone, ochrum (with dripstone); Nether (1 in 18, y 40..90): scoria, scorchia. Zinc ore uses the same config switch. Config `worldgen.disableWorldGen` (as Create) turns all of it off. Data is generated by `tools/worldgen/gen_worldgen.py` (identical to Create's datagen output). Applies to newly generated chunks only |
| Marble (port addition) | New natural stone, not in Create, built like Create's own: 19 blocks (base with 4 natural variants, cut, polished, bricks, small bricks with stairs / slab / wall, layered, pillar), new white-grey veined textures, diorite properties. Generates as `create:striated_marble` blobs banded with calcite, limestone and stone: overworld, 1 in 60 chunks, y -30..70, behind `worldgen.disableWorldGen`. Textures and JSON come from `tools/marble/` |
| Brass (B1) | Brass ingot, nugget, sheet and storage block; mixing (copper + zinc in a heated basin, 2 brass), pressing (sheet), compacting and nugget / block crafting recipes; brass casing (brass ingot on a stripped log / wood) with brass encased shaft / cogwheel / large cogwheel (port addition, like the copper ones; joins encasing and casing swaps) |
| Crushing Wheel (Z2) | Create's crushing wheels: two wheels two blocks apart, turning towards each other (8 SU/RPM each), crush what falls between them: items (the `create:crushing` recipes, then milling recipes; 51 recipes: vanilla and zinc ores and raw blocks, wool, tuff, blaze rods, amethyst, ...) and mobs (4 damage a hit, `crushingDamage`; death message, drops stay put). Results go to a belt in front, or are thrown out the facing side; players, mobs and items riding on a wheel are carried. Crafted two at a time from andesite alloy, planks and stone in a 3x3 (Create's 5x5 mechanical crafting is not ported). Also adds crushed raw iron / copper / gold (smelting, blasting, washing), nuggets of experience (right-click for XP), cinder flour and powdered obsidian |
| Dusts | 35 dusts of natural materials (18 metals: iron, gold, copper, zinc, tin, lead, silver, ...; 17 gems / minerals: diamond, quartz, sulfur, salt, ...), textures from the material dust kit. Port addition: washing crushed raw iron / copper / gold / zinc gives 1 dust instead of 9 nuggets; iron, copper, gold and zinc dust smelt / blast to ingots. The other dusts have no recipes yet |
| Blaze Burner | Create's blaze burner and lit (empty) burner: fuel by hand, heat levels smouldering / fading / kindled / seething heat the basin above it (heated and superheated recipes); goggles on the blaze; flint and steel lights an empty burner, a shovel puts it out; the empty burner captures a blaze. Eggs feed it, splash water extinguishes a lit one, an empty burner captures a blaze from a spawner. Liquid fuel (from the Liquid Burner addon): a 1000 mB fuel tank fed by buckets / fluid handlers, fluids from the `create:blaze_burner_fuel` fluid data map or the `create:blaze_burner_fuel/regular` / `special` fluid tags (lava 20000 ticks). Not yet: stock keeper, train hat |
| Manual depot application (NOT in Create) | Right-click a depot holding an item a deployer would apply: runs the deploying step by hand. Works for `create:deploying`, `create:item_application` and sequenced assembly deploying steps - e.g. precision mechanisms without brass/deployers. To put such an item down on an occupied depot, take the depot's item off first. Work one base item (e.g. one golden sheet) at a time: with a stack, each item starts its own assembly and the started ones go to the output buffer |
| Encased shaft / cogwheel / large cogwheel | Create's andesite encased blocks and ids, plus copper ones (port addition, same API). Right-click with a casing to encase; with another registered casing to swap live; sneak + empty hand removes the casing; empty hand on an encased cog's axis face toggles that shaft end. Other mods' casings registered through Create's `EncasingRegistry` get the same swaps |
| Connected textures (T1) | Create's CT system on a 26.1.2 model hook (`CTBlockStateModel`): andesite / copper / brass casings, encased cogwheels (sides and casing faces), palette layered / pillar stones, the fluid tank draw one continuous texture across neighbours. Visual only. encased shafts, gearbox and encased fluid pipe join casings. Not yet: windows, framed glass, shingles |
| Copper Casing | Copper ingot on a stripped log or wood (by hand / on a depot) |
| Gear tooth skipping (not in Create) | Config `kinetics.gearSlipping` (on for testing) / `gearSlipThreshold` 1.25: up to 125% load the first gear mesh from the strongest source slips (smoke, grinding) and everything past it runs at capacity / stress speed instead of stopping. Chain drive links are not a mesh and never slip |
| Millstone | Create's millstone: throw items on top or use hoppers/chutes; right-click empty-handed takes outputs (or the input if none); sneak + empty hand takes both. 4 SU/RPM |
| Encased Fan | Create's fan: pushes / pulls entities and items (range scales with RPM); items in the air are washed (water), blasted (lava), smoked (fire / campfire) or haunted (soul fire / soul campfire). 2 SU/RPM. Propeller item. Items on a depot in the air stream are processed too; vertical fans push / pull chutes. The nozzle is not ported |
| Speedometer / Stressometer | Create's gauges (dial, colours, comparator output). Goggles show Create's readout; right-click with an empty hand for the exact reading in the action bar: RPM at that gauge, or the network's used / total SU |
| Mechanical Press | Presses loose items on the ground below it, and the item a depot two blocks below hands it (Create's belt processing; one per cycle unless `recipes.bulkPressing` is on; extra results go to the depot's output buffer). Runs pressing steps of sequenced assemblies. Sneak-right-click the top of a depot with the press to place it two blocks up. 8 SU impact. Over a basin it compacts: `create:compacting` recipes (andesite / diorite / granite from flint, ice) and, unless `kinetics.allowShapedSquareInPress` is off, any 2x2 or 3x3 crafting recipe of one item (ingots to blocks) |
| Iron / Copper Sheet, Wheat Flour | Items for the pressing and milling recipes |
| Recipe types | `create:compacting`, `create:item_application`, `create:deploying` (101 vanilla-item recipes), `create:sequenced_assembly` (precision mechanism), `create:pressing` (ingot -> sheet for iron/copper/gold, paths, paper), `create:milling` (Create's 47 vanilla recipes, run by the millstone), `create:splashing` / `create:haunting` (fan) |
| Recipes | andesite alloy, shaft, cogwheel, large cogwheel (x2), gearbox conversions, mechanical press, wrench, goggles |
| JEI (optional) | Categories for pressing, milling, item application, deploying and sequenced assembly (simplified: steps as slots, no animated machines). The dev client runs with JEI; the mod works without it |
| Stress network | Create's KineticNetwork/TorquePropagator: capacity, impact, overstress (network stops, smoke puff). Values in the common config (`kinetics.stressImpact` / `kinetics.stressCapacity`) |
| Engineer's Goggles | Create's goggles (head slot, worn model): looking at a kinetic block shows stress impact / capacity at current speed, gauges show their readings; overstressed / too-slow warnings show without goggles. Create's goggle API (`IHaveGoggleInformation`, `IHaveHoveringInformation`, `IProxyHoveringInformation`, `GogglesItem.addIsWearingPredicate`). Client config `overlayWithoutGoggles` (not in Create) |
| Wrench | Create's wrench and `IWrenchable`: right-click rotates (on a hydro dam or housing it mirrors the segment front to back), sneak picks up into the inventory (also `create:wrench_pickup` vanilla blocks), sneak on an encased shaft / cog removes the casing, on an encased cog's axis face toggles that shaft end. Other mods' `c:tools/wrench` items work too |
| Placement assist | Shaft on a shaft extends the line (Create's pole helper, up to `equipment.placementAssistRange` 12); cog on a cog meshes. A translucent ghost shows where it will go, with an arrow by the crosshair (client config `ghostPreviews`, `placementIndicator`) |
| Particles | Create's rotation indicators (glitter swirl when a block is placed or a generator changes speed level; goggles only), fan air flow particles and the steam engine's steam jets |
| Debug readout (not in Create) | Right-click a kinetic block with a stick for the server's speed / stress / capacity / network size / slip state |
| Hydro dam (NOT in Create; no stress yet) | 2 deep x 3 high x 1 wide concrete segment, tiled Rust and Rebar concrete with panel joints: intake recess at the top upstream, a sloped downstream face under a set-back crest, an arched outlet with spray and mist while water passes, a grated deck between iron railings (fence-high collision). Housing: dark riveted steel with brass trim, a gauge, a top read-out and a copper pipe (Create-style, clean). Placeable, breakable as one piece. Placement: the aimed cell becomes the front (where the water leaves) and the dam extends back towards you, intake facing you, outlet facing away. Wrench mirrors it front to back, sneak + wrench picks it up. Water passes through; no rotation or stress yet - see the planned additions and CHANGELOG.md |

## How the port differs from Create 1.21.1

| Create 1.21.1 | This port (26.1.2) |
|---|---|
| Registrate | Plain `DeferredRegister`; JSON shipped by hand |
| Flywheel instancing + Catnip `SuperByteBuffer` renderers | `KineticBlockEntityRenderer` on the new BER pipeline: `extractRenderState` -> `KineticRenderState` -> `submit` via `SubmitNodeCollector` |
| `AllPartialModels` (Flywheel `PartialModel`) | NeoForge standalone models (`ModelEvent.RegisterStandalone`) baked to `BlockStateModelPart` |
| CompoundTag `read`/`write` | `ValueInput`/`ValueOutput` |
| `IBE.onRemove` -> `remove()` | `BlockEntity.preRemoveSideEffects` |
| Behaviours (`BlockEntityBehaviour`, `BeltProcessingBehaviour`, `ScrollValueBehaviour` etc.) | Ported with the same API; `read` / `write` take `ValueInput` / `ValueOutput`. The default `IBE` ticker is server-only (blocks needing client ticks register one) |
| Catnip (maths, data, animation, `SuperByteBuffer` / `CachedBuffers`, colours) | Replaced in `foundation.lib` with Catnip's names (see `docs/catnip-replacements.md`; `tools/port_imports.py` rewrites imports) |
| Catnip Outliner, networking, `AbstractSimiScreen` | Value boxes drawn in `SubmitCustomGeometryEvent`; NeoForge payloads (`foundation.networking.AllPackets`); plain `Screen` on `GuiGraphicsExtractor` |
| Catnip `Iterate`, placement helpers, `LangBuilder` | `foundation.utility.Iterate`, hand-written `AllShapes` (a `VoxelShaper` port is in `foundation.lib`), `foundation.placement` (`PlacementHelpers` registry + `PlacementClient` ghost / indicator), `foundation.utility.LangBuilder` / `CreateLang` (subset) |
| Goggle overlay as a `LayeredDraw` layer, `GogglesModel` | NeoForge GUI layer on `GuiGraphicsExtractor`; worn model picked by `display_context` in the item model definition |
| Wrench `useOn` | `onItemUseFirst` (26.1.2 runs a block's empty-hand action before the item's `useOn`) |
| `DirectionProperty` | `EnumProperty<Direction>` |
| `ResourceLocation` | `Identifier` |
| Rust and Rebar's `TiledModel` (BakedModelWrapper, 1.21.1) | `TiledBlockStateModel` (a `DelegateBlockStateModel` wrapping the baked block state model, installed in `ModelEvent.ModifyBakingResult`): 128 px textures are 8x8 block sheets whose UVs are recomputed from world position |

## Not ported yet (deliberately)

- **Stress extras:** the red/green overstress colour flash (26.1.2 block model submits take no colour; needs
  another approach).
- **Behaviours:** sided filtering, the package filter, copying filters by crafting
  (`ItemCopyingRecipe`), the wrench gear spinning with value boxes, brackets, sound scapes, the goggles
  config screen and custom overlay colours.
- **Connections:** chain drives, speed controller.
- **Processing recipes:** fluid ingredients/results; Create's animated JEI machine drawings.
- **Other:** Ponder, and everything not listed above.

## Planned additions (not in Create)

- **Gear tooth skipping:** on slight overstress (default up to 125% of capacity, configurable) a network
  with meshing cogs doesn't stop. The first cog mesh on the path from the source slips: everything downstream
  of it runs slower (theoretical speed x capacity / stress, so the load balances), with a stuttering spin and
  heavy smoke at the slipping mesh. Decisions: with several sources, the slipping mesh is the one nearest
  the strongest source; gearboxes count as a mesh (they contain gears). Shaft-only paths, or stress past
  the threshold, stop as in Create. Implemented; on in config for testing (likely off by default at release).
- **Encased behaviour, native to the port:** Create's encasing (shafts/cogs in casings), including encased
  fans and their processing catalysts (water, fire/lava, soul fire, etc. in front of the fan).
- **Live casing swaps:** placing a casing on any machine (press, fan, etc.) re-skins it in place. Every casing
  variant stays registered as the base machine, so all recipes, catalysts and JEI entries work whatever the casing.
- **Hydro dam (third water wheel type) - spillway:** a self-contained **rectangular 2 deep (along the flow) x 3
  high x 1 wide** concrete box. Placed side by side, the segments form a long chain that reads as a hydro dam.
  **Looks are the priority, stress is secondary.** Each segment has an intake recess near the top of the upstream
  face and an outlet recess at the bottom of the downstream face; the interior is not hollow, the recesses are
  faked with darker pixels. Thin piers sit between neighbours, the top is a flat walkway with a low parapet, and
  the 128 px Rust and Rebar concrete sheet is spread across the whole row. Water: water beside the intake makes the dam put a water source in front of the outlet, which flows away (removed again when the intake dries). Rotation and stress (segments side by side pass
  rotation along and add their capacity, values to be decided) are still to do; see CHANGELOG.md. Possible later:
  stairs-style placement variants (e.g. an arched layout).
- **Hydro dam placement and wrench:** the cell you aim at becomes the dam's *front* (downstream bottom cell,
  where the water leaves) and the segment extends back towards you, so the intake (top, upstream) faces you
  and the outlet (bottom, downstream) faces away. The housing places the same way when it is not clicked onto an
  existing dam or housing. The wrench mirrors a dam or housing front to back along its 2-block depth axis (it
  keeps the same six cells; the master block moves one block), so a dam and housing can be swapped to match
  quickly. Sneak + wrench picks the whole segment up. Not in Create.
- **Hydro dam housing (stress output for the dam):** a dark painted steel (riveted plating, brass trim, gauge, copper pipe) 2 deep x 3 high x 1 wide
  box placed beside a dam on either side, facing the same way. A powered dam (water passing through) powers
  the housing with nothing between them. A drive shaft runs along the width axis in a groove across the housing's
  upstream face, turning in plain sight; its ends are ordinary shaft connections, so housings next to each other
  join into one network and add their stress capacity, and the end of a row takes any shaft or cog. Status:
  looks and multiblock done; the kinetics are phase 6b.
- **Public casing API (later):** let other mods and modpack makers add casings, with the author supplying the
  looks (models/textures). Code: a stable `com.simibubi.create.api.casing` package, e.g. one call
  `CasingApi.registerEncasedSet(blocks, "brass", BRASS_CASING)` that registers the encased shaft / cogwheel /
  large cogwheel in the caller's namespace, wires encasing, casing swaps and removal, and adds them to the
  block entity types (`BlockEntityTypeAddBlocksEvent`); plus lookups (base, casing, variants). Also reachable
  through NeoForge inter-mod messages for mods that don't want a compile dependency. Modpack makers: a startup
  config file (e.g. `config/create-casings.json`, read before block registration, same file on server and
  clients) that calls the same API, with looks from a resource pack. KubeJS startup support possibly later.
  Datapacks/tags alone cannot add casings (blocks only register at startup). Until then: the port's own
  casings only.
- **Belt slipping (later):** belt drives slip the same way as cog meshes on slight
  overstress - no tooth stutter, a smooth slowdown with belt-squeal and smoke at the slipping belt.

## Building

Open the folder in IntelliJ as a Gradle project. ModDevGradle downloads Minecraft 26.1.2 and NeoForge.

```
./gradlew runClient
```

## License

See `LICENSE.md`, Create's own licence:
- **Code:** MIT, (c) The Create Team / The Creators of Create.
- **Assets** (textures and models from Create's `src/main/resources/assets`): All Rights Reserved, The Create Team.

The hydro dam's concrete and rebar textures come from the author's own Rust and Rebar mod.
Parts of `foundation.lib` are adapted from Catnip (MIT, The Create Team; `licenses/Catnip-Ponder-LICENSE`) via
Create Fly's 26.1 port (CC0).
The blaze burner's liquid fuel follows the Liquid Burner addon by Ferri_Arnus (LGPL-3.0, behaviour only, no source;
`licenses/LiquidBurner-NOTICE.md`).
The 26.1.2 port work is by Kragnoth.
