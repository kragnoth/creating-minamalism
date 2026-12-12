# Handback: B2 - Brass funnel and brass belt funnel

Worked from a fresh clone of `main` at `3391a58` (includes the merged B1). Nothing committed or pushed, nothing
compiled. This zip has ONLY changed / added files, each in full, laid out as in the repo.

## Apply
1. Be on a clean `main` at `3391a58` or later (the 7 modified files are full replacements: if you've edited
   `AllBlocks`, `AllItems`, `AllBlockEntityTypes`, `AllCreativeModeTabs`, `FunnelBlockEntity`, `CHANGELOG.md`,
   `README.md`, `en_us.json` or `mineable/pickaxe.json` since, apply by hand instead; the diffs are tiny).
2. `git checkout -b handoff/B2`, copy the CONTENTS of `B2-handback/` over the repo root (not the folder itself).
3. `rm HANDBACK.md`; `git rm -r handoff/B2` (staged copy, already installed).
4. Build, then commit as Kragnoth and push the branch. Set B2 to done in `docs/handoff/README.md` after merge.

## What was done
- Installed `handoff/B2` (blockstates, 16 models, item model + definition, 6 textures, 2 loot tables, recipe, 2 lang
  keys).
- `BrassFunnelBlock` (new, copy of `AndesiteFunnelBlock` with `BRASS_BELT_FUNNEL`).
- `FunnelBlockEntity`: `import com.simibubi.create.AllBlocks;` (first import) and `supportsFiltering()` returns
  `state.is(BRASS_BELT_FUNNEL) || state.is(BRASS_FUNNEL)`; javadoc fixed.
- `AllBlocks`: `BRASS_FUNNEL`, `BRASS_BELT_FUNNEL` after the andesite pair, plus the `BrassFunnelBlock` import.
- `AllBlockEntityTypes.FUNNEL`: both brass blocks added. `AllItems.BRASS_FUNNEL` (`FunnelItem`).
  `AllCreativeModeTabs`: after the andesite funnel. `mineable/pickaxe.json`: both blocks.
- CHANGELOG "Brass funnel (B2)" and README ("Andesite Funnel" row now says "Filtering: see Brass Funnel", new
  "Brass Funnel" row). `mod_version` not bumped.

## Notes
- The brass funnel recipe needs `create:electron_tube`, which the port lacks: it fails to load (logged, harmless).
  Owner decision, documented in CHANGELOG as not ported. Use `/give @s create:brass_funnel`.
- Checks: JSON valid, every brass funnel model texture resolves, UV check 0. `check_imports.py` /
  `unused_imports.py` NOT run (no MC / NeoForge sources in sandbox): compile to confirm. Most likely compile risk is
  none beyond the single new import; all other lines are copies of the andesite equivalents.
- Open questions: none.
- Owner test list: see CHANGELOG entry (give, chest + filter, amount by scroll, belt funnel only takes the filtered
  item, depot belt funnel, filter drops on break).
