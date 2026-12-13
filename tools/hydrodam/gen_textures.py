#!/usr/bin/env python3
"""Hydro dam / housing textures, clean "Create" look (dark painted steel, brass, copper, iron railings).

Usage: python3 tools/hydrodam/gen_textures.py RUST_AND_REBAR_CHECKOUT [--seams]

Sources: Kragnoth's Rust and Rebar (github.com/kragnoth/rust-and-rebar, assets/rustandrebar/textures/block):
rusted_grate_fresh (mesh mapped onto a dark steel ramp) and the 32 px panel grid of riveted_rusted_plating, redrawn
clean (procedural paint, seams, rivets: no rust). 128 px results are tiled sheets (TiledBlockStateModel spreads them
over 8x8 blocks).
The small parts (railing iron, copper pipe, gauge dial, top display) are drawn here. --seams adds faint panel joints
every 16 px to the existing dam concrete sheet (hydro_dam_side.png), once.
"""
import os
import sys

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets',
                   'create', 'textures', 'block')

# dark steel ramp (shadow -> highlight), slightly warm like Create's industrial iron
STEEL = [(26, 26, 28), (40, 40, 42), (54, 53, 53), (66, 64, 62), (82, 79, 75), (104, 100, 94)]


def ramp(colors, t):
    t = max(0.0, min(1.0, t)) * (len(colors) - 1)
    i = min(int(t), len(colors) - 2)
    f = t - i
    a, b = colors[i], colors[i + 1]
    return tuple(round(a[k] + (b[k] - a[k]) * f) for k in range(3))


def lum(p):
    return 0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2]










def plating(panel=32, offset=0, rivets=True, seed=1):
    """Clean painted steel sheet, procedural: flat paint with faint noise, panel seams on Rust and Rebar's 32 px grid
    (dark groove + light bevel below / right), rivet rows along the seams."""
    import random
    rnd = random.Random(seed)
    w = h = 128
    paint = (60, 59, 58)
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            n = rnd.randint(-3, 3)
            px[x, y] = (paint[0] + n, paint[1] + n, paint[2] + n, 255)
    def shade(x, y, k):
        r, g, b, a = px[x % w, y % h]
        px[x % w, y % h] = (max(0, min(255, int(r * k))), max(0, min(255, int(g * k))), max(0, min(255, int(b * k))), a)
    for i in range(0, w, panel):
        for t in range(w):
            # horizontal seams (rows staggered by half a panel every other row, like riveted plating)
            shade(t, i + offset, 0.55)
            shade(t, i + offset + 1, 1.25)
            # vertical seams, staggered per row of panels
            stagger = (panel // 2) if ((t - offset) // panel) % 2 else 0
            shade(i + stagger, t, 0.55)
            shade(i + stagger + 1, t, 1.25)
    if rivets:
        for i in range(0, w, panel):
            for t in range(2, w, 4):
                for (rx, ry) in ((t, i + offset + 3), (t, i + offset - 2)):
                    shade(rx, ry, 1.45)
                    shade(rx + 1, ry + 1, 0.6)
    return img


def grate(src):
    img = Image.open(src).convert('RGBA')
    w, h = img.size
    p = img.load()
    out = Image.new('RGBA', (w, h))
    o = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = p[x, y]
            o[x, y] = (ramp(STEEL[2:], (lum((r, g, b)) - 150) / 75) if a >= 128 else (22, 22, 24)) + (255,)
    return out


def rail():
    """16 px iron: horizontal bands (reads as a round bar whichever way the face is mapped)."""
    band = [(30, 30, 32), (44, 44, 46), (62, 62, 64), (84, 84, 86), (100, 100, 102), (84, 84, 86), (62, 62, 64),
            (44, 44, 46)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), band[y % 8] + (255,))
    return img


def pipe():
    """16 px copper pipe, Create's copper casing colours, banded with a highlight."""
    band = [(110, 56, 40), (154, 80, 56), (178, 98, 71), (214, 123, 91), (227, 130, 108), (178, 98, 71),
            (154, 80, 56), (124, 64, 46)]
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = band[(x * 8) // 16]
            if y in (0, 15):  # joint rings
                c = tuple(int(v * 0.8) for v in c)
            img.putpixel((x, y), c + (255,))
    return img


def gauge():
    """Dial behind glass: cream face, ticks, red needle, dark rim (the brass frame is model geometry)."""
    import math
    img = Image.new('RGBA', (16, 16), (24, 26, 28, 255))
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= 6.4:
                img.putpixel((x, y), (226, 214, 180, 255) if d <= 5.6 else (60, 58, 54, 255))
    for k in range(7):  # ticks over 225 degrees
        a = math.radians(-202.5 + k * 37.5)
        x, y = round(cx + 4.6 * math.cos(a)), round(cy + 4.6 * math.sin(a))
        img.putpixel((x, y), (40, 36, 30, 255))
    for x, y in ((8, 7), (9, 6), (9, 5), (10, 4)):  # needle, pointing up-right
        img.putpixel((x, y), (180, 30, 24, 255))
    for x, y in ((7, 7), (7, 8), (8, 8)):  # hub
        img.putpixel((x, y), (40, 36, 30, 255))
    # glass glint
    for x, y in ((4, 3), (5, 3), (3, 4)):
        img.putpixel((x, y), (248, 244, 230, 255))
    return img


def display():
    """Small read-out on the top: pale screen with level bars."""
    img = Image.new('RGBA', (16, 16), (210, 214, 196, 255))
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                img.putpixel((x, y), (60, 62, 58, 255))
    for i, hgt in enumerate((4, 7, 5, 9, 6, 8)):
        x = 3 + i * 2
        for y in range(12 - hgt, 12):
            img.putpixel((x, y), (46, 92, 70, 255))
    return img


def seams(path):
    img = Image.open(path).convert('RGBA')
    w, h = img.size
    p = img.load()
    for y in range(h):
        for x in range(w):
            if x % 16 == 0 or y % 16 == 0:
                r, g, b, a = p[x, y]
                p[x, y] = (int(r * 0.82), int(g * 0.82), int(b * 0.82), a)
    img.save(path)


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    rr = os.path.join(sys.argv[1], 'src', 'main', 'resources', 'assets', 'rustandrebar', 'textures', 'block')
    side = plating()
    top = plating(panel=64, rivets=False, seed=2)
    out = {
        'hydro_dam_housing_side': side,
        'hydro_dam_housing_top': top,
        'hydro_dam_housing_item_side': side.crop((0, 0, 16, 16)),
        'hydro_dam_housing_item_top': top.crop((0, 0, 16, 16)),
        'hydro_dam_deck': grate(os.path.join(rr, 'rusted_grate_fresh.png')),
        'hydro_dam_rail': rail(),
        'hydro_dam_housing_pipe': pipe(),
        'hydro_dam_housing_gauge': gauge(),
        'hydro_dam_housing_display': display(),
    }
    for name, img in out.items():
        img.save(os.path.join(OUT, name + '.png'))
        print('wrote', name, img.size)
    if '--seams' in sys.argv:
        seams(os.path.join(OUT, 'hydro_dam_side.png'))
        print('seams added to hydro_dam_side')


if __name__ == '__main__':
    main()
