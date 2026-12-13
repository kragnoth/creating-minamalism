# Changelog

Newest first. Every pass adds an entry here; when the file passes ~300 lines, move the oldest entries unchanged to
[`docs/changelog-archive.md`](docs/changelog-archive.md). State: everything up to commit `64daac0` (6.10.0) was
compiled and tested in game by the owner on 2026-12-13, and so is Connected textures (T1). Other entries after that
are untested until he says so.

## Unreleased - modkit: override access, generic returns, unknown constants, lang, sounds / particles, env (tooling)

Branch `tooling/modkit-checks`. No mod content changed. From the M1 pass: three compile errors got past `check`.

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

## Unreleased - Shared UI / packets (M0)

Branch `handoff/M0`. Untested; not compiled. `mod_version` not bumped. Ported from the kit's Create snapshot (6.0.11).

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
