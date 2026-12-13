#!/usr/bin/env python3
"""Block and item models of the hydro dam and its housing (clean "Create" look). Writes
assets/create/models/block/hydro_dam/*.json, hydro_dam_housing/*.json and models/item/hydro_dam(_housing).json.

Usage: python3 tools/hydrodam/gen_models.py

Model space faces NORTH = downstream (-z). D0 = upstream cell (south), D1 = downstream cell (north), H0..H2 bottom to
top; the blockstates turn the models with y. HydroDamProfile.java holds the matching collision shapes: keep in sync.

Dam: D1 (downstream) crest set back SET px with a sloped face below it (one element turned about x, SLOPE degrees,
filled behind by hidden 2 px steps), an arched outlet in D1H0, the intake recess in D0H2, a grated deck at y 14 with
concrete curbs and iron railings on both edges. Housing: the existing riveted body and shaft groove, plus brass
corner strips and top frame, a gauge on the downstream face, a read-out on the top and a copper pipe.
Concrete / plating are 128 px tiled sheets (UVs are recomputed per block in game); small parts use 16 px textures
with explicit UVs.
"""
import json
import math
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets',
                    'create', 'models')

SET = 6.0  # crest setback on the downstream face, px
DECK = 14.0
SLOPE = math.degrees(math.atan(SET / 16))  # 20.556: the slope's top meets the crest face exactly
RAIL = [  # railing on a curb centred at z = c: post, lower rail, top rail (y above the curb top at 16)
    ('post', 7, 16, -1, 9, 30, 1),
    ('rail', 0, 21, -0.5, 16, 22.5, 0.5),
    ('rail', 0, 27.5, -0.5, 16, 29, 0.5),
]


def el(frm, to, faces, rotation=None):
    """faces: {dir: '#tex'} or {dir: ('#tex', [u1, v1, u2, v2])}."""
    out = {'from': [round(v, 4) for v in frm], 'to': [round(v, 4) for v in to], 'faces': {}}
    for d, f in faces.items():
        if f is None:
            continue
        if isinstance(f, tuple):
            out['faces'][d] = {'texture': f[0], 'uv': f[1]}
        else:
            out['faces'][d] = {'texture': f}
    if rotation:
        out['rotation'] = rotation
    return out


def concrete(frm, to, skip=(), **over):
    f = {'north': '#side', 'south': '#side', 'east': '#end', 'west': '#end', 'up': '#top', 'down': '#top'}
    f.update(over)
    for s in skip:
        f[s] = None
    return el(frm, to, f)


def small(tex, frm, to, skip=(), uv=(0, 0, 16, 16)):
    """Element in a 16 px texture: every face gets an explicit in-range UV (coords may leave the block)."""
    faces = {d: (tex, list(uv)) for d in ('north', 'south', 'east', 'west', 'up', 'down') if d not in skip}
    return el(frm, to, faces)


def railing(c):
    out = []
    for kind, x1, y1, dz1, x2, y2, dz2 in RAIL:
        uv = (0, 0, 16, 8) if kind == 'rail' else (4, 0, 12, 16)
        out.append(small('#rail', (x1, y1, c + dz1), (x2, y2, c + dz2), uv=uv))
    return out


# ------------------------------------------------------------------ dam
def dam_cells():
    cells = {}
    full = [concrete((0, 0, 0), (16, 16, 16))]
    cells['d0h0'] = full
    cells['d0h1'] = full
    # D0H2: intake recess on the upstream (south) face, grated deck, curb + railing on the upstream edge
    cells['d0h2'] = [
        concrete((0, 0, 0), (16, DECK, 12), south='#back', up='#deck', skip=('north',)),
        concrete((0, 0, 12), (2, DECK, 16), east='#rside', up='#deck'),
        concrete((14, 0, 12), (16, DECK, 16), west='#rside', up='#deck'),
        concrete((2, 0, 12), (14, 2, 16), up='#rside'),
        concrete((2, 12, 12), (14, DECK, 16), down='#rside', up='#deck'),
        concrete((0, DECK, 13), (16, 16, 16)),
    ] + railing(14.5)
    # D1H2: crest set back SET px, deck, curb + railing on the downstream edge
    cells['d1h2'] = [
        concrete((0, 0, SET), (16, DECK, 16), up='#deck', skip=('south', 'down')),
        concrete((0, DECK, SET), (16, 16, SET + 2)),
    ] + railing(SET + 1)
    # D1H1: sloped face from z 0 (bottom) to z SET (top), hidden steps behind it, solid core behind the crest line
    length = 16 / math.cos(math.radians(SLOPE))
    h1 = [concrete((0, 0, SET), (16, 16, 16), skip=('north', 'south', 'up', 'down'))]
    for yb in range(2, 17, 2):
        h1.append(concrete((0, yb - 2, SET * yb / 16), (16, yb, SET), skip=('north', 'south', 'up', 'down')))
    h1.append(el((0, 0, 0), (16, length, 1),
                 {'north': '#side', 'east': '#end', 'west': '#end', 'up': '#top'},
                 rotation={'origin': [8, 0, 0], 'axis': 'x', 'angle': round(SLOPE, 3)}))
    cells['d1h1'] = h1
    # D1H0: arched outlet on the downstream (north) face, recess 5 px deep
    cells['d1h0'] = [
        concrete((0, 0, 5), (16, 16, 16), north='#back', skip=('south', 'up')),
        concrete((0, 0, 0), (2, 16, 5), east='#rside', skip=('up', 'south')),
        concrete((14, 0, 0), (16, 16, 5), west='#rside', skip=('up', 'south')),
        concrete((2, 0, 0), (14, 1, 5), up='#rside', skip=('south', 'east', 'west')),
        concrete((2, 11, 0), (14, 16, 5), down='#rside', skip=('up', 'south', 'east', 'west')),
        concrete((2, 9, 0), (3, 11, 5), down='#rside', east='#rside', skip=('south', 'up', 'west')),
        concrete((13, 9, 0), (14, 11, 5), down='#rside', west='#rside', skip=('south', 'up', 'east')),
        concrete((3, 10, 0), (5, 11, 5), down='#rside', east='#rside', skip=('south', 'up', 'west')),
        concrete((11, 10, 0), (13, 11, 5), down='#rside', west='#rside', skip=('south', 'up', 'east')),
    ]
    return cells


DAM_TEX = {
    'particle': 'create:block/hydro_dam_top',
    'top': 'create:block/hydro_dam_top',
    'side': 'create:block/hydro_dam_side',
    'end': 'create:block/hydro_dam_side',
    'back': 'create:block/hydro_dam_recess_back',
    'rside': 'create:block/hydro_dam_recess_side',
    'deck': 'create:block/hydro_dam_deck',
    'rail': 'create:block/hydro_dam_rail',
}


# ------------------------------------------------------------------ housing
def brass(frm, to, skip=()):
    return small('#trim', frm, to, skip=skip)


def housing_cells():
    body = [concrete((0, 0, 0), (16, 16, 16), down='#side')]
    cells = {
        # upstream bottom: the shaft groove (unchanged)
        'd0h0': [
            el((0, 0, 0), (16, 16, 6), {'north': '#side', 'east': '#end', 'west': '#end', 'up': '#top', 'down': '#side',
                                        'south': '#gside'}),
            el((0, 0, 6), (16, 6, 10), {'east': '#end', 'west': '#end', 'down': '#side', 'south': '#gback',
                                        'up': '#gside'}),
            el((0, 10, 6), (16, 16, 10), {'east': '#end', 'west': '#end', 'up': '#top', 'south': '#gback',
                                          'down': '#gside'}),
            el((0, 0, 10), (16, 5, 16), {'north': '#side', 'south': '#side', 'east': '#end', 'west': '#end',
                                         'up': '#gside', 'down': '#side'}),
            el((0, 11, 10), (16, 16, 16), {'north': '#side', 'south': '#side', 'east': '#end', 'west': '#end',
                                           'up': '#top', 'down': '#gside'}),
        ],
        'd0h1': list(body), 'd0h2': list(body), 'd1h0': list(body), 'd1h1': list(body), 'd1h2': list(body),
    }
    # brass corner strips on the downstream (d1, z 0) and upstream (d0, z 16) faces, all three rows
    for h in range(3):
        cells[f'd1h{h}'] += [brass((0, 0, -0.5), (1.5, 16, 0), skip=('south',)),
                             brass((14.5, 0, -0.5), (16, 16, 0), skip=('south',))]
        if h > 0:  # the groove cell's upstream face stays clear
            cells[f'd0h{h}'] += [brass((0, 0, 16), (1.5, 16, 16.5), skip=('north',)),
                                 brass((14.5, 0, 16), (16, 16, 16.5), skip=('north',))]
    # top frame: front / back bands and a rim around the top
    cells['d1h2'] += [brass((0, 13, -0.5), (16, 16.5, 0), skip=('south',)),
                      brass((0, 16, 0), (16, 16.5, 1.5), skip=('down',)),
                      brass((0, 16, 1.5), (1.5, 16.5, 16), skip=('down',)),
                      brass((14.5, 16, 1.5), (16, 16.5, 16), skip=('down',))]
    cells['d0h2'] += [brass((0, 13, 16), (16, 16.5, 16.5), skip=('north',)),
                      brass((0, 16, 14.5), (16, 16.5, 16), skip=('down',)),
                      brass((0, 16, 0), (1.5, 16.5, 14.5), skip=('down',)),
                      brass((14.5, 16, 0), (16, 16.5, 14.5), skip=('down',))]
    # read-out on the top of the downstream cell
    cells['d1h2'] += [brass((5, 16, 5), (11, 17, 11), skip=('down', 'up')),
                      el((5.5, 17, 5.5), (10.5, 17, 10.5), {'up': ('#display', [0, 0, 16, 16])})]
    # gauge on the downstream face of the middle cell: brass frame, dial set into it
    cells['d1h1'] += [
        brass((2, 12, -1), (10, 13, 0), skip=('south',)),
        brass((2, 4, -1), (10, 5, 0), skip=('south',)),
        brass((2, 5, -1), (3, 12, 0), skip=('south',)),
        brass((9, 5, -1), (10, 12, 0), skip=('south',)),
        el((3, 5, -0.5), (9, 12, -0.5), {'north': ('#gauge', [0, 0, 16, 16])}),
    ]
    # copper pipe down the downstream face: out of the middle cell, down, into the bottom cell
    cells['d1h1'] += [small('#pipe', (11, 0, -3), (14, 4, 0), skip=('south', 'down')),
                      small('#pipe', (10.5, 3, -3.5), (14.5, 4, 0), skip=('south',), uv=(0, 0, 16, 2))]
    cells['d1h0'] += [small('#pipe', (11, 2, -3), (14, 16, 0), skip=('south', 'up')),
                      small('#pipe', (10.5, 2, -3.5), (14.5, 3, 0), skip=('south',), uv=(0, 0, 16, 2))]
    return cells


HOUSING_TEX = {
    'particle': 'create:block/hydro_dam_housing_top',
    'top': 'create:block/hydro_dam_housing_top',
    'side': 'create:block/hydro_dam_housing_side',
    'end': 'create:block/hydro_dam_housing_side',
    'gback': 'create:block/hydro_dam_housing_groove_back',
    'gside': 'create:block/hydro_dam_housing_groove_side',
    'trim': 'create:block/brass_block',
    'gauge': 'create:block/hydro_dam_housing_gauge',
    'display': 'create:block/hydro_dam_housing_display',
    'pipe': 'create:block/hydro_dam_housing_pipe',
}


# ------------------------------------------------------------------ write
def shift(e, dz, dy):
    e = json.loads(json.dumps(e))
    e['from'][1] += dy
    e['to'][1] += dy
    e['from'][2] += dz
    e['to'][2] += dz
    if 'rotation' in e:
        e['rotation']['origin'][1] += dy
        e['rotation']['origin'][2] += dz
    return e


def in_range(e):
    lo = min(e['from'] + e['to'])
    hi = max(e['from'] + e['to'])
    return lo >= -16 and hi <= 32


def item(cells):
    """The whole segment in one item model: D1 at z -8..8, D0 at z 8..24, rows at y -16 / 0 / 16. Parts that would
    leave the -16..32 model box (the railings) are left out."""
    out = []
    for name, els in cells.items():
        d, h = int(name[1]), int(name[3])
        for e in els:
            s = shift(e, 8 if d == 0 else -8, -16 + 16 * h)
            if in_range(s):
                out.append(s)
    return out


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def main():
    for folder, cells, tex, item_tex in (
            ('hydro_dam', dam_cells(), DAM_TEX,
             {'particle': 'create:block/hydro_dam_item_top', 'top': 'create:block/hydro_dam_item_top',
              'side': 'create:block/hydro_dam_item_side', 'end': 'create:block/hydro_dam_item_side'}),
            ('hydro_dam_housing', housing_cells(), HOUSING_TEX,
             {'particle': 'create:block/hydro_dam_housing_item_top', 'top': 'create:block/hydro_dam_housing_item_top',
              'side': 'create:block/hydro_dam_housing_item_side', 'end': 'create:block/hydro_dam_housing_item_side'})):
        for name, els in cells.items():
            write(os.path.join(ROOT, 'block', folder, name + '.json'),
                  {'parent': 'minecraft:block/block', 'textures': tex, 'elements': els})
        ip = os.path.join(ROOT, 'item', folder + '.json')
        old = json.load(open(ip)) if os.path.exists(ip) else {}
        t = dict(tex)
        t.update(item_tex)
        write(ip, {'parent': 'minecraft:block/block', 'textures': t, 'elements': item(cells),
                   'display': old.get('display', {})})
        print('wrote', folder, len(cells), 'cells + item')


if __name__ == '__main__':
    main()
