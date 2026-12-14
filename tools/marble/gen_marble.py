#!/usr/bin/env python3
"""Marble: a new natural palette stone (port addition, not in Create).

Marble is built the way Create builds its natural stones: a clone of asurine's block set with its own textures.
Base (4 natural variants), cut, polished cut, cut bricks, small bricks (stairs / slab / wall each), layered, pillar.

  python3 tools/marble/gen_marble.py             everything below, in order
  python3 tools/marble/gen_marble.py --json      clone asurine's JSON set as marble (blockstates, items, models, loot,
                                                 recipes, stone_types tag) and add marble to the shared tag lists + lang
  python3 tools/marble/gen_marble.py --textures  the 15 marble textures (see marble_textures.py)
  python3 tools/marble/gen_marble.py --worldgen  striated_marble configured / placed feature + biome modifier
  python3 tools/marble/gen_marble.py --java      Stone.MARBLE + the block registrations in AllPaletteBlocks
  python3 tools/marble/gen_marble.py --docs      CHANGELOG entry, README row, AGENT_GUIDE row

Every step is idempotent (files are rewritten; shared files only get marble if it is not in them yet), and the
shared files are patched in place rather than replaced, so this is safe to run on any state of the repo.
"""
import argparse, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "../.."))
RES = os.path.join(ROOT, "src/main/resources")
SRC, DST = "asurine", "marble"

CLONE_DIRS = [
    "assets/create/blockstates", "assets/create/items", "assets/create/models/block", "assets/create/models/item",
    "data/create/loot_table/blocks", "data/create/recipe", "data/create/tags/item/stone_types",
]
SHARED_TAGS = [
    "data/minecraft/tags/block/mineable/pickaxe.json", "data/minecraft/tags/block/walls.json",
    "data/minecraft/tags/block/slabs.json", "data/minecraft/tags/block/stairs.json",
    "data/minecraft/tags/item/walls.json", "data/minecraft/tags/item/slabs.json", "data/minecraft/tags/item/stairs.json",
]


def read(p):
    with open(p, encoding="utf-8") as f:
        return f.read()


def write(p, text):
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def sub(text):
    return text.replace(SRC, DST).replace(SRC.capitalize(), DST.capitalize())


def insert_after_last(lines, marker, new_lines):
    last = max(i for i, l in enumerate(lines) if marker in l)
    assert lines[last].rstrip().endswith(","), "expected another entry after the last " + marker
    return lines[:last + 1] + new_lines + lines[last + 1:]


# --- json --------------------------------------------------------------------------------------------------------------
def step_json():
    n = 0
    for d in CLONE_DIRS:
        folder = os.path.join(RES, d)
        for name in sorted(os.listdir(folder)):
            if SRC in name:
                write(os.path.join(folder, sub(name)), sub(read(os.path.join(folder, name))))
                n += 1
    print("json: cloned", n, "files from", SRC)

    for rel in SHARED_TAGS:
        p = os.path.join(RES, rel)
        text = read(p)
        if "create:cut_" + DST in text:
            print("json: tag already has marble:", rel)
            continue
        lines = text.split("\n")
        lime = [l for l in lines if "limestone" in l]
        lines = insert_after_last(lines, "limestone", [l.replace("limestone", DST) for l in lime])
        write(p, "\n".join(lines))
        print("json: tag +%d marble entries: %s" % (len(lime), rel))

    p = os.path.join(RES, "assets/create/lang/en_us.json")
    text = read(p)
    if '"block.create.marble"' in text:
        print("json: lang already has marble")
        return
    lines = text.split("\n")
    lime = [l for l in lines if re.search(r'"block\.create\.[a-z_]*limestone[a-z_]*"', l)]
    new = [l.replace("limestone", DST).replace("Limestone", DST.capitalize()) for l in lime]
    write(p, "\n".join(insert_after_last(lines, '"block.create.limestone_pillar"', new)))
    print("json: lang +%d marble entries" % len(new))


# --- textures ----------------------------------------------------------------------------------------------------------
def step_textures():
    sys.path.insert(0, HERE)
    import marble_textures
    root = os.path.join(RES, "assets/create/textures/block/palettes/stone_types")
    marble_textures.build(root, root, out=lambda *a: None)
    print("textures: 15 written")


# --- worldgen ----------------------------------------------------------------------------------------------------------
def step_worldgen():
    sys.path.insert(0, os.path.join(ROOT, "tools/worldgen"))
    import gen_worldgen as g
    # Marble is metamorphosed limestone: banded with calcite (its white partner) and a thin band of Create's limestone;
    # a stone / deepslate layer lets the blob grade into the surrounding rock.
    marble = g.pattern(
        lambda l: l.weight(4).block("create:marble").size(2, 5),
        lambda l: l.weight(2).block(g.M + "calcite").size(1, 3),
        lambda l: l.weight(1).block("create:limestone").size(1, 2),
        lambda l: l.weight(1).passive().size(1, 2))
    files = {
        "worldgen/configured_feature/striated_marble.json": g.layered([marble]),
        # 1 in 60 chunks; Create's 1 in 18 is shared by six patterns (about 1 in 108 each)
        "worldgen/placed_feature/striated_marble.json": g.placed("striated_marble", g.RARITY(60), -30, 70),
        "neoforge/biome_modifier/striated_marble.json": g.add_ore("#minecraft:is_overworld", "striated_marble"),
    }
    for rel, obj in files.items():
        p = os.path.join(RES, "data/create", rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        write(p, g.dump(obj))
    print("worldgen: 3 files written")


# --- java --------------------------------------------------------------------------------------------------------------
def step_java():
    p = os.path.join(ROOT, "src/main/java/com/simibubi/create/content/decoration/palettes/AllPaletteBlocks.java")
    s = read(p)
    if "MARBLE(" in s:
        print("java: AllPaletteBlocks already has marble")
        return
    enum_old = "\t\tLIMESTONE(() -> Blocks.SANDSTONE, 1.25f, MapColor.SAND),\n"
    assert enum_old in s, "LIMESTONE enum entry not found"
    s = s.replace(enum_old, enum_old +
                  "\t\t// Not in Create (port addition): white striated stone, properties of diorite\n"
                  "\t\tMARBLE(() -> Blocks.DIORITE, -1f, MapColor.QUARTZ),\n")
    a, b = s.index("\t\t// limestone\n"), s.index("\t\t// ochrum\n")
    block = s[a:b].replace("limestone", "marble").replace("LIMESTONE", "MARBLE").replace(
        "// marble\n", "// marble (port addition, not in Create)\n")
    s = s[:b] + block + s[b:]
    note = "- these through Registrate; here every block is registered with an explicit id.\n"
    assert note in s, "javadoc anchor not found"
    s = s.replace(note, note +
                  "- <p>\n- Marble is a port addition (not in Create): the same blocks and patterns as asurine, its own textures (made by\n"
                  "- {@code tools/marble}) and its own worldgen blobs (marble blended with calcite, limestone, stone).\n", 1)
    write(p, s)
    print("java: Stone.MARBLE + registrations added")


# --- docs --------------------------------------------------------------------------------------------------------------
CHANGELOG = """## Unreleased - Marble (port addition)

Branch `marble`. Not compiled or tested in game. **Not in Create**: a new natural stone built the way Create builds its own.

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

"""
README_ROW = ("| Marble (port addition) | New natural stone, not in Create, built like Create's own: 19 blocks (base with 4 natural "
              "variants, cut, polished, bricks, small bricks with stairs / slab / wall, layered, pillar), new white-grey veined textures, "
              "diorite properties. Generates as `create:striated_marble` blobs banded with calcite, limestone and stone: overworld, "
              "1 in 60 chunks, y -30..70, behind `worldgen.disableWorldGen`. Textures and JSON come from `tools/marble/` |")
GUIDE_ROW = ("| `tools/marble/` | `gen_marble.py` / `marble_textures.py`: marble (port addition) = asurine's JSON set cloned + shared "
             "tags / lang + generated textures + worldgen JSON + the Java registration; re-runnable |")


def step_docs():
    p = os.path.join(ROOT, "CHANGELOG.md")
    s = read(p)
    if "Unreleased - Marble" in s:
        print("docs: CHANGELOG already has the marble entry")
    else:
        i = s.index("\n## ") + 1          # first entry: newest first
        write(p, s[:i] + CHANGELOG + s[i:])
        print("docs: CHANGELOG entry added")

    for rel, row, anchor, after in [("README.md", README_ROW, "| Stone worldgen (W1)", True),
                                    ("docs/AGENT_GUIDE.md", GUIDE_ROW, "| `tools/worldgen/`", False)]:
        p = os.path.join(ROOT, rel)
        s = read(p)
        if "marble" in s.lower() and (row[:30] in s):
            print("docs: %s already has the marble row" % rel)
            continue
        lines = s.split("\n")
        idx = [n for n, l in enumerate(lines) if l.startswith(anchor)]
        if not idx:
            print("docs: !! no anchor %r in %s, add this row by hand:\n%s" % (anchor, rel, row))
            continue
        lines.insert(idx[0] + (1 if after else 0), row)
        write(p, "\n".join(lines))
        print("docs: row added to", rel)


if __name__ == "__main__":
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    for k in ("json", "textures", "worldgen", "java", "docs"):
        ap.add_argument("--" + k, action="store_true")
    a = ap.parse_args()
    steps = [k for k in ("json", "textures", "worldgen", "java", "docs") if getattr(a, k)] or \
            ["json", "textures", "worldgen", "java", "docs"]
    for k in steps:
        globals()["step_" + k]()
