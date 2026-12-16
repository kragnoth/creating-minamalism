# Hand-off jobs

Self-contained tasks for another agent, one context window each. Read `docs/AGENT_GUIDE.md` first; its owner rules
and tools apply here.

Tool map for every agent: `AGENTS.md` at the repo root. `$M map <Member>` answers "what replaced X in 26.1.2"
without reading sources.

**Remaining work:** every planned job is listed in [`ROADMAP.md`](ROADMAP.md) (staged, `handoff/<id>/`).

**Staged jobs** (a `handoff/<id>/` folder with `PROGRESS.md`) follow
[`STAGED.md`](STAGED.md) instead of the steps below: the output is `port/` + an idempotent `apply.py`, the owner
tests and merges by running it, and progress is checkpointed so a job can span several agents.

## Doing a task

1. Clone, set up modkit (guide section 5), branch off `main`: `git checkout -b handoff/<id>`.
2. `python3 tools/modkit/modkit.py task <id> --dry`, then without `--dry`: installs the staging folder, ports the
   task's classes, registers the wiring, copies lang, runs check. Fix what it lists. (By hand instead:)
   If the task has a staging folder `handoff/<id>/`, install it first:
   `python3 tools/modkit/modkit.py install handoff/<id> --rm` (copies new files, merges lang keys, never
   overwrites; conflicts are listed and the folder is kept).
3. Do only what the task file says. Unclear? Note it under "Open questions" in your CHANGELOG entry instead of
   guessing big.
4. `python3 tools/modkit/modkit.py check` clean (errors 0) and `python3 tools/check_model_uvs.py`.
5. CHANGELOG entry `## Unreleased - <title> (<id>)` + README rows. Don't bump `mod_version`.
6. Commit as Kragnoth, `git push -u origin handoff/<id>` (never `main`).
7. Reply to the owner: what landed, differences from Create, what to test, open questions. Short.

Don't compile or launch the game. Don't touch files the task doesn't name.

## Writing a task (for the planning agent)

1. Pick content with `modkit brief --missing` and `modkit port-data --kinds recipe` (blocker histogram).
2. Stage the files so the worker needn't clone Create:
   ```
   M="python3 tools/modkit/modkit.py"; S=handoff/<id>/src/main/resources
   $M port-assets <block/item ids> --loot --out $S
   $M port-data --kinds recipe,tags --glob '<ids regex>' --assume <ids> --copy --convert --out $S
   ```
   Staged files sit outside `src/`, so they don't load (a tag naming an unregistered id would break the whole tag).
3. Write `docs/handoff/<id>-<name>.md`: goal, Java changes with exact registries and properties, existing files to
   edit (tags, creative tab), the template classes to copy, checks, owner test list. Keep it short: the worker reads
   it in full.
4. Add a row below and push to `main`.

## Tasks

`scope/<id>.txt` is `modkit scope` for each task (every Create class it needs, ported or not, external imports,
registry members). Parallel tasks share registries (`AllBlocks` etc.): keep additions in their own blocks of lines to
merge cleanly.

| Id | Task | Size (Create lines) | Depends on | Status |
|---|---|---|---|---|
| M2 | [Mechanical saw (stationary)](M2-mechanical-saw.md) | ~2.5k | - | merged to main |
| M3 | [Mechanical arm](M3-mechanical-arm.md) | ~3.8k | M0 (merged) | merged to main |
| M4 | [Hand crank, valve handles, sequenced gearshift, speed controller](M4-crank-and-controls.md) | ~2k | - | merged to main (tested in game 2026-12-14) |
| M5 | [Weighted ejector](M5-weighted-ejector.md) | ~1.5k | (M0 optional) | open |
| M6 | [Andesite + brass tunnels](M6-belt-tunnels.md) | ~2.1k | M0 (merged) | open |
| C0 | [Contraption prep: collision, SimpleRegistry, structure transforms + retrofit](C0-contraption-prep.md) | ~1.5k | `fix/ibe-client-tick`, M4 | merged to main (tested in game 2026-12-14) |
| C1a | [Bearing contraptions: contraption core (bearings only), saw / drill actors, static rendering](C1a-bearing-contraptions.md) | ~4k | C0, C1p (merged) | merged to main (compiles, untested) |
| R1a | Moving-part rendering hook + saw / drill parts (staged job R1a, folder removed after merge) | ~0.4k | C1a | merged to main (tested in game) |
| R1b | Deployer arm on contraptions (render) (staged; folder removed after merge) | ~0.15k | R1a | merged (`f6f6d06`, actor fix `0457506`), tested in game |
| C1s1 | Mounted storage API, registries, simple / chest / fallback types (staged; folder removed after merge) | ~0.9k | C1a | merged (`134670c`) |
| C1s2 | Mounted storage manager: storage moves, actors fill it (staged; folder removed after merge) | ~0.55k | C1s1 | merged, tested in game |
| C1s3 | Right-click interaction on moving contraptions (staged; folder removed after merge) | ~0.6k | C1s1, C1s2 | merged (`146ae19`), tested in game |
| C2d | Deployers on contraptions (staged; folder removed after merge) | ~0.35k | C1s2 (R1b for visuals) | merged, tested in game |
| C2v | Item vault as contraption storage (staged; folder removed after merge) | ~0.2k | C1s1, C1s2 | merged |
| C2a | Any mod's storage as contraption storage, port addition behind `mountAnyStorage` (staged; folder removed after merge; notes in `impl/contraption/storage/SnapshotMountedStorageType`) | ~0.3k | C1s2 | merged |
| C1c | Entity collision with contraptions (staged; folder removed after merge) | ~0.6k | C1a | merged, tested in game |
| E1 | Copper and netherite diving gear: helmets, backtanks (block + worn), boots, air HUD; port additions: netherite lava visuals, boot-weight toggle key (staged; folder removed after merge) | ~1.7k | - | merged, tested in game |
| C1b | Seats and riding: staged job [`handoff/C1b`](../../handoff/C1b/README.md) | ~0.6k | C1c | open (staged) |
| C2 | Contraption hooks for ported blocks | ~1.6k | - | superseded: C2d, C2v merged; the rest are staged jobs C2f, C2b, C2t, C2m ([ROADMAP](ROADMAP.md)) |

Done and removed: B1 brass materials, B2 brass funnel, G1 gearshift / clutch, D1-D3 deployer, T1 connected textures, V1 item vault, C1 chain drives, M0 shared UI / packets, M1 steam engine + boiler (see the changelogs).
