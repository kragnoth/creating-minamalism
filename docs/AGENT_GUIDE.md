# Agent / LLM hand-off guide: creating-minamalism

Read this first. It is enough to pick the work up in a new context window. It says what the project is, the
rules, where everything is, how to get the reference sources, and how to check work without a compiler.

## 1. What this is

A minimal working port of **Create** (simibubi / Creators of Create, 1.21.1 line) to **Minecraft 26.1.2 /
NeoForge 26.1.2.130**. The goal is Create's main machines and recipes. It is not a full port.

- Repo: `https://github.com/kragnoth/creating-minamalism`, branch `main` (the only branch).
- Mod id `create`, package `com.simibubi.create`. Create's ids, assets, data paths and save keys stay unchanged,
  so Create data drops in.
- Java 21+. Build with ModDevGradle (`./gradlew runClient`). `gradle.properties`: `minecraft_version=26.1.2`,
  `neo_version=26.1.2.130`.
- The port stays on 26.1.2. Upstream Create is moving to 26.4+, so do not write code for later versions.

## 2. Rules from the owner (Kragnoth). Follow them exactly.

1. **Do not change Create's behaviour or API.** Additions that are not in Create sit as a separate layer and are
   documented as port additions. Behaviour differences forced by 26.1.2 are allowed, and must be written down.
2. **Document as you go and push.** Every pass adds a `CHANGELOG.md` entry, newest first, saying what landed,
   what the port changes, and what is not done yet. Update the `README.md` tables too. Push to `main` so other
   agents can see it.
3. **Commit identity:** handle only, never a real name:
   `git -c user.name=Kragnoth -c user.email=kragnoth@users.noreply.github.com commit ...`
4. **Do not compile or launch the game** unless the owner asks for it. He compiles and tests in game himself.
   Check code statically instead (section 6). Nothing from phase G onwards has been compiled yet. Expect a
   compile-fix pass when he reports errors.
5. A "can you do X?" question means answer briefly whether it is feasible. Only implement when asked.
6. Keep replies direct and short. Do not end them with recaps of older open items.
7. When he gives a specific instruction (paths, approach), do exactly that. If you have serious doubts, say so
   and offer an alternative. Do not silently substitute your own approach.
8. **No Catnip / Flywheel / Ponder.** They are replaced white-room in `foundation.lib`, using Catnip's names
   (see `docs/catnip-replacements.md`). Write lean code native to 26.1.2. Borrow from Create Fly's 26.1 port
   only where it is clearly better, and note where it came from.
9. Gear slipping (a port addition) is on in config for testing. It will probably be off by default at release.
10. Licence: Create 6 code is "All Rights Reserved" upstream. The README's "MIT" line is probably wrong. This has
    been flagged to the owner. Do not change it unless he asks.
11. **JEI as you go.** Every new recipe type gets a JEI category in `compat/jei/CreateJEI.java` (usually a
    `ProcessingCategory`, which handles item and fluid slots and heat) with its machines as catalysts, and its
    type is added to the client sync in `Create.onDatapackSync` (JEI reads recipes from `CreateRecipeAccess`).

## 3. Status (2026-12-12)

All of the following is pushed. Details are in `CHANGELOG.md`.

- **Kinetics:**
  - shafts, cogs, gearboxes and the creative motor
  - water wheels and the large water wheel
  - hydro dam (a port addition)
  - millstone
  - speedometer and stressometer
  - encased fan with fan processing
  - encasing with andesite and copper casing
  - gear slipping (a port addition)
- **Equipment:** goggles and their overlay, wrench, rotation and air-flow particles, placement-assist ghosts.
- **Behaviour layer:**
  - `SmartBlockEntity` behaviours
  - belt transport behaviours
  - depot
  - press, including belt and depot pressing
  - scroll value boxes, with the value settings screen and packet
- **foundation.lib** (Catnip replacement): maths, data, animation, `SuperByteBuffer`, `CachedBuffers`, sprite
  shifts.
- **Belts (K1 to K4):**
  - connector placement, the chain, rotation passed along the chain, and the renderer (scrolling, dyed, pulleys)
  - `BeltInventory` transport, the transfer-API segment handler, and entities riding the belt
  - andesite casing, covers, and the slicer
  - K5 (belt slipping) is shelved as flavour.
- **L1:**
  - fluid ingredients and results in processing recipes
  - `SmartFluidTankBehaviour` on the transfer API
  - `GenericItemEmptying`

**Next:** Phase L is done (L5 heat landed in 6.4.0, uncompiled). Phase L was planned in `CHANGELOG.md` under "Plan - Phase L":

| Step | What it covers |
|---|---|
| L2 Basin | L2a block and block entity (done), L2b renderer (done), L2c `FilteringBehaviour` recipe filter (done, 6.3.0), L2d `BasinOperatingBlockEntity`, `BasinRecipe` (done) |
| L3 Mixer | Mixer and mixing recipes (done) |
| L4 Compacting | Press compacting and packing (done, 6.2.0) |
| L5 Heat | Blaze burner and heat levels (done, 6.4.0) |

Zinc materials and worldgen landed in 6.5.0 (Z1); 6.5.2 merged the separate L5a / L5b burner branch into the 6.5.1 tree
(see its CHANGELOG entry: only the `FakePlayer` fuel rule was missing). The recipes that still need heat (honey, tea,
chocolate, brass) wait for their fluids / items. Crushing wheels (Z2) landed in 6.6.0. Next: the natural stones (asurine, crimsite, limestone, ochrum, scoria, scorchia, veridium; their worldgen and recycling recipes), then brass. Then
the deployer and saw, then tunnels. Inventory manipulation arrives with its first users; the list / attribute filter
items (L2c-2) can land any time after L5.

**Landed since (6.6.1 to 6.9.0, all uncompiled unless the owner says so):** spout and item drain (6.7.0); JEI
categories for crushing, mixing, compacting, filling, emptying (6.7.1); belt-fed horizontal crushing wheels
(6.7.2); fluid pipes, glass / encased pipes, mechanical pump, fluid tank (6.8.0); andesite funnel, belt funnel,
chute, industrial iron block, the inventory manipulation behaviours (6.9.0, owner-tested in game).
Hand-off tasks for other agents are in `docs/handoff/`.

## 4. Repo map

| Path | What |
|---|---|
| `src/main/java/com/simibubi/create/` | `Create.java` (common entry, capability registration), `CreateClient.java` (client events, renderers, models, GUI layers), `All*.java` registries (blocks, items, block entities, partial models, sprite shifts, data components, recipe types, creative tabs) |
| `content/kinetics/...` | Kinetic blocks: `base/` (KineticBlock, KineticBlockEntity, KineticBlockEntityRenderer), `belt/`, `press/`, `fan/`, `millstone/`, `waterwheel/`, `hydrodam/`, `gauge/`, `motor/`, `simpleRelays/`, `deployer/` (recipe params only) |
| `content/logistics/depot/`, `content/equipment/` | Depot, goggles, wrench |
| `content/processing/recipe/` | `ProcessingRecipe`, params, outputs, `HeatCondition` |
| `content/fluids/transfer/` | `GenericItemEmptying` |
| `foundation/blockEntity/` | `SmartBlockEntity`, behaviours (`behaviour/`, `fluid/`, `scrollValue/`, value boxes) |
| `foundation/lib/` | Catnip replacement: `math`, `data`, `animation`, `render`, `theme` |
| `foundation/` (other) | `item/`, `utility/` (Iterate, LangBuilder, CreateLang), `placement/`, `networking/`, `gui/`, `model/` |
| `infrastructure/config/` | `AllConfigs` (common), `CClient` (client) |
| `src/main/resources/assets/create`, `data/create` | Hand-written or copied JSON, models and textures (no datagen) |
| `docs/` | This guide, `catnip-replacements.md` |
| `tools/` | `port_imports.py` (rewrites Catnip imports in a ported file and reports gaps), `check_model_uvs.py`, `dev/` (checks and edit helpers, section 6) |
| `CHANGELOG.md`, `README.md` | Pass history and plans; feature and difference tables |

## 5. Reference sources you need, and how to get them

The sandbox usually reaches GitHub but **not** the Mojang or NeoForge maven repositories. Clone what lives on
GitHub. Ask the owner to attach the rest. Expected local layout (the check scripts default to these paths; set
`MC_SRC` / `NEO_SRC` to override):

| What | Local path used so far | How to get it |
|---|---|---|
| This repo | `/home/claude/creating-minamalism` | Attach `kragnoth/creating-minamalism` with push access (session repo tool), or `git clone https://github.com/kragnoth/creating-minamalism` |
| Create 1.21.1 source (the reference for everything ported) | `/home/claude/src/create/Create-mc1.21.1-dev` | `git clone -b mc1.21.1/dev --depth 1 https://github.com/Creators-of-Create/Create`. Generated JSON (blockstates, recipes, loot) is under `src/generated/resources` |
| Minecraft 26.1.2 decompiled sources + vanilla assets | `/home/claude/src/mc26` (`net/minecraft/...java`, `com/mojang/...`, `assets/`, `version.json`) | Not downloadable here. Ask the owner to attach the Minecraft 26.1.2 sources jar from his dev setup (the decompiled Minecraft / NeoForge sources jar ModDevGradle produces for the IDE). Or ask for the 26.1.2 client jar (26.x ships unobfuscated) and decompile it with Vineflower. Unzip so that `net/minecraft/...` sits at the root |
| NeoForge 26.1.2.130 sources | `/home/claude/src/neo26/src` (`net/neoforged/neoforge/...`), patches in `/home/claude/src/neo26/ud/patches` | Ask the owner for `neoforge-26.1.2.130-sources.jar` (unzip to `neo26/src`) and `neoforge-26.1.2.130-userdev.jar` (its patches show NeoForge's changes to vanilla classes). Both are at `maven.neoforged.net/releases/net/neoforged/neoforge/26.1.2.130/` |
| Create Fly (Fabric Create port to 26.1.2; reference only) | `/home/claude/zurrtum/create-fly-26.1` (branch `26.1`), `create-fly` (branch `26.3`) | `git clone -b 26.1 https://github.com/ZurrTum/create-fly`. Its own changes are CC0; its Catnip/Ponder code is MIT (licence in `licenses/`) |

If one of these is missing, say which file or folder you need and why, and ask for exactly that. Example: "I need
NeoForge 26.1.2.130's sources jar to check `ResourceHandler`'s API; please attach
`neoforge-26.1.2.130-sources.jar`." Do not guess 26.1.2 or NeoForge APIs from memory. Many changed (section 7).

## 6. Checking work without a compiler (do this before every push)

```
python3 tools/dev/check_imports.py      # every import resolves against MC / NeoForge / repo sources -> "unresolved: 0"
python3 tools/dev/unused_imports.py     # no output = clean
python3 tools/check_model_uvs.py        # model UVs in 0-16 -> "0 out-of-range face(s)"
for f in $(git status --short | awk '{print $2}' | grep '\.json$'); do python3 -m json.tool "$f" >/dev/null || echo BAD $f; done
python3 tools/port_imports.py FILE      # when porting a Create file: rewrites Catnip imports, reports missing classes/members
```

Run the two `dev` scripts **without arguments** to scan everything. Called with arguments, they check only those
files. Also check method signatures you override or call against the 26.1.2 and NeoForge sources (grep them).
Compile errors usually come from there, not from imports. `tools/dev/ed.py` holds the helpers used for exact
search and replace and for sorted import insertion.

Workflow per pass:
1. Read Create's classes for the feature.
2. Port them into the same package and class names, keeping Create's logic, ids and save keys.
3. Mark each 26.1.2 change in the class javadoc ("Port of Create's X ... 26.1.2 / port changes: ...").
4. Copy the assets and data, converting to 26.1.2 formats.
5. Run the checks.
6. Write the CHANGELOG entry and update the README table.
7. Commit as Kragnoth and push.
8. Reply briefly with what landed, the port differences, and what to test.

## 7. 26.1.2 / NeoForge 26.1 notes learned so far (verify against the sources anyway)

- `ResourceLocation` is now `Identifier`. NBT read/write is `ValueInput` / `ValueOutput`:
  - `getIntOr`, `getBooleanOr`, `getString` (Optional), `read` / `store` with codecs
  - `child`, `childOrEmpty`, `childrenList` / `addChild`, `childrenListOrEmpty`
- Block entity rendering is extract, then render state, then submit. The renderer implements
  `BlockEntityRenderer<BE, State>` and is fed through `SubmitNodeCollector`:
  - `submitBlockModel`, `submitCustomGeometry(pose, RenderType, (pose, vc) -> ...)`, `submitText`
  - item models via `ItemModelResolver.updateForTopItem` plus `ItemStackRenderState.submit`
  - `getRenderBoundingBox(BE)` for culling
  - `CameraRenderState` is in `net.minecraft.client.renderer.state.level`
- `BakedQuad` is a record (`position(i)`, `packedUV(i)` via `UVPair.unpackU/V`, `direction()`, `materialInfo()`).
  `BlockStateModelPart.getQuads(Direction)`. Partial models are NeoForge standalone models (`AllPartialModels`).
  Block entity geometry is lit by the shader from normals, so there is no CPU diffuse shading.
- Blocks:
  - `useItemOn` returns `InteractionResult`; `TRY_WITH_EMPTY_HAND` passes to `useWithoutItem`
  - `affectNeighborsAfterRemoval` replaces `onRemove`
  - new signatures for `updateShape(state, LevelReader, ScheduledTickAccess, pos, dir, nPos, nState, random)`,
    `entityInside(..., InsideBlockEffectApplier, boolean)` and `getCloneItemStack(LevelReader, pos, state, boolean)`
  - `RenderShape` is only `MODEL` / `INVISIBLE`
  - `EnumProperty` replaces `DirectionProperty`
- The port's wrench acts in `onItemUseFirst`, which runs before the block's `useItemOn`. Wrench-specific block
  logic therefore goes in `IWrenchable.onWrenched` (see `BeltBlock`).
- Items and fluids use NeoForge's transfer API, not `IItemHandler` / `IFluidHandler`:
  - `ResourceHandler<ItemResource / FluidResource>`
  - `ItemStacksResourceHandler`, `FluidStacksResourceHandler`
  - `SnapshotJournal` for undoable custom handlers
  - `Transaction.openRoot()`
  - `Capabilities.Item.BLOCK`, `Capabilities.Fluid.BLOCK / ITEM`
  - `ItemUtil.insertItemReturnRemaining`, `FluidUtil.interactWithFluidHandler` (player bucket use)
- Recipe ingredients in JSON are strings (`"minecraft:stone"`, `"#c:stones"`). The port's fluid ingredient is
  `{"ingredient": "...", "amount": N}`.
- The default `IBE` ticker is server-only. Blocks that need client ticks (belt, depot, press) override
  `getTicker`. The kinetic render time is game time (`KineticBlockEntityRenderer.getRenderTime`).
- `MobEffects.SLOWNESS` is the old `MOVEMENT_SLOWDOWN`. `fallDistance` is a double.
  `Direction.getUnitVec3i()` / `fromAxisAndDirection(axis, dir)`.

## 8. Asking the owner for things

He compiles, tests in game, and reports errors or logs. Ask him for:
- compile errors or logs after a pass
- attachments for missing reference jars (section 5)
- decisions that change scope or design, for example zinc and brass, or brass casing on belts (which would need
  a casing-type block state or a model wrapper; see the K4 changelog)

Keep questions short and specific, and offer a recommended option.
