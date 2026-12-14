"""`modkit wiring` (also part of `check`): project wiring the compiler can't see.

- RECIPE_SYNC (ERR): a recipe type registered in AllRecipeTypes but not sent to the client in Create.onDatapackSync
  (JEI and client-side lookups then see none).
- RECIPE_JEI (ERR): ... not referenced in compat/jei (owner rule: every recipe type gets a JEI category).
  Both only for types Create's own JEI plugin shows (Create has no category for BASIN, for example); types listed in
  modkit.json `wiring_ignore` are skipped.
- CLIENT_TICK (WRN): a block entity does client work in its tick path (tickAudio / client particles / a positive
  level.isClientSide() branch) but its block uses the port's server-only IBE ticker (no getTicker override in the block
  or its project superclasses). Create ticks block entities on both sides.
"""
import os
import re

import portfix


def _java(c):
    for root in c.java:
        for dp, _, fs in os.walk(root):
            for f in fs:
                if f.endswith('.java'): yield os.path.join(dp, f)


def recipe_wiring(c, ignore=()):
    out = []
    base = None
    for p in _java(c):
        if p.endswith(os.sep + 'AllRecipeTypes.java'): base = os.path.dirname(p)
    if not base: return out
    rt = portfix.code_only(open(os.path.join(base, 'AllRecipeTypes.java'), encoding='utf8').read())
    types = re.findall(r'public static final Entry\s+(\w+)\s*=', rt)
    create = open(os.path.join(base, 'Create.java'), encoding='utf8').read() if os.path.exists(os.path.join(base, 'Create.java')) else ''
    sync = re.search(r'sendRecipes\((.*?)\);', create, re.S)
    sync = sync.group(1) if sync else ''
    jei = ''
    jd = os.path.join(base, 'compat', 'jei')
    for dp, _, fs in os.walk(jd):
        for f in fs:
            if f.endswith('.java'): jei += open(os.path.join(dp, f), encoding='utf8').read()
    ref_jei = ''
    for r in c.ref_java:
        for dp, _, fs in os.walk(os.path.join(r, 'com', 'simibubi', 'create', 'compat', 'jei')):
            for f in fs:
                if f.endswith('.java'): ref_jei += open(os.path.join(dp, f), encoding='utf8').read()
    for t in types:
        if t in ignore: continue
        in_ref = not ref_jei or re.search(r'AllRecipeTypes\.' + t + r'\b', ref_jei)
        in_jei = re.search(r'AllRecipeTypes\.' + t + r'\b', jei)
        if not (in_ref or in_jei): continue   # Create shows it nowhere either (e.g. BASIN)
        if not re.search(r'AllRecipeTypes\.' + t + r'\b', sync):
            out.append(f'ERR RECIPE_SYNC AllRecipeTypes.{t}: not in Create.onDatapackSync sendRecipes')
        if jei and not in_jei:
            out.append(f'ERR RECIPE_JEI AllRecipeTypes.{t}: no JEI category (compat/jei)')
    return out


CLIENT_WORK = re.compile(r'\b(?:void\s+tickAudio\s*\(|void\s+clientTick\s*\(|level\.addParticle\(|playLocalSound\()')


def client_tick(c):
    out = []
    files = {}
    for p in _java(c):
        files[os.path.basename(p)[:-5]] = p
    texts = {}
    def text(n):
        if n not in texts: texts[n] = portfix.code_only(open(files[n], encoding='utf8', errors='replace').read())
        return texts[n]

    def overrides_ticker(cls, seen=()):
        if cls not in files or cls in seen: return False
        t = text(cls)
        if re.search(r'\bgetTicker\s*\(', t): return True
        m = re.search(r'class\s+' + cls + r'\b[^{]*?\bextends\s+(\w+)', t)
        return bool(m) and overrides_ticker(m.group(1), seen + (cls,))

    for name, p in files.items():
        t = text(name)
        m = re.search(r'class\s+(\w+)[^{]*\bimplements\b[^{]*\bIBE<(\w+)>', t)
        if not m: continue
        be = m.group(2)
        if be not in files: continue
        if re.search(r'[/\\](?:kinetics[/\\]base|foundation)[/\\]', files[be]): continue  # shared bases (tested)
        bt = text(be)
        if not CLIENT_WORK.search(bt): continue
        if 'tick()' not in bt and 'tickAudio' not in bt: continue
        if overrides_ticker(name): continue
        out.append(f'WRN CLIENT_TICK {c.rel(p)}: {be} does client work (sounds / particles / client branch) but '
                   f'{name} has no getTicker override; the port\'s IBE ticks on the server only (see DeployerBlock)')
    return out


def run(c):
    ignore = set((c.d.get('wiring_ignore') or []))
    return recipe_wiring(c, ignore) + client_tick(c)
