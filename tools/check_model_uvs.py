"""Find block/item model faces whose UVs fall outside 0..16.

Minecraft 26.1 computes per-face transparency from the sprite and throws
"Cannot compute translucency out of bounds" for such faces, which makes the
whole model fail to bake (purple/black missing model). Older versions silently
sampled neighbouring atlas sprites instead.

Usage: python tools/check_model_uvs.py [resources_dir]
"""
import json
import pathlib
import sys

root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else "src/main/resources")
bad = 0
for path in sorted(root.rglob("models/**/*.json")):
    model = json.loads(path.read_text(encoding="utf-8"))
    for i, element in enumerate(model.get("elements", [])):
        for side, face in element.get("faces", {}).items():
            uv = face.get("uv")
            if uv and any(v < 0 or v > 16 for v in uv):
                bad += 1
                name = element.get("name", f"#{i}")
                print(f"{path.relative_to(root)}: element {name} face {side} uv {uv}")
print(f"{bad} out-of-range face(s)")
sys.exit(1 if bad else 0)
