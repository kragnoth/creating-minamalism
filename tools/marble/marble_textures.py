"""Marble textures in Create's palette-stone style.

Create's palette stones come as one 16 px set per stone (base, cut, polished, brick, small brick, slab, layered,
pillar, cap) plus connected-texture sheets. Marble reuses limestone's *structure* (grout lines, bevels, the
connected-texture sheet layouts: Create's own pixel work) and swaps its colours for a cool white-grey ramp. On top:

  * grey veins (1 px core + soft halo, with branches) on the faces of base / cut / polished / bricks / slab. The vein
    field is periodic, so a tile repeats without a seam.
  * a diagonal sheen on polished / slab.
  * four natural base variants (marble_0..3), picked per block like Create's asurine / crimsite / ochrum / veridium.

Layered / pillar / cap and their connected sheets are recoloured only (no veins): a connected sheet puts pieces of
the same tile next to each other, and a vein would break at every join.

Needs numpy + Pillow. Reads limestone from the repo's texture folder, writes marble next to it.
"""
import os
import numpy as np
from PIL import Image

# dark (grout) -> light (face); cool, slightly blue white
RAMP = np.array([
    (112, 118, 131), (132, 138, 150), (152, 158, 170), (172, 178, 189), (190, 195, 205), (205, 210, 218),
    (218, 222, 228), (229, 232, 236), (238, 240, 243), (246, 247, 249), (252, 252, 253),
], dtype=np.uint8)
TOP = len(RAMP) - 1
FACE = 5.6          # ramp index at or above which a pixel counts as a face (veins only go on faces)
N = 16


def lum(rgb):
    return 0.299 * rgb[..., 0] + 0.587 * rgb[..., 1] + 0.114 * rgb[..., 2]


# --- periodic noise / veins -------------------------------------------------------------------------------------------
def cloud(rng, amp):
    """Smooth periodic noise in [-amp, amp] (bilinear value noise on a 4x4 lattice, wraps at 16)."""
    g = rng.uniform(-1, 1, (4, 4))
    out = np.zeros((N, N))
    for y in range(N):
        for x in range(N):
            fx, fy = x / 4, y / 4
            x0, y0 = int(fx) % 4, int(fy) % 4
            x1, y1 = (x0 + 1) % 4, (y0 + 1) % 4
            tx, ty = fx - int(fx), fy - int(fy)
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            out[y, x] = (g[y0, x0] * (1 - tx) + g[y0, x1] * tx) * (1 - ty) + (g[y1, x0] * (1 - tx) + g[y1, x1] * tx) * ty
    return out * amp


def vein_line(rng, slope, jitter, thin=False):
    """Pixels of one wandering line crossing the tile (periodic: slope is -1, 0 or 1, the jitter is a sum of sines)."""
    ph = rng.uniform(0, 2 * np.pi, 2)
    k = rng.integers(1, 3, 2)
    y0 = rng.integers(0, N)
    pts = []
    prev = None
    for x in range(N + 1):
        y = y0 + slope * x + jitter * (np.sin(2 * np.pi * k[0] * x / N + ph[0]) + 0.5 * np.sin(2 * np.pi * k[1] * x / N + ph[1]))
        y = int(round(y))
        if prev is not None and abs(y - prev) > 1:        # fill gaps so the line stays connected
            step = 1 if y > prev else -1
            for yy in range(prev + step, y, step):
                pts.append((x, yy))
        pts.append((x, y))
        prev = y
    return pts


def make_veins(seed):
    """-> (core, halo, hair) boolean 16x16 masks, indexed [y, x]."""
    rng = np.random.default_rng(seed)
    core = np.zeros((N, N), bool)
    halo = np.zeros((N, N), bool)
    hair = np.zeros((N, N), bool)
    transpose = rng.random() < 0.5
    slope = int(rng.choice([-1, 0, 0, 1]))
    main = vein_line(rng, slope, rng.uniform(1.0, 2.2))
    for x, y in main:
        core[y % N, x % N] = True
    # branches: short diagonal offshoots from random points of the main vein
    for _ in range(int(rng.integers(1, 3))):
        bx, by = main[int(rng.integers(0, len(main)))]
        dy = int(rng.choice([-1, 1]))
        for i in range(1, int(rng.integers(3, 6))):
            if rng.random() < 0.8:
                core[(by + dy * i) % N, (bx + i) % N] = True
    # a second, hairline vein
    for x, y in vein_line(rng, int(rng.choice([-1, 0, 1])), rng.uniform(0.6, 1.6)):
        hair[y % N, x % N] = True
    hair &= ~core
    # halo: vertical neighbours of the core, about half of them
    for y in range(N):
        for x in range(N):
            if core[y, x]:
                for dy in (-1, 1):
                    if rng.random() < 0.55:
                        halo[(y + dy) % N, x] = True
    halo &= ~core
    if transpose:
        core, halo, hair = core.T.copy(), halo.T.copy(), hair.T.copy()
    return core, halo, hair


def apply_veins(idx, seed, strength=1.0):
    core, halo, hair = make_veins(seed)
    out = idx.copy()
    face = idx >= FACE
    out[halo & face] -= 1.7 * strength
    out[hair & face] -= 2.1 * strength
    out[core & face] -= 4.2 * strength
    return out


def sheen(idx):
    out = idx.copy()
    for y in range(N):
        for x in range(N):
            d = (x + y) % N
            if d in (5, 6) and idx[y, x] >= FACE:
                out[y, x] += 1.3
            elif d == 7 and idx[y, x] >= FACE:
                out[y, x] += 0.6
    return out


# --- recolouring ------------------------------------------------------------------------------------------------------
class Mapper:
    """Maps limestone luminance onto ramp indices, using the range of the whole limestone set."""
    def __init__(self, paths):
        ls = []
        for p in paths:
            im = np.array(Image.open(p).convert("RGBA"))
            ls.append(lum(im[..., :3].astype(float))[im[..., 3] > 0].ravel())
        ls = np.concatenate(ls)
        self.lo, self.hi = np.percentile(ls, 0.5), np.percentile(ls, 99.5)

    def index(self, rgb):
        t = np.clip((lum(rgb.astype(float)) - self.lo) / (self.hi - self.lo), 0, 1)
        return 0.4 + t * 8.4          # 0.4 .. 8.8 (faces sit at 7-8.5, grout at 1-3)


def to_rgb(idx):
    return RAMP[np.clip(np.rint(idx), 0, TOP).astype(int)]


def build(src_root, dst_root, out=print):
    T = os.path.join(src_root)
    names = {
        "cut": "cut/limestone_cut.png", "polished": "polished/limestone_cut_polished.png",
        "slab": "slab/limestone_cut_slab.png", "brick": "brick/limestone_cut_brick.png",
        "small_brick": "small_brick/limestone_cut_small_brick.png", "layered": "layered/limestone_cut_layered.png",
        "layered_c": "layered/limestone_cut_layered_connected.png", "pillar": "pillar/limestone_cut_pillar.png",
        "pillar_c": "pillar/limestone_cut_pillar_connected.png", "cap": "cap/limestone_cut_cap.png",
        "cap_c": "cap/limestone_cut_cap_connected.png",
    }
    paths = [os.path.join(T, p) for p in names.values()]
    mp = Mapper(paths)

    def load(key):
        im = np.array(Image.open(os.path.join(T, names[key])).convert("RGBA"))
        return im[..., :3], im[..., 3]

    def save(idx_or_rgb, alpha, rel, is_idx=True):
        rgb = to_rgb(idx_or_rgb) if is_idx else idx_or_rgb
        a = np.dstack([rgb, alpha]) if alpha is not None else rgb
        path = os.path.join(dst_root, rel)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        Image.fromarray(a.astype(np.uint8), "RGBA" if alpha is not None else "RGB").save(path, optimize=True)
        out("wrote", rel)

    rng = np.random.default_rng(7)

    # structured faces: limestone relief + a little cloud + veins (+ sheen on polished)
    plan = [("cut", "cut/marble_cut.png", 11, False), ("polished", "polished/marble_cut_polished.png", 12, True),
            ("slab", "slab/marble_cut_slab.png", 12, True), ("brick", "brick/marble_cut_brick.png", 13, False),
            ("small_brick", "small_brick/marble_cut_small_brick.png", 14, False)]
    for key, rel, seed, shiny in plan:
        rgb, a = load(key)
        idx = mp.index(rgb) + cloud(np.random.default_rng(seed + 100), 0.55)
        idx = apply_veins(idx, seed, 0.9)
        if shiny:
            idx = sheen(idx)
        save(idx, None, rel)

    # recolour only (they join into connected sheets)
    for key, rel in [("layered", "layered/marble_cut_layered.png"), ("layered_c", "layered/marble_cut_layered_connected.png"),
                     ("pillar", "pillar/marble_cut_pillar.png"), ("pillar_c", "pillar/marble_cut_pillar_connected.png"),
                     ("cap", "cap/marble_cut_cap.png"), ("cap_c", "cap/marble_cut_cap_connected.png")]:
        rgb, a = load(key)
        idx = mp.index(rgb)
        rgbo = to_rgb(idx)
        rgbo[a == 0] = 0
        save(rgbo, a if key == "cap_c" else None, rel, is_idx=False)

    # four natural base variants: soft clouds + each its own veins
    for i in range(4):
        r = np.random.default_rng(40 + i)
        idx = 7.5 + cloud(np.random.default_rng(50 + i), 1.35) + cloud(np.random.default_rng(60 + i), 0.7) + r.uniform(-0.45, 0.45, (N, N))
        idx = np.minimum(idx, 9.2)
        idx = apply_veins(idx, 20 + i, 1.15)
        save(idx, None, f"natural/marble_{i}.png")


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    root = os.path.normpath(os.path.join(here, "../../src/main/resources/assets/create/textures/block/palettes/stone_types"))
    build(root, root)
