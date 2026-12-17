# Remaining port work: staged jobs

Every unported part of Create 6.0.11 that the port means to carry, as staged jobs (`handoff/<id>/`, protocol
[`STAGED.md`](STAGED.md)). Each folder holds the job README, PROGRESS checkpoints, Create and Create-Fly reference
sources (`ref/`), the block / item assets, loot, lang, recipes and tags already staged (`port/`), and an `apply.py`
template. Generated from `modkit brief --missing` on main `893586c`; sizes are Create source lines.

Also open (older format, `docs/handoff/<id>-*.md`): **M5** weighted ejector, **M6** andesite / brass tunnels.

## Order

Any job whose dependencies are merged can run in parallel with others: jobs only touch shared registries through
`apply.py` inserts. Suggested order by value: C2f/C2b/C2t/C2m, D4-D9, L1-L3, R2, F1-F3, K1-K4, C3-C12, Q, S, L4-L8,
P, T, X. Trains (T) and packaging (P) are the biggest; split a step further in its PROGRESS.md if an agent runs short.

## Decoration (mostly tooling, no dependencies)

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| D4 | Vanilla-stone palettes (staged; folder removed after merge) | ~0.5k | - | merged, compileJava + in-game test pending |
| D5 | Windows and connected glass (staged; folder removed after merge) | ~0.3k | - | merged, compileJava + in-game test pending |
| D6 | Copper shingles and tiles (staged; folder removed after merge) | ~0.5k | - | merged, owner marked complete 2026-12-16 |
| D7 | Metal bars, ladders, scaffolding, brackets (staged; folder removed after merge) | ~0.7k | - | merged, tested in game by the owner 2026-12-16 |
| D8 | Sliding doors and train trapdoors (staged; folder removed after merge) | ~1.0k | - | merged, compiled by the owner (not yet tested in game) |
| D9 | [Misc decoration: placard, rose quartz lamp, cardboard, experience, casings](../../handoff/D9/README.md) | ~0.7k | - | open |
| D10 | [Copycat blocks](../../handoff/D10/README.md) | ~2.0k | - | open |

## Kinetics

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| K1 | [Turntable, flywheel, cuckoo clocks](../../handoff/K1/README.md) | ~0.8k | - | open |
| K2 | [Mechanical crafter](../../handoff/K2/README.md) | ~1.8k | - | open |
| K3 | [Steam whistle](../../handoff/K3/README.md) | ~0.8k | - | open |
| K4 | [Nozzle](../../handoff/K4/README.md) | ~0.3k | - | open |

## Contraption hooks for ported blocks (replace C2)

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| C2f | Contraption hooks: funnel and depot (staged; folder removed after merge) | ~0.3k | C1s2 (merged) | merged, compileJava + in-game test pending |
| C2b | Contraption hooks: basin and blaze burner (staged; folder removed after merge) | ~0.2k | C1s2 (merged) | merged, compileJava + in-game test pending |
| C2t | Contraption hooks: fluid tanks (staged; folder removed after merge) | ~0.4k | C1s2 (merged) | merged, compileJava + in-game test pending |
| C2m | Contraption hooks: vanilla blocks (staged; folder removed after merge) | ~0.8k | C1s2 (merged) | merged, compileJava + in-game test pending |

## Contraption types and actors

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| C1b | [Seats and riding](../../handoff/C1b/README.md) | ~0.6k | C1c (merged) | open |
| C3 (merged) | Mechanical piston (staged; folder removed after merge) | ~1.5k | C1a (merged) | merged, tested in game by the owner 2026-12-16 |
| C4 (merged) | Rope pulley (staged; folder removed after merge) | ~1.2k | C3 (merged) | merged, tested in game by the owner 2026-12-16 |
| C5 | [Elevator pulley and contacts](../../handoff/C5/README.md) | ~2.1k | C4 (merged) | open |
| C6 | [Gantries](../../handoff/C6/README.md) | ~1.3k | C3 (merged) | open |
| C7 | [Minecart contraptions](../../handoff/C7/README.md) | ~4.0k | C1a (merged) | open |
| C8 | [Harvester and plough](../../handoff/C8/README.md) | ~0.7k | C1a (merged) | open |
| C9 | [Mechanical roller](../../handoff/C9/README.md) | ~1.3k | C1a (merged) | open |
| C10 | [Portable storage and fluid interfaces](../../handoff/C10/README.md) | ~1.0k | C1s2 (merged) | open |
| C11 | [Contraption controls, redstone contacts, sticker](../../handoff/C11/README.md) | ~1.4k | C1a (merged) | open |
| C12 | [Clockwork bearing and stabilised bearings](../../handoff/C12/README.md) | ~0.8k | C1a (merged) | open |

## Logistics

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| L1 | [Smart chute, item hatch, creative crate](../../handoff/L1/README.md) | ~0.8k | - | open |
| L2 | [Smart observer and threshold switch](../../handoff/L2/README.md) | ~1.3k | - | open |
| L3 | [Redstone link](../../handoff/L3/README.md) | ~1.1k | - | open |
| L4 | [Linked controller and lectern controller](../../handoff/L4/README.md) | ~1.5k | L3 | open |
| L5 | [Display link and nixie tubes](../../handoff/L5/README.md) | ~5.5k | - | open |
| L6 | [Display board](../../handoff/L6/README.md) | ~1.3k | L5 | open |
| L7 | [Clipboard](../../handoff/L7/README.md) | ~1.9k | - | open |
| L8 | [Toolboxes](../../handoff/L8/README.md) | ~2.5k | - | open |

## Redstone and fluids

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| R2 | [Redstone diodes, analog lever, latches](../../handoff/R2/README.md) | ~1.5k | - | open |
| R3 | [Controller rail](../../handoff/R3/README.md) | ~0.4k | - | open |
| F1 (merged) | Hose pulley (staged; folder removed after merge) | ~1.4k | C4 (merged) | merged, tested in game by the owner 2026-12-16 |
| F2 | [Fluid valve and smart fluid pipe](../../handoff/F2/README.md) | ~1.0k | - | open |
| F3 | [Creative fluid tank and potion fluids](../../handoff/F3/README.md) | ~0.7k | - | open |

## Equipment and items

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| Q1 | [Extendo grip](../../handoff/Q1/README.md) | ~0.7k | - | open |
| Q2 | [Potato cannon](../../handoff/Q2/README.md) | ~2.0k | - | open |
| Q3 | [Wand of symmetry](../../handoff/Q3/README.md) | ~1.4k | - | open |
| Q4 | [Handheld worldshaper](../../handoff/Q4/README.md) | ~2.5k | - | open |
| Q5 | [Crafting blueprint](../../handoff/Q5/README.md) | ~1.7k | - | open |
| Q6 | [Bells](../../handoff/Q6/README.md) | ~1.6k | - | open |
| Q7 | [Foods, materials and leftover items](../../handoff/Q7/README.md) | ~0.6k | - | open |
| Q8 | [Cardboard armour and sword](../../handoff/Q8/README.md) | ~0.5k | P1 | open |

## Schematics

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| S1 | [Schematics: items, table, placement tools](../../handoff/S1/README.md) | ~4.7k | - | open |
| S2 | [Schematicannon](../../handoff/S2/README.md) | ~2.4k | S1 | open |

## Packaging (Create 6 logistics)

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| P1 | [Packages and packager](../../handoff/P1/README.md) | ~3.9k | - | open |
| P2 | [Frogports and postboxes](../../handoff/P2/README.md) | ~2.6k | P1 | open |
| P3 | [Chain conveyor](../../handoff/P3/README.md) | ~2.9k | P1 | open |
| P4 | [Stock link and stock ticker](../../handoff/P4/README.md) | ~5.3k | P1 | open |
| P5 | [Redstone requester and factory gauge](../../handoff/P5/README.md) | ~4.8k | P4 | open |
| P6 | [Table cloths and shops](../../handoff/P6/README.md) | ~1.3k | P4 | open |

## Trains

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| T1 | [Track and track graph](../../handoff/T1/README.md) | ~10.0k | C1a (merged) | open |
| T2 | [Bogeys and trains](../../handoff/T2/README.md) | ~9.1k | T1 | open |
| T3 | [Stations and schedules](../../handoff/T3/README.md) | ~7.3k | T2 | open |
| T4 | [Signals and observers](../../handoff/T4/README.md) | ~2.1k | T1 | open |
| T5 | [Train controls and HUD](../../handoff/T5/README.md) | ~1.1k | T2 | open |

## Infrastructure

| Id | Job | Size | Depends on | Status |
|---|---|---|---|---|
| X1 | [JEI categories for ported machines](../../handoff/X1/README.md) | ~4.2k | - | open |
| X2 | [Commands](../../handoff/X2/README.md) | ~1.7k | - | open |
| X3 | [Advancements](../../handoff/X3/README.md) | ~1.3k | - | open |
| X4 | [Curios compat (goggles)](../../handoff/X4/README.md) | ~0.2k | - | open |

## Open bugs (fix in this order, before the next job)

- [x] **1. Contraptions vanish after a cold game start (fixed and merged, owner-confirmed 2026-12-16:
  the client discarded a contraption whose controller block entity had not arrived yet; now it waits).** Owner report (2026-12-16): a running rope
  pulley's moving structure has no render and no hitbox after closing and restarting the game; a relog in the same
  session is fine, and a freshly assembled one renders. Code reading found no difference from Create (save, spawn
  sync, bounds, controller, renderer). Diagnostics on branch `fix/contraption-reload-diag`: warnings on the silent
  paths that drop a contraption (no data on load, no contraption, no controller) and on a running actuator whose
  contraption never attaches. Next: owner's cold-start log says which one fires. Likely affects every contraption.
- [x] **2. Fluid recipes fail to load on a cold start (fixed on `fix/fluid-recipes`, owner-confirmed 2026-12-16: no Create recipe errors on a cold start).** Same owner log: Create recipes with fluid ingredients fail
  with "Fluid ... does not have components yet" (`mixing/lava_from_cobble`, `mixing/chocolate`, `mixing/honey`,
  `emptying/honey_bottle`), on the first data load of a game session only; `compacting/honey` and
  `filling/honey_bottle` fail on every load ("No key ingredient": old ingredient format). A dedicated server always
  starts cold, so there they would always be missing. Also seen in the same log: `crafting/appliances/chain_from_zinc`
  (unknown registry key).

## After the last job: final checks

Run once every job above is merged and the port compiles for the last time.

- [ ] **TODO: shaft placement parity (possibly fixed).** Owner report (2026-12-16): attaching items to shafts felt
  harder than in Create. Not reproducible after the D7 merge and the cog / shaft placement fixes (integrated cog
  helpers, powered shafts in the shaft line extender; see CHANGELOG), so possibly fixed by those merges. Check it
  programmatically against the Create 6 jar (Gradle cache, `com.simibubi.create/create-1.21.1`):
  - for every ported class, list the placement / interaction methods Create's class declares (`hasShaftTowards`,
    `getPreferredAxis` / `getPreferredFacing` / `getPreferredHorizontalFacing`, `getStateForPlacement`, `useItemOn`,
    `onItemUseFirst`, `getRotationAxis`) with one batched `javap -p` call and flag those the port's source lacks
    (on 2026-12-16 the only gaps were the two fixed ones and the water wheel / chute `useItemOn`, outside shafts);
  - compare the registered placement helpers (`PlacementHelpers.register`) with Create's classes that register one;
  - compare shapes used for shafts and cogwheels (`AllShapes`) with Create's values;
  - then ask the owner to retry shaft attachments in game (cogwheels, gearboxes, casings, brackets, machines).

## Not planned (decisions so far)

- **Ponder** (`infrastructure/ponder`, `foundation/ponder`, ~26k lines): needs Catnip; the owner chose not to port Catnip.
- **Datagen** (`foundation/data`, `infrastructure/data`): resources are ported from the Create jar instead.
- **Mixins** (`foundation/mixin`): replaced case by case with NeoForge events inside each job.
- **Game tests**, **ComputerCraft**, **train map** and small compat modules (Sodium, Pojav, FTB, Inventory Sorter, Dynamic Trees, Farmer's Delight, Framed Blocks, Tinkers): add later as their own jobs if wanted.
- `copper_backtank_placeable` / `netherite_backtank_placeable`: E1 made the backtank one equippable block item.
- `modkit brief` lists the encased cogwheels as missing: they are registered with built names (false positive).
