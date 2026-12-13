#!/usr/bin/env python3
"""Rough offline preview of the hydro dam + housing block models (no game needed): a row of dam segments with a
housing beside it, seen from downstream, drawn texel by texel with Minecraft-like face shading. Tiled 128 px sheets
are mapped by world position like TiledBlockStateModel. It is a geometry / texture check, not a faithful renderer
(no AO, no lighting, painter's sort per texel).

Usage: python3 tools/hydrodam/preview.py OUT.png [--segments 4] [--yaw 35] [--pitch 28] [--scale 18] [--item]
"""
import argparse
import json
import math
import os

from PIL import Image, ImageDraw

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets')
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}
_tex = {}


def texture(ref):
    ns, _, path = ref.partition(':')
    if ref not in _tex:
        _tex[ref] = Image.open(os.path.join(RES, ns, 'textures', path + '.png')).convert('RGBA')
    return _tex[ref]


def resolve(tex, key):
    while key.startswith('#'):
        key = tex[key[1:]]
    return key


def rot(p, r):
    if not r:
        return p
    o = r['origin']
    a = math.radians(r['angle'])
    c, s = math.cos(a), math.sin(a)
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    if r['axis'] == 'x':
        y, z = y * c - z * s, y * s + z * c
    elif r['axis'] == 'y':
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


def face_corners(f, t, d):
    """corners in (u, v) order: (0,0) top-left, (1,0) top-right, (1,1) bottom-right, (0,1) bottom-left as seen."""
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {
        'north': [(x2, y2, z1), (x1, y2, z1), (x1, y1, z1), (x2, y1, z1)],
        'south': [(x1, y2, z2), (x2, y2, z2), (x2, y1, z2), (x1, y1, z2)],
        'west': [(x1, y2, z1), (x1, y2, z2), (x1, y1, z2), (x1, y1, z1)],
        'east': [(x2, y2, z2), (x2, y2, z1), (x2, y1, z1), (x2, y1, z2)],
        'up': [(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)],
        'down': [(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)],
    }[d]


def default_uv(f, t, d):
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {'north': (16 - x2, 16 - y2, 16 - x1, 16 - y1), 'south': (x1, 16 - y2, x2, 16 - y1),
            'west': (z1, 16 - y2, z2, 16 - y1), 'east': (16 - z2, 16 - y2, 16 - z1, 16 - y1),
            'up': (x1, z1, x2, z2), 'down': (x1, 16 - z2, x2, 16 - z1)}[d]


def quads(model, origin):
    tex = model['textures']
    out = []
    for e in model['elements']:
        f, t, r = e['from'], e['to'], e.get('rotation')
        for d, face in e['faces'].items():
            ref = resolve(tex, face['texture'])
            img = texture(ref)
            cs = [rot(p, r) for p in face_corners(f, t, d)]
            cs = [((origin[0] * 16 + p[0]) / 16, (origin[1] * 16 + p[1]) / 16, (origin[2] * 16 + p[2]) / 16)
                  for p in cs]
            uv = face.get('uv') or default_uv(f, t, d)
            w = max(1, round(max(dist(cs[0], cs[1]), 1e-3) * 16))
            h = max(1, round(max(dist(cs[1], cs[2]), 1e-3) * 16))
            out.append((cs, d, img, uv, w, h))
    return out


def dist(a, b):
    return math.sqrt(sum((a[i] - b[i]) ** 2 for i in range(3)))


def lerp(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def bil(cs, s, t):
    return lerp(lerp(cs[0], cs[1], s), lerp(cs[3], cs[2], s), t)


def sample(img, uv, d, p, s, t):
    W = img.size[0]
    if W > 16 and img.size[0] == img.size[1]:  # tiled sheet: by world position, as TiledBlockStateModel
        tiles = W // 16
        ax = {'north': 'z', 'south': 'z', 'east': 'x', 'west': 'x'}.get(d, 'y')
        u, v = (p[0], -p[1]) if ax == 'z' else (p[2], -p[1]) if ax == 'x' else (p[0], p[2])
        px = int((u % tiles) * 16) % W
        py = int((v % tiles) * 16) % W
        return img.getpixel((px, py))
    u = uv[0] + (uv[2] - uv[0]) * s
    v = uv[1] + (uv[3] - uv[1]) * t
    return img.getpixel((min(W - 1, max(0, int(u / 16 * W))), min(W - 1, max(0, int(v / 16 * W)))))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('out')
    ap.add_argument('--segments', type=int, default=4)
    ap.add_argument('--yaw', type=float, default=35)
    ap.add_argument('--pitch', type=float, default=28)
    ap.add_argument('--scale', type=float, default=18)
    a = ap.parse_args()
    mdir = os.path.join(RES, 'create', 'models', 'block')
    qs = []
    # dam segments along x, housing to the east; D1 (downstream) at z = -1, D0 at z = 0; facing north
    for i in range(a.segments + 1):
        folder = 'hydro_dam' if i < a.segments else 'hydro_dam_housing'
        for dd in range(2):
            for h in range(3):
                m = json.load(open(os.path.join(mdir, folder, f'd{dd}h{h}.json')))
                qs += quads(m, (i, h, -dd))
    yaw, pitch = math.radians(a.yaw), math.radians(a.pitch)
    # camera looks along +z (from downstream), turned by yaw, tilted down by pitch
    fwd = (math.sin(yaw) * math.cos(pitch), -math.sin(pitch), math.cos(yaw) * math.cos(pitch))
    right = (-math.cos(yaw), 0, math.sin(yaw))  # looking +z, east (+x) is on the left
    up = (right[1] * fwd[2] - right[2] * fwd[1], right[2] * fwd[0] - right[0] * fwd[2],
          right[0] * fwd[1] - right[1] * fwd[0])
    up = tuple(-c for c in up) if up[1] < 0 else up
    dot = lambda p, q: p[0] * q[0] + p[1] * q[1] + p[2] * q[2]
    polys = []
    for cs, d, img, uv, w, h in qs:
        n = cross(sub(cs[1], cs[0]), sub(cs[3], cs[0]))
        if dot(n, fwd) <= 0:  # corner order gives inward normals: <= 0 faces away
            continue
        shade = SHADE[d]
        for j in range(h):
            for i in range(w):
                s0, s1, t0, t1 = i / w, (i + 1) / w, j / h, (j + 1) / h
                pts = [bil(cs, s0, t0), bil(cs, s1, t0), bil(cs, s1, t1), bil(cs, s0, t1)]
                c = sample(img, uv, d, bil(cs, (s0 + s1) / 2, (t0 + t1) / 2), (s0 + s1) / 2, (t0 + t1) / 2)
                if c[3] < 128:
                    continue
                depth = sum(dot(p, fwd) for p in pts) / 4
                polys.append((depth, [(dot(p, right), -dot(p, up)) for p in pts],
                              tuple(int(c[k] * shade) for k in range(3))))
    xs = [x for _, pts, _ in polys for x, _ in pts]
    ys = [y for _, pts, _ in polys for _, y in pts]
    S = a.scale * 16
    W, H = int((max(xs) - min(xs)) * S) + 40, int((max(ys) - min(ys)) * S) + 40
    im = Image.new('RGB', (W, H), (120, 160, 200))
    dr = ImageDraw.Draw(im)
    for _, pts, c in sorted(polys, key=lambda q: -q[0]):
        dr.polygon([((x - min(xs)) * S + 20, (y - min(ys)) * S + 20) for x, y in pts], fill=c)
    im.save(a.out)
    print('wrote', a.out, im.size, len(polys), 'texels')


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


if __name__ == '__main__':
    main()
