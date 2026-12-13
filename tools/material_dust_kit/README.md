# Material dust kit (Minecraft 26.1.2)

Makes dust item textures for any material from one template, Neo Vitae's copper dust, and writes them as a resource
pack. Every dust has the same pile shape and shading; only the colours change.

## In this repo

Lives in `tools/material_dust_kit/` (prebuilt pack: `dist/material_dusts.zip`, 51 materials; regenerate it any time,
it takes about a second). Needs `pip install --break-system-packages pillow numpy`.

For the port's own items, write the texture straight into the mod with a `create:` target, e.g. in `materials.json`
`"zinc": {..., "targets": ["create:item/zinc_dust"], "generic": false}`, then
`python3 tools/material_dust_kit/dustgen.py tools/material_dust_kit/materials.json /tmp/dusts --only zinc --clean` and
copy `/tmp/dusts/assets/create/...` into `src/main/resources/assets/create/` (or `modkit install /tmp/dusts`).
The item still needs its model, item definition and lang key (`modkit check` lists what is missing).
Create itself has few dusts (it uses crushed ores); this is for port additions and for other mods' dusts.

## What's in the zip

| File | What it is |
|---|---|
| `material_dusts.zip` | Ready-made resource pack: 51 materials |
| `material_dusts_preview.png` | Preview of every dust in the pack (8x scale) |
| `dustgen.py` | The generator |
| `materials.json` | Colours and target textures for every material (edit this to add or change dusts) |
| `template/copper_dust.png` | The template |
| `CREDITS.txt` | Template credit (copied into every pack) |

## Requirements

Python 3.9+ with Pillow and NumPy:

```
pip install pillow numpy
```

## Running it

```
python3 dustgen.py materials.json out/material_dusts --zip --sheet --clean
```

- `out/material_dusts/` = the pack folder; `--zip` also writes `out/material_dusts.zip`; `--sheet` writes
  `out/material_dusts_preview.png`; `--clean` empties the folder first.
- `--only iron,tin,bronze` = just those materials.
- `--namespace mypack` = namespace for the generic textures (default `material_dusts`).
- `--template other.png` = a different 16x16 template. It must have two hue groups (body shades plus accent speckles).

Drop the zip into `resourcepacks/` and enable it, or merge its `assets/` into your own pack.

## How the textures reach your items

A resource pack replaces a texture by its path. Each material is written to:

1. **A generic texture**: `assets/material_dusts/textures/item/<material>_dust.png`. Point your own items' models at
   `material_dusts:item/<material>_dust`, or turn this off per material with `"generic": false`.
2. **Every texture listed in its `"targets"`**: these replace other mods' dust textures directly. A target is a texture id
   (`namespace:path` under `textures/`, no `.png`), e.g. `enderio:item/powdered_iron` writes
   `assets/enderio/textures/item/powdered_iron.png`.

The shipped targets (Neo Vitae, Ender IO and Create texture paths) are from their 1.21.1 releases; if a mod renames
its textures in its 26.1.2 port, change the target. To find a mod's texture paths, list its jar:

```
unzip -Z1 somemod.jar | grep -E 'textures/item/.*(dust|powder)'
```

and add each path (without `assets/<ns>/textures/` and `.png`, as `ns:path`) to the material's `targets`.
Textures for mods that aren't installed are simply ignored by the game.

## Adding a material

Add an entry to `"materials"` in `materials.json`. Give colours one of two ways.

**By hand** (body ramp dark -> light, 4-7 colours; optional speckle colours):

```json
"mithril": {
  "ramp":   ["#1a3a4a", "#2a5a70", "#3e7e98", "#5aa4bc", "#88cade", "#c4eef8"],
  "accent": ["#3a3a5a", "#565680", "#7a7aa8"],
  "targets": ["somemod:item/mithril_dust"]
}
```

**From a texture** of the material (its ingot, gem, raw ore...); the colours are read from it and split into body and
speckles by hue. The path is relative to `materials.json`:

```json
"mithril": { "source": "sources/mithril_ingot.png", "trim": 0.2 }
```

Options (both ways):

| Key | Effect |
|---|---|
| `accent` | Speckle colours. Leave out to derive them from the body with a small hue shift |
| `accent_shift` | Hue shift for derived speckles (default 0.08; 0 = same hue, darker) |
| `mono` | `true` = speckles are a darker shade of the body's own colour (good for one-colour dusts: coal, salt, sulfur, gems) |
| `contrast` | < 1 squeezes both ramps toward the middle (calmer); default 1 |
| `trim` | `source` only: drop this darkest share of the source's colours (outline pixels), e.g. 0.25 |
| `generic` | `false` = don't write the generic `material_dusts:item/<name>_dust` texture |
| `targets` | Extra texture ids to write the same image to |

Re-run with `--sheet` and check the preview; adjust the ramp or speckles and run again.

## Pack format

`pack.mcmeta` declares `min_format` 84 / `max_format` 99 (26.1 uses resource pack format 84). Change them in the
`"pack"` block of `materials.json` if your version needs others.
