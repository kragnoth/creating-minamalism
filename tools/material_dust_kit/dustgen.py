#!/usr/bin/env python3
"""dustgen - material dust textures from one template, as a resource pack.

The template (template/copper_dust.png, Neo Vitae's copper dust) has 12 shades in two hue groups: the dust's body
ramp and a second group of accent speckles. Every material gives its own colours for both groups; each template shade
is then filled by continuous interpolation along those colours (dark to light), so all 12 shades stay distinct and the
template's shape and shading carry over to every material.

A material's colours come from either:
  "ramp":   hex colours, dark -> light (the dust's body); optional "accent" list for the speckles
  "source": a PNG of the material (its ingot, gem, ore chunk...): the colours are read from it and split into body and
            accent by hue, exactly as for a hand-given ramp
With no accent, speckles are derived from the body (a small hue shift), or with "mono": true a darker shade of the
body's own colour. "trim" drops the darkest share of a source's colours (outline pixels), "contrast" < 1 squeezes both
ramps toward the middle.

  python3 dustgen.py materials.json out_dir [--namespace material_dusts] [--zip] [--only iron,gold] [--sheet]
"""
import argparse, colorsys, json, shutil, sys, zipfile
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent


def lum(c):
    return c[..., 0] * .299 + c[..., 1] * .587 + c[..., 2] * .114


def hue(c):
    r, g, b = (c / 255.0)
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    return h, s


def split(cols, counts=None):
    """two colour groups by hue (primary = bigger); returns (primary, accent or None), each sorted dark->light"""
    if counts is None:
        counts = np.ones(len(cols))
    if len(cols) < 2:
        return cols, None
    hs = np.array([hue(c) for c in cols]); sat = hs[:, 1]
    ang = hs[:, 0] * 2 * np.pi; pts = np.stack([np.cos(ang) * sat, np.sin(ang) * sat], 1)
    a, b = pts[np.argmin(pts[:, 0] + pts[:, 1])], pts[np.argmax(pts[:, 0] + pts[:, 1])]
    lab = np.zeros(len(cols), bool)
    for _ in range(10):
        lab = np.linalg.norm(pts - a, axis=1) > np.linalg.norm(pts - b, axis=1)
        if lab.all() or (~lab).all():
            break
        a, b = np.average(pts[~lab], 0, counts[~lab]), np.average(pts[lab], 0, counts[lab])
    if lab.all() or (~lab).all() or np.linalg.norm(a - b) < .12:
        return cols[np.argsort(lum(cols))], None
    g0, g1 = cols[~lab], cols[lab]; w0, w1 = counts[~lab].sum(), counts[lab].sum()
    if w1 > w0:
        g0, g1, w0, w1 = g1, g0, w1, w0
    if w1 / (w0 + w1) < .08:
        return cols[np.argsort(lum(cols))], None
    return g0[np.argsort(lum(g0))], g1[np.argsort(lum(g1))]


def ramp(src, q):
    """colour at quantile q (0 dark .. 1 light) by linear interpolation between the source's sorted colours"""
    x = np.linspace(0, 1, len(src))
    return np.array([np.interp(q, x, src[:, k]) for k in range(3)])


def accent_from(primary, shift=.08):
    out = []
    for c in primary:
        h, s, v = colorsys.rgb_to_hsv(*(c / 255.0)); h = (h + shift) % 1; s = min(1, s * 1.25 + .05); v = v * .85
        out.append(np.array(colorsys.hsv_to_rgb(h, s, v)) * 255)
    return np.array(out)


def hexes(lst):
    return np.array([[int(h.lstrip('#')[i:i + 2], 16) for i in (0, 2, 4)] for h in lst], float)


class Template:
    def __init__(self, path):
        self.img = np.array(Image.open(path).convert('RGBA'))
        self.top = self.img[..., 3] > 0
        cols, counts = np.unique(self.img[self.top][:, :3], axis=0, return_counts=True)
        self.prim, self.acc = split(cols.astype(float), counts.astype(float))
        if self.acc is None:
            sys.exit(f"template {path} has only one hue group; it needs body shades plus accent speckles")

    def paint(self, body, accent, contrast=1.0):
        out = self.img.copy()
        for grp, src in ((self.prim, body), (self.acc, accent)):
            for i, c in enumerate(grp):
                q = i / max(1, len(grp) - 1); q = .5 + (q - .5) * contrast
                sel = self.top & np.all(self.img[..., :3] == c.astype(np.uint8), axis=-1)
                out[sel, :3] = np.clip(np.round(ramp(src, q)), 0, 255).astype(np.uint8)
        return out


def colours_for(m, base_dir):
    """(body, accent) arrays, dark->light, for one material entry"""
    mono = m.get('mono', False)
    if 'source' in m:
        im = np.array(Image.open(base_dir / m['source']).convert('RGBA'))
        w = im.shape[1]; im = im[:w]  # animated strip: first frame
        cols, cnt = np.unique(im[im[..., 3] > 0][:, :3], axis=0, return_counts=True)
        if m.get('trim'):
            L = lum(cols.astype(float)); keep = L >= np.quantile(L, m['trim']); cols, cnt = cols[keep], cnt[keep]
        body, acc = split(cols.astype(float), cnt.astype(float))
        if mono:
            body, acc = cols[np.argsort(lum(cols.astype(float)))].astype(float), None
    else:
        body = hexes(m['ramp']); body = body[np.argsort(lum(body))]
        acc = hexes(m['accent']) if m.get('accent') else None
        if acc is not None:
            acc = acc[np.argsort(lum(acc))]
    if len(body) < 2:
        body = np.array([body[0] * .6, body[0], np.minimum(255, body[0] * 1.3)])
    if acc is None or len(acc) < 2:
        acc = accent_from(body, 0 if mono else m.get('accent_shift', .08))
    return body, acc


def texture_path(root, tex_id):
    ns, path = tex_id.split(':', 1)
    return root / 'assets' / ns / 'textures' / f'{path}.png'


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('materials'); ap.add_argument('out')
    ap.add_argument('--namespace', default='material_dusts', help='namespace for the generic <material>_dust textures')
    ap.add_argument('--template', default=str(HERE / 'template' / 'copper_dust.png'))
    ap.add_argument('--only', help='comma-separated material names')
    ap.add_argument('--zip', action='store_true', help='also write <out>.zip')
    ap.add_argument('--sheet', action='store_true', help='also write a preview sheet (8x scale) next to the pack')
    ap.add_argument('--clean', action='store_true', help='empty out_dir first')
    a = ap.parse_args()

    cfg = json.load(open(a.materials)); base_dir = Path(a.materials).resolve().parent
    tpl = Template(a.template); root = Path(a.out)
    if a.clean and root.exists():
        shutil.rmtree(root)
    root.mkdir(parents=True, exist_ok=True)
    pack = cfg.get('pack', {})
    mcmeta = {"pack": {"description": pack.get('description', 'Material dusts'),
                       "min_format": pack.get('min_format', 84), "max_format": pack.get('max_format', 99)}}
    (root / 'pack.mcmeta').write_text(json.dumps(mcmeta, indent=2) + '\n')
    if (HERE / 'CREDITS.txt').exists():
        shutil.copy(HERE / 'CREDITS.txt', root / 'CREDITS.txt')

    only = set(a.only.split(',')) if a.only else None
    made = []
    for name, m in cfg['materials'].items():
        if only and name not in only:
            continue
        body, acc = colours_for(m, base_dir)
        img = Image.fromarray(tpl.paint(body, acc, m.get('contrast', 1.0)), 'RGBA')
        targets = [f"{a.namespace}:item/{name}_dust"] if m.get('generic', True) else []
        targets += m.get('targets', [])
        for t in targets:
            p = texture_path(root, t); p.parent.mkdir(parents=True, exist_ok=True); img.save(p)
        made.append((name, img, targets))
        print(f"{name:16s} -> {', '.join(targets)}")

    if a.sheet and made:
        cols = 10; rows = (len(made) + cols - 1) // cols; s = 8 * 16 + 16
        sheet = Image.new('RGBA', (cols * s, rows * s), (40, 40, 44, 255))
        for i, (_, img, _) in enumerate(made):
            sheet.alpha_composite(img.resize((128, 128), Image.NEAREST), ((i % cols) * s + 8, (i // cols) * s + 8))
        sheet.save(root.parent / f'{root.name}_preview.png')
    if a.zip:
        z = root.parent / f'{root.name}.zip'
        with zipfile.ZipFile(z, 'w', zipfile.ZIP_DEFLATED) as zf:
            for f in sorted(root.rglob('*')):
                if f.is_file():
                    zf.write(f, f.relative_to(root).as_posix())
        print('wrote', z)
    print(len(made), 'materials')


if __name__ == '__main__':
    main()
