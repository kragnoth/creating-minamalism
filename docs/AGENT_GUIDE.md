# Agent / LLM guide: creating-minamalism

Read this first; it is enough to start in a new context window. Then read only what the task needs.
Token rule: use the tools in section 5 instead of opening large source files.

## 1. What this is

A minimal working port of **Create** (1.21.1 line) to **Minecraft 26.1.2 / NeoForge 26.1.2.130**: Create's main
machines and recipes, not a full port. Repo `https://github.com/kragnoth/creating-minamalism`, branch `main`.
Mod id `create`, package `com.simibubi.create`; Create's ids, asset / data paths and save keys are unchanged, so
Create's JSON drops in. Java 25, ModDevGradle. Stays on 26.1.2 (don't write code for later versions).

## 2. Owner rules (Kragnoth). Follow them exactly.

1. **Don't change Create's behaviour or API.** Port additions are a separate, documented layer. Differences forced
   by 26.1.2 are fine and must be written down (class javadoc + CHANGELOG).
2. **Document as you go and push.** Every pass: a `CHANGELOG.md` entry (newest first: what landed, port changes,
   not done yet), README table rows updated, push.
3. **Commit identity:** `git -c user.name=Kragnoth -c user.email=kragnoth@users.noreply.github.com commit ...`
   Never a real name.
4. **Don't compile or launch the game** unless asked. The owner compiles and tests in game, then reports errors.
5. "Can you do X?" = answer feasibility briefly; implement only when asked.
6. Replies short and direct; no recaps of older open items.
7. Do exactly what a specific instruction says; if you have serious doubts, say so and offer an alternative.
8. **No Catnip / Flywheel / Ponder dependencies** (white-room replacements in `foundation/lib` with Catnip's names).
   When a task needs more of them, take the 26.1.2 code from the pinned Create-Fly reference (section 5, `modkit fly`):
   Catnip, Ponder, Flywheel are MIT, Fly's own changes CC0; keep the original package names, replace Fabric calls
   with NeoForge ones, and credit the source in the class javadoc + `licenses/`.
9. Gear slipping (port addition) stays on in config for testing.
10. Licence: the README's "MIT" line is probably wrong (Create 6 code is All Rights Reserved upstream). Flagged to
    the owner; don't change it unless asked.
11. **JEI as you go:** every new recipe type gets a JEI category and is added to the client recipe sync.

## 3. Status (2026-12-13)

- Everything up to commit `64daac0` (6.10.0), plus connected textures (T1, merge `3930c51`) and the steam engine /
  boiler (M1) with the pipe / pump fixes, is compiled and **tested in game by the owner**. Other later entries in
  `CHANGELOG.md` are untested until he says so.
- What exists: the README "What's in" table. Quick numbers: `python3 tools/modkit/modkit.py brief`.
- Landed: kinetics, belts, depot, basin / mixer / press / compacting, heat (blaze burner), millstone, fan
  processing, crushing wheels, spout / item drain, fluid pipes / pump / tank, andesite + brass funnels, chutes,
  gearshift / clutch, zinc, brass + casings, sand paper, rose quartz, electron tube, natural stone palettes + their worldgen (W1),
  deployer (block, renderer, belt / depot processing), item vault (V1), metal girders, mechanical drill (stationary, with the 6.0.10 cobblegen optimisation), honey + chocolate fluids (limestone / scoria generation), connected textures (T1: `CTBlockStateModel`, client table
  `AllCTBehaviours`; new CT blocks are one line there), shared UI / packets (M0), steam engine + boiler (M1).
- Item vault (V1), chain drives (C1), M0, M1, list / attribute filters (menus: `foundation/gui/menu`,
  `AllMenuTypes`, screens bound in `CreateClient`): landed. Open hand-off jobs: M2-M6 (`docs/handoff/README.md`).
- Contraptions: C1a (core, bearings, saw / drill actors, block-model rendering) landed; R1a (saw blade / drill head drawn on contraptions, no Flywheel) merged; C1b (collision, interaction, mounted storage) next.
- Not yet (candidates): saw, tunnels, smart chute, vanilla-stone
  palettes, mechanical crafter, Create's other decoration (ladders, bars, windows,
  copper shingles / tiles; their CT now has a home), Create's `ConnectedPillarBlock` (pillar
  columns joining sideways). `modkit port-data --kinds recipe` ranks which missing item unlocks most recipes.
- Hand-off jobs for other windows: `docs/handoff/`.
- Addon API (`docs/ADDON_GUIDE.md`; addon CT hooks in `AllCTBehaviours`, `Partial.of` / `DirectionalPartial.of`, spouting and open-pipe effect registries, `modkit addon-gap`). Added for Blightworks: `SimpleRegistry` (+ `impl.registry`), `BlockStressValues.IMPACTS` /
  `CAPACITIES` (registered value first, else the config, so Create's own blocks are unchanged), `TooltipModifier` +
  `ItemDescription` (hold-Shift summaries from `.tooltip.*` lang keys, hooked in `CreateClient.onTooltip`),
  `HorizontalAxisKineticBlock`. `SimpleRegistry.get(StateHolder)` handles block and fluid states only (no mixin accessor).

## 4. Repo map

| Path | What |
|---|---|
| `src/main/java/com/simibubi/create/` | `Create.java` (common entry, capabilities, datapack sync), `CreateClient.java` (renderers, models, GUI), `All*.java` registries |
| `content/kinetics/`, `content/processing/`, `content/fluids/`, `content/logistics/` (depot, funnel, chute), `content/equipment/`, `content/decoration/palettes/` | Ported content, Create's package layout |
| `foundation/blockEntity/` | `SmartBlockEntity` + behaviours (filtering, scroll values, inventory manipulation, fluid tanks) |
| `infrastructure/worldgen/` | `LayeredOreFeature` (`create:layered_ore`), `LayerPattern`, `ConfigPlacementFilter`; the data they read is generated by `tools/worldgen/gen_worldgen.py` |
| `foundation/lib/` | Catnip replacement (`docs/catnip-replacements.md`) |
| `compat/jei/` | `CreateJEI` and categories |
| `infrastructure/config/AllConfigs` | Common config |
| `src/main/resources/` | Hand-written / copied JSON, models, textures (no datagen) |
| `docs/` | This guide, `PORTING_NOTES.md` (26.1.2 API cheat sheet), `catnip-replacements.md`, `changelog-archive.md`, `handoff/` |
| `tools/modkit/` | Static checker + porting kit (section 5); config `modkit.json`, rules `modkit_rules.json` at the repo root; `mapdb/` = permanent 1.21.1 -> 26.1.2 API map, `convert/` = whole-tree converter (`AGENTS.md`) |
| `tools/material_dust_kit/` | Dust texture generator (`dustgen.py`, `materials.json`, template, prebuilt pack in `dist/`); see its README |
| `tools/marble/` | `gen_marble.py` / `marble_textures.py`: marble (port addition) = asurine's JSON set cloned + shared tags / lang + generated textures + worldgen JSON + the Java registration; re-runnable |
| `tools/worldgen/` | `gen_worldgen.py`: Create's layer patterns / placement / biome modifiers -> `data/create/worldgen` + `neoforge/biome_modifier` JSON (`--check` compares with Create's own generated JSON) |
| `tools/hydrodam/` | Hydro dam / housing looks: `gen_models.py` (all cell + item models), `gen_textures.py RUST_AND_REBAR_CHECKOUT` (clean steel, grate, rail, pipe, gauge, read-out), `preview.py OUT.png` (offline render of a dam row + housing, ~2 min) |
| `tools/` other | `port_imports.py` (Catnip import rewrite), `check_model_uvs.py`, `recolor_casing.py`, `dev/check_content.py` (loot / mineable tag checks), `dev/ed.py` (edit helpers) |

## 5. Tools (do this instead of reading big files)

Setup once per sandbox: `pip install --break-system-packages -r tools/modkit/requirements.txt`. Sources: see
section 6. `modkit.json` has `env_defaults` for the usual layout, so with that layout nothing needs exporting.

| Need | Command (`M="python3 tools/modkit/modkit.py"`) |
|---|---|
| Project state in ~20 lines | `$M brief` (`--missing` lists Create blocks / items not registered yet) |
| What replaced a 1.21.1 member (or proof it's unchanged) | `$M map Entity.hurt Inventory.items ResourceLocation` (permanent API map: status, usage, ranked replacements with confidence; try this before `api` or sources) |
| Convert a whole old-version source tree | `$M convert <old src/main/java> --out /tmp/ported --cp @oldcp.txt` (javac-exact + API map + rules; leftovers marked `// PORT?`; see `AGENTS.md`) |
| Old / new compile classpath, error count of a tree | `$M oldcp <gradle project> --out cp.txt`, `$M errcount <tree> --cp @cp.txt` |
| A vanilla / NeoForge / port signature | `$M api BlockBehaviour --grep updateShape` (`--inherited`, `--fields`) |
| Check everything before pushing | `$M check` (imports, signatures incl. override access / generic returns / unknown constants, assets, lang keys, json; ~5 s) plus `python3 tools/check_model_uvs.py` |
| Lang keys the code uses but `en_us.json` lacks | `$M lang` (`--copy` takes them from Create) |
| What a Create class needs | `$M scope Create/path/Foo.java --ignore 'advancement\|contraption'` |
| A whole hand-off job | `$M task M3` (install, port the task's classes incl. renderers and packets, register the wiring, lang, check; `--dry` first) |
| First draft of ported classes | `$M port content/kinetics/foo/FooBlock content/kinetics/foo/FooBlockEntity` (drafts in place + one fix list; renderers come out on extract / state / submit; then small edits, `$M check`) |
| Registry wiring for ported classes | `$M register --tag M3` (dry run), `--apply` (blocks, items, BEs, renderers, partials, recipe types + sync, sounds, configs, packets, tags, stress) |
| Many signatures at once | `$M api ServerPlayer.openMenu Inventory.save BucketItem.getContent` |
| What the port changed in a class | `$M refdiff src/main/java/.../Foo.java` |
| Copy a block's / item's assets from Create | `$M port-assets name1 name2 --loot` (`--out DIR` stages them; `--sound id..` / `--particle id..` for sounds.json entries + .ogg and particle definitions + sprites) |
| Copy recipes / tags that are now portable | `$M port-data --kinds recipe --glob 'name' --copy --convert` (`--assume newitem` counts items you're adding; `--out DIR` stages) |
| Merge a staged folder | `$M install DIR --rm` |
| Catnip / Ponder / Flywheel / Create code already on 26.1 (Fabric port) | `bash tools/fly/fetch.sh` once, then `$M fly <regex>` (list), `--show` (print, packages mapped to the originals), `--copy DIR` (write a starting copy; Fabric imports listed) |
| Ranking of what to port next | `$M port-data --kinds recipe` (blocker histogram) |
| A dust item texture in the shared style | `python3 tools/material_dust_kit/dustgen.py tools/material_dust_kit/materials.json /tmp/d --only <material>` (add the material to `materials.json` first; README in that folder) |

All of it is in `tools/modkit/MODKIT.md`. `0 findings` is not a proof: signatures of argument types, behaviour and
rendering are only checked in game.
When overriding, look the method up on the class you actually extend (`$M api YourSuper --grep name --inherited`):
the first hit is the one that binds (access and return type included), not a grandparent's.

## 6. Reference sources

| What | Usual path (`modkit.json` env_defaults) | Get it |
|---|---|---|
| Create 1.21.1 (reference) | `/home/claude/src/create/Create-mc1.21.1-dev` (`MODKIT_REF`) | `git clone --depth 1 -b mc1.21.1/dev https://github.com/Creators-of-Create/Create` |
| Minecraft 26.1.2 sources | `/home/claude/src/mc26` (`MODKIT_MC`; dir containing `net/`, `com/`) | Not downloadable in the sandbox: ask the owner for the decompiled sources jar from his dev setup, unzip |
| NeoForge 26.1.2.130 sources + patches | `/home/claude/src/neo26/src` (`MODKIT_NEO`), `/home/claude/src/neo26/ud/patches` (`MODKIT_NEO_PATCHES`) | Ask for `neoforge-26.1.2.130-sources.jar` (unzip to `src`) and `-userdev.jar` (unzip to `ud`) |

| Create-Fly (Fabric, MC 26.1.2; Catnip / Ponder / Flywheel embedded) | `/home/claude/src/create-fly` (`MODKIT_FLY`) | `bash tools/fly/fetch.sh` (pinned commit `797422d`) |

If you were given the hand-off kit (`creating-minamalism-handoff.zip`): `bash setup.sh`, then
`python3 tools/modkit/modkit.py env <kit>/env.sh` once (writes the gitignored `.modkit_env.sh`; every modkit run reads
it, so each new shell needs no `source`); see its `HANDOFF.md`. `$M env` shows the paths in use.

Missing one? Ask for exactly that file and say why. Don't guess 26.1.2 APIs from memory (`docs/PORTING_NOTES.md`).

## 7. Workflow per pass

Start of any session: `AGENTS.md` (repo root) maps every tool and doc. Porting a mod other than Create: its recipe
(`oldcp` -> `convert` -> `errcount` -> fix `// PORT?` lines). For this repo:

1. `$M brief`; read the top of `CHANGELOG.md`. 2. `$M scope` the Create classes. 3. `$M port` the classes, fix the listed lines
with small edits (never rewrite a whole file; never print whole drafts). Port into the same package /
class names, keeping Create's logic, ids and save keys; mark 26.1.2 changes in the class javadoc ("Port of Create's
X ... 26.1.2 / port changes: ..."). 4. `port-assets` / `port-data`. 5. `$M check`. 6. CHANGELOG entry + README rows.
7. Commit as Kragnoth, push. 8. Reply: what landed, port differences, what to test.

## 8. Asking the owner

Ask for compile errors / logs after a pass, missing reference jars (section 6), and scope or design decisions. Keep
questions short with a recommended option.
