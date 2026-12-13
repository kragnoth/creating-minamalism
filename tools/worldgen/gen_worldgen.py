#!/usr/bin/env python3
"""Writes the mod's worldgen JSON (data/create/worldgen + neoforge/biome_modifier) from Create's definitions.

Create defines its worldgen in Java (AllLayerPatterns, AllConfiguredFeatures, AllPlacedFeatures, AllBiomeModifiers)
and lets datagen write the JSON. The port has no datagen, so the same definitions live here and this script
writes the same JSON. Edit a pattern / height / rarity below, run the script, commit the JSON.

  python3 tools/worldgen/gen_worldgen.py            write into src/main/resources/data/create
  python3 tools/worldgen/gen_worldgen.py --check    compare with Create's own generated JSON ($MODKIT_REF or
                                                    --ref DIR); prints OK only when every file is byte-identical
  python3 tools/worldgen/gen_worldgen.py --out DIR  write somewhere else (staging)

Output format = Create's datagen: 2-space indent, keys alphabetical except "type" first, no trailing newline.
"""
import argparse, json, os, sys

NS = "create"

# --- RuleTests / targets (Create: LayerPattern.Layer.Builder) -------------------------------------------------------
def tag_match(tag):
    return {"predicate_type": "minecraft:tag_match", "tag": tag}

STONE = tag_match("minecraft:stone_ore_replaceables")
DEEPSLATE = tag_match("minecraft:deepslate_ore_replaceables")
NETHER = tag_match("minecraft:base_stone_nether")

# Datagen writes a block's default state in full: rotated pillars (deepslate, basalt) carry axis=y.
PILLARS = {"minecraft:deepslate", "minecraft:basalt"}

def target(rule, block):
    state = {"Name": block}
    if block in PILLARS:
        state["Properties"] = {"axis": "y"}
    return {"state": state, "target": rule}

class Layer:
    """One layer of a pattern; .block() / .blocks() / .passive() add block choices, like Create's Layer.Builder."""
    def __init__(self, nether):
        self.nether = nether
        self.choices = []
        self.min_size = 1
        self.max_size = 1
        self.w = 1

    def weight(self, w):
        self.w = w
        return self

    def size(self, lo, hi):
        self.min_size, self.max_size = lo, hi
        return self

    def block(self, b):
        if self.nether:
            self.choices.append([target(NETHER, b)])
        else:
            self.blocks(b, b)
        return self

    def blocks(self, stone, deepslate):
        self.choices.append([target(STONE, stone), target(DEEPSLATE, deepslate)])
        return self

    def passive(self):
        return self.blocks("minecraft:stone", "minecraft:deepslate")

    def json(self):
        return {"max_size": self.max_size, "min_size": self.min_size, "targets": self.choices, "weight": self.w}

def pattern(*layers, nether=False):
    """pattern(lambda l: l.weight(2).block(...).size(2, 5), ...) -> list of layer JSON."""
    out = []
    for fn in layers:
        l = Layer(nether)
        fn(l)
        out.append(l.json())
    return out

# --- Create: AllLayerPatterns ----------------------------------------------------------------------------------------
M = "minecraft:"
CINNABAR = pattern(
    lambda l: l.weight(2).block("create:crimsite").size(2, 5),
    lambda l: l.weight(1).block(M + "tuff").block(M + "deepslate").size(2, 3),
    lambda l: l.weight(1).blocks(M + "deepslate", M + "tuff").size(2, 2),
    lambda l: l.weight(1).block("create:limestone").size(1, 2))

MAGNETITE = pattern(
    lambda l: l.weight(2).block("create:asurine").size(2, 5),
    lambda l: l.weight(1).block(M + "tuff").block(M + "deepslate").size(2, 3),
    lambda l: l.weight(1).blocks(M + "deepslate", M + "tuff").size(2, 2),
    lambda l: l.weight(1).block(M + "calcite").size(1, 2))

OCHRESTONE = pattern(
    lambda l: l.weight(2).block("create:ochrum").size(2, 5),
    lambda l: l.weight(2).block(M + "tuff").block(M + "deepslate").size(2, 3),
    lambda l: l.weight(2).block(M + "dripstone_block").size(1, 2))

MALACHITE = pattern(
    lambda l: l.weight(4).block("create:veridium").size(2, 5),
    lambda l: l.weight(2).block(M + "tuff").block(M + "andesite").size(2, 3),
    lambda l: l.weight(2).blocks(M + "tuff", M + "andesite").size(2, 2),
    lambda l: l.weight(3).block(M + "smooth_basalt").size(1, 2))

SCORIA = pattern(
    lambda l: l.weight(2).block("create:scoria").size(2, 5),
    lambda l: l.weight(2).block(M + "tuff").block(M + "andesite").size(2, 3),
    lambda l: l.weight(1).blocks(M + "tuff", M + "andesite").size(2, 2),
    lambda l: l.weight(1).block(M + "diorite").size(1, 2))

LIMESTONE = pattern(
    lambda l: l.weight(1).passive(),
    lambda l: l.weight(2).block(M + "calcite"),
    lambda l: l.weight(1).block(M + "diorite"),
    lambda l: l.weight(2).block("create:limestone").size(2, 4))

SCORIA_NETHER = pattern(
    lambda l: l.weight(1).passive(),
    lambda l: l.weight(2).block("create:scoria").size(2, 5),
    lambda l: l.weight(1).block(M + "blackstone").size(1, 2),
    lambda l: l.weight(1).block(M + "basalt").block(M + "smooth_basalt").size(2, 3),
    nether=True)

SCORCHIA_NETHER = pattern(
    lambda l: l.weight(4).passive(),
    lambda l: l.weight(8).block("create:scorchia").size(2, 5),
    lambda l: l.weight(4).block(M + "soul_soil").block(M + "soul_sand").size(1, 3),
    lambda l: l.weight(1).block(M + "magma_block"),
    lambda l: l.weight(4).block(M + "basalt").block(M + "smooth_basalt").size(2, 3),
    nether=True)

# --- Create: AllConfiguredFeatures -----------------------------------------------------------------------------------
def layered(patterns):
    return {"type": f"{NS}:layered_ore",
            "config": {"discard_chance_on_air_exposure": 0.0, "layer_patterns": patterns, "size": 32}}

CONFIGURED = {
    "zinc_ore": {"type": "minecraft:ore", "config": {
        "discard_chance_on_air_exposure": 0.0, "size": 12,
        "targets": [target(STONE, "create:zinc_ore"), target(DEEPSLATE, "create:deepslate_zinc_ore")]}},
    "striated_ores_overworld": layered([SCORIA, CINNABAR, MAGNETITE, MALACHITE, LIMESTONE, OCHRESTONE]),
    "striated_ores_nether": layered([SCORIA_NETHER, SCORCHIA_NETHER]),
}

# --- Create: AllPlacedFeatures ---------------------------------------------------------------------------------------
def placed(feature, frequency, lo, hi):
    return {"feature": f"{NS}:{feature}", "placement": [
        frequency,
        {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {
            "type": "minecraft:uniform", "max_inclusive": {"absolute": hi}, "min_inclusive": {"absolute": lo}}},
        {"type": f"{NS}:config_filter"}]}

COUNT = lambda n: {"type": "minecraft:count", "count": n}
RARITY = lambda n: {"type": "minecraft:rarity_filter", "chance": n}

PLACED = {
    "zinc_ore": placed("zinc_ore", COUNT(8), -63, 70),
    "striated_ores_overworld": placed("striated_ores_overworld", RARITY(18), -30, 70),
    "striated_ores_nether": placed("striated_ores_nether", RARITY(18), 40, 90),
}

# --- Create: AllBiomeModifiers ---------------------------------------------------------------------------------------
def add_ore(biomes, feature):
    return {"type": "neoforge:add_features", "biomes": biomes, "features": f"{NS}:{feature}", "step": "underground_ores"}

BIOME_MODIFIERS = {
    "zinc_ore": add_ore("#minecraft:is_overworld", "zinc_ore"),
    "striated_ores_overworld": add_ore("#minecraft:is_overworld", "striated_ores_overworld"),
    "striated_ores_nether": add_ore("#minecraft:is_nether", "striated_ores_nether"),
}

FILES = {}
for k, v in CONFIGURED.items():
    FILES[f"worldgen/configured_feature/{k}.json"] = v
for k, v in PLACED.items():
    FILES[f"worldgen/placed_feature/{k}.json"] = v
for k, v in BIOME_MODIFIERS.items():
    FILES[f"neoforge/biome_modifier/{k}.json"] = v

# --- JSON writer (vanilla datagen layout) ----------------------------------------------------------------------------
def order(o):
    if isinstance(o, dict):
        keys = sorted(o, key=lambda k: (k != "type", k))
        return {k: order(o[k]) for k in keys}
    if isinstance(o, list):
        return [order(x) for x in o]
    return o

def dump(o):
    return json.dumps(order(o), indent=2, ensure_ascii=False)

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--out", default=None, help="output data/create folder (default: the repo's src/main/resources/data/create)")
    ap.add_argument("--check", action="store_true", help="compare with Create's generated JSON instead of writing")
    ap.add_argument("--ref", default=None, help="Create's src/generated/resources/data/create (default: $MODKIT_REF/...)")
    a = ap.parse_args()

    if a.check:
        ref = a.ref or os.path.join(os.environ.get("MODKIT_REF", ""), "src/generated/resources/data/create")
        if not os.path.isdir(ref):
            sys.exit(f"no reference folder at {ref} (set MODKIT_REF or --ref)")
        bad = 0
        for rel, obj in FILES.items():
            path = os.path.join(ref, rel)
            want = open(path, encoding="utf-8").read() if os.path.exists(path) else None
            got = dump(obj)
            if want is None:
                print("MISSING in reference:", rel); bad += 1
            elif want != got:
                print("DIFFERS:", rel); bad += 1
        print("OK: all %d files identical to Create's generated JSON" % len(FILES) if not bad else f"{bad} problem(s)")
        sys.exit(1 if bad else 0)

    root = a.out or os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../src/main/resources/data/create")
    for rel, obj in FILES.items():
        path = os.path.normpath(os.path.join(root, rel))
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(dump(obj))
        print("wrote", os.path.relpath(path))

if __name__ == "__main__":
    main()
