# Changelog

Newest first. Every pass adds an entry here; when the file passes ~300 lines, move the oldest entries unchanged to
[`docs/changelog-archive.md`](docs/changelog-archive.md). State: everything up to commit `64daac0` (6.10.0) was
compiled and tested in game by the owner on 2026-12-13. Entries after that are untested until he says so.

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
