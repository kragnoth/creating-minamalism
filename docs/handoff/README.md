# Hand-off jobs

Self-contained tasks for another agent, one context window each. Read `docs/AGENT_GUIDE.md` first; its owner rules
and tools apply here.

## Doing a task

1. Clone, set up modkit (guide section 5), branch off `main`: `git checkout -b handoff/<id>`.
2. If the task has a staging folder `handoff/<id>/`, install it first:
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

| Id | Task | Size | Depends on | Status |
|---|---|---|---|---|
| T1 | [Connected textures on 26.1.2](T1-connected-textures.md) | medium-large (model hook + CT classes) | - | open |
| V1 | [Item vault](V1-item-vault.md) | medium | T1 for its CT only (can start before) | open |
| C1 | [Encased chain drive, adjustable chain gearshift](C1-chain-drives.md) | small-medium | - | open |

Done and removed: B1 brass materials, B2 brass funnel, G1 gearshift / clutch, D1-D3 deployer (see the changelogs).
