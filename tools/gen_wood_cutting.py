#!/usr/bin/env python3
"""Writes Create's runtime wood cutting recipes for vanilla items as static JSON.

Create 6 builds these at load time (`foundation/data/RuntimeDataGenerator.cuttingRecipes`, into a dynamic pack):
logs / woods -> stripped, stripped -> planks, planks -> stairs, slab, fence, fence gate, door, trapdoor, pressure
plate, button, sign. The port has no dynamic pack yet, so this script applies the same regexes and rules to the
26.1.2 vanilla item list and writes the result under
`data/create/recipe/cutting/runtime_generated/compat/minecraft/` (same recipe ids as Create's).
Modded woods (Create's other namespaces) are not covered.

Usage: python3 tools/gen_wood_cutting.py MC_SOURCES_DIR [OUT_RESOURCES_DIR]
  MC_SOURCES_DIR: decompiled 26.1.2 sources (dir containing net/), e.g. $MODKIT_MC
  OUT_RESOURCES_DIR: default src/main/resources
"""
import json
import os
import re
import shutil
import sys

STRIPPED_PREFIX = re.compile(r"(\w*)??stripped_(\w*)(_log|_wood|_stem|_hyphae|_block|(?<!_)wood)()$")
STRIPPED_SUFFIX = re.compile(r"(\w*)(_log|_wood|_stem|_hyphae|_block|(?<!_)wood)(\w*)_stripped(\w*)")
NON_STRIPPED = re.compile(r"^(?!stripped_)([a-z_]+)(_log|_wood|_stem|_hyphae|(?<!bioshroom)_block)(([a-z_]+)(?<!_stripped))?$")


def vanilla_item_ids(mc):
	src = open(os.path.join(mc, "net/minecraft/world/item/Items.java"), encoding="utf-8").read()
	ids = set()
	for m in re.finditer(r"public static final Item (\w+) = (\w+)\(\s*(\"([a-z0-9_]+)\")?", src):
		ids.add(m.group(4) if m.group(4) else m.group(1).lower())
	return ids


def generate(items):
	recipes = {}

	def recipe(inp, out, count=1):
		if out not in items:
			return
		rid = f"{inp}_to_{out}"
		res = {"id": "minecraft:" + out}
		if count != 1:
			res["count"] = count
		recipes[rid] = {
			"type": "create:cutting",
			"ingredients": ["minecraft:" + inp],
			"processing_time": 50,
			"results": [res],
		}

	for path in sorted(items):
		m = STRIPPED_PREFIX.search(path)
		found = m is not None
		in_prefix = found
		if not found:
			m = STRIPPED_SUFFIX.search(path)
			found = m is not None
		no_stripped = False
		if not found and ("stripped_" + path) not in items and (path + "_stripped") not in items:
			m = NON_STRIPPED.search(path)
			found = m is not None
			no_stripped = True
		if not found:
			continue
		prefix = m.group(1) if in_prefix and m.group(1) is not None else ""
		suffix = (m.group(3) or "") + (m.group(4) or "") if not in_prefix and not no_stripped else ""
		typ = m.group(3 if in_prefix else 2)
		name = m.group(2 if in_prefix else 1)
		base = name + ("wood" if typ == "wood" else "")
		non_stripped = prefix + name + typ + suffix
		planks = base + "_planks"
		planks_count = 3 if "block" in typ else 6
		if not no_stripped:
			if non_stripped in items:
				recipe(non_stripped, path)
			recipe(path, planks, planks_count)
		elif planks in items:
			# Create tags these (runtime_generated/compat/<ns>/<base>); none exist in vanilla.
			print(f"skip (needs runtime tag): {path} -> {planks}", file=sys.stderr)
		if "_wood" not in path and "_hyphae" not in path and planks in items:
			for out, n in ((base + "_stairs", 1), (base + "_slab", 2), (base + "_fence", 1), (base + "_fence_gate", 1),
					(base + "_door", 1), (base + "_trapdoor", 1), (base + "_pressure_plate", 1), (base + "_button", 1),
					(base + "_sign", 1)):
				recipe(planks, out, n)
	return recipes


def main():
	if len(sys.argv) < 2:
		sys.exit(__doc__)
	out_root = sys.argv[2] if len(sys.argv) > 2 else "src/main/resources"
	out = os.path.join(out_root, "data/create/recipe/cutting/runtime_generated/compat/minecraft")
	recipes = generate(vanilla_item_ids(sys.argv[1]))
	if os.path.isdir(out):
		shutil.rmtree(out)
	os.makedirs(out)
	for rid, body in recipes.items():
		with open(os.path.join(out, rid + ".json"), "w", encoding="utf-8") as f:
			json.dump(body, f, indent=2)
			f.write("\n")
	print(f"wrote {len(recipes)} recipe(s) to {out}")


if __name__ == "__main__":
	main()
