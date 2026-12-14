#!/usr/bin/env python3
"""modkit mapdb builder: turns two Extract.java dumps into a permanent old->new API mapping with confidence scores.

    python3 tools/modkit/mapdb/build.py OLD.tsv.gz NEW.tsv.gz OUT.jsonl.gz [--label 1.21.1->26.1.2]

Evidence, per member that exists in OLD but not (accessibly) in NEW:
  signature  same owner (or its moved class) still has the name with a different descriptor
  callsite   methods that called it in OLD, matched to their NEW selves: what did they start calling instead?
             (strongest signal: vanilla/NeoForge ported their own code, so their call sites show the replacement)
  body       a NEW member of the same class whose body references overlap the old member's body (renames)
Classes that vanished are matched to a NEW class of the same simple name (package moves) by member overlap.
"""
import gzip, json, re, sys
from collections import Counter, defaultdict
from difflib import SequenceMatcher

ACC_PUBLIC, ACC_PRIVATE, ACC_PROTECTED, ACC_SYNTH, ACC_BRIDGE, ACC_DEPRECATED = 0x1, 0x2, 0x4, 0x1000, 0x40, 0x20000
LAMBDA = re.compile(r'^lambda\$(.+?)\$\d+$')


class Version:
    def __init__(self, path):
        self.classes, self.fields, self.methods = {}, {}, {}
        self.by_simple = defaultdict(list)
        self.by_owner_name = defaultdict(list)
        with gzip.open(path, 'rt', encoding='utf-8') as f:
            for line in f:
                p = line.rstrip('\n').split('\t')
                if p[0] == 'C':
                    self.classes[p[1]] = (p[2], [x for x in p[3].split(',') if x], int(p[4]))
                    self.by_simple[p[1].rsplit('/', 1)[-1]].append(p[1])
                elif p[0] == 'F':
                    self.fields[(p[1], p[2])] = (p[3], int(p[4]))
                elif p[0] == 'M':
                    refs = {}
                    if p[6]:
                        for r in p[6].split('|'):
                            k, _, c = r.partition('*')
                            refs[k] = int(c) if c else 1
                    self.methods[(p[1], p[2], p[3])] = (int(p[4]), int(p[5]), refs, p[7] if len(p) > 7 else '')
                    self.by_owner_name[(p[1], p[2])].append(p[3])
        self._decl = {}
        self.names_of = defaultdict(set)
        self.methods_of = defaultdict(list)
        for (o, n, d) in self.methods:
            self.names_of[o].add(n)
            self.methods_of[o].append((o, n, d))

    def supers(self, cls):
        c = self.classes.get(cls)
        if not c:
            return []
        return ([c[0]] if c[0] else []) + c[1]

    def declaring(self, kind, owner, name, desc):
        """Class that actually declares the referenced member (call sites use the static receiver type)."""
        key = (kind, owner, name, desc)
        if key in self._decl:
            return self._decl[key]
        seen, todo, hit = set(), [owner], None
        while todo:
            c = todo.pop(0)
            if c in seen:
                continue
            seen.add(c)
            if kind == 'g' and (c, name) in self.fields:
                hit = c; break
            if kind == 'i' and (c, name, desc) in self.methods:
                hit = c; break
            todo += self.supers(c)
        self._decl[key] = hit
        return hit

    def ancestors(self, cls):
        seen, todo = set(), [cls]
        while todo:
            c = todo.pop()
            if c in seen:
                continue
            seen.add(c)
            todo += self.supers(c)
        return seen


def parse_ref(r):
    kind, rest = r[0], r[2:]
    if kind in 'nt':
        return kind, rest, None, None
    owner_name, _, desc = rest.partition(':')
    owner, _, name = owner_name.rpartition('.')
    return kind, owner, name, desc


def ours(cls):
    return cls.startswith(('net/minecraft/', 'net/neoforged/', 'com/mojang/'))


def norm_refs(v, refs):
    """Resolve every member ref to its declaring class; keep only game/NeoForge members."""
    out = Counter()
    for r, c in refs.items():
        kind, owner, name, desc = parse_ref(r)
        if kind in 'nt':
            continue
        if not ours(owner):
            continue
        d = v.declaring(kind, owner, name, desc) or owner
        out[(kind, d, name, desc if kind == 'i' else '')] += c
    return out


def caller_bodies(v):
    """Per caller: resolved refs, with lambda bodies folded into the method that wrote them."""
    bodies = defaultdict(Counter)
    for (o, n, d), (acc, ninsn, refs, _) in v.methods.items():
        m = LAMBDA.match(n)
        key = (o, m.group(1), '*') if m else (o, n, d)
        bodies[key].update(norm_refs(v, refs))
    return bodies


def jdesc(desc):
    """(Lnet/x/Foo;I)Z -> (['Foo', 'int'], 'boolean')"""
    prim = {'Z': 'boolean', 'B': 'byte', 'C': 'char', 'S': 'short', 'I': 'int', 'J': 'long', 'F': 'float', 'D': 'double', 'V': 'void'}

    def one(s, i):
        dims = 0
        while s[i] == '[':
            dims += 1; i += 1
        if s[i] == 'L':
            j = s.index(';', i)
            t = s[i + 1:j].rsplit('/', 1)[-1].replace('$', '.'); i = j + 1
        else:
            t = prim[s[i]]; i += 1
        return t + '[]' * dims, i

    if not desc.startswith('('):
        return None, one(desc, 0)[0]
    params, i = [], 1
    while desc[i] != ')':
        t, i = one(desc, i); params.append(t)
    return params, one(desc, i + 1)[0]


def pretty(kind, owner, name, desc, v=None):
    cls = owner.rsplit('/', 1)[-1].replace('$', '.')
    if kind == 'g':
        fd = v.fields.get((owner, name), (None,))[0] if v else None
        return f'{cls}.{name}' + (f' : {jdesc(fd)[1]}' if fd else '')
    ps, ret = jdesc(desc)
    if ps is None:  # field handle reached through invokedynamic
        return f'{cls}.{name} : {ret}'
    return f'{cls}.{name}({", ".join(ps)}) -> {ret}'


def name_sim(a, b):
    a, b = a.lower(), b.lower()
    r = SequenceMatcher(None, a, b).ratio()
    if len(a) >= 3 and len(b) >= 3 and (a in b or b in a):
        r = max(r, 0.8)  # hurt -> hurtServer, getFloat -> getFloatOr
    return r


def accessible(acc):
    return acc & (ACC_PUBLIC | ACC_PROTECTED) and not acc & (ACC_SYNTH | ACC_BRIDGE)


def build(old_path, new_path, label):
    old, new = Version(old_path), Version(new_path)
    print(f'old: {len(old.classes)} classes {len(old.methods)} methods; new: {len(new.classes)} classes {len(new.methods)} methods', file=sys.stderr)

    # ---- classes: moved (same simple name elsewhere) or removed
    class_map, class_rows = {}, []
    for c, (sup, ifs, acc) in old.classes.items():
        if c in new.classes:
            class_map[c] = c
            continue
        if '$' in c and c.rsplit('$', 1)[-1].isdigit():
            continue  # anonymous
        simple = c.rsplit('/', 1)[-1]
        best, best_s = None, 0.0
        for cand in new.by_simple.get(simple, []):
            if cand in old.classes:
                continue
            om, nm = old.names_of[c], new.names_of[cand]
            s = len(om & nm) / max(1, len(om | nm)) if om or nm else 0.5
            s = 0.5 + 0.5 * s
            if s > best_s:
                best, best_s = cand, s
        if best:
            class_map[c] = best
            if acc & ACC_PUBLIC:
                class_rows.append({'kind': 'class', 'old': c, 'new': [{'to': best, 'conf': round(best_s, 2), 'why': 'moved (same name, member overlap)'}]})
        elif acc & ACC_PUBLIC:
            class_rows.append({'kind': 'class', 'old': c, 'new': []})

    moved = {a: b for a, b in class_map.items() if a != b}
    desc_re = re.compile(r'L([^;]+);')

    def map_desc(desc):
        return desc_re.sub(lambda m: 'L' + moved.get(m.group(1), m.group(1)) + ';', desc) if moved and desc else desc

    def present_in_new(kind, owner, name, desc):
        o = class_map.get(owner)
        if not o:
            return False
        desc = map_desc(desc)
        d = new.declaring(kind, o, name, desc)
        if not d:
            return False
        acc = new.fields[(d, name)][1] if kind == 'g' else new.methods[(d, name, desc)][0]
        return not acc & ACC_PRIVATE

    # ---- members gone (or made private)
    missing = []
    for (o, n, d), (acc, *_rest) in old.methods.items():
        if not accessible(acc) or n in ('<clinit>',) or LAMBDA.match(n) or not ours(o):
            continue
        if not present_in_new('i', o, n, d):
            missing.append(('i', o, n, d))
    for (o, n), (d, acc) in old.fields.items():
        if not accessible(acc) or not ours(o):
            continue
        if not present_in_new('g', o, n, d):
            missing.append(('g', o, n, ''))
    # Package-private/private members still matter when they were the only way in (e.g. Inventory.items went private).
    print(f'{len(missing)} members gone or narrowed', file=sys.stderr)

    # ---- call-site diff
    ob, nb = caller_bodies(old), caller_bodies(new)
    callers_of = defaultdict(list)
    for key, refs in ob.items():
        for r in refs:
            callers_of[r].append(key)

    def match_caller(key):
        o, n, d = key
        no = class_map.get(o)
        if not no:
            return None
        if (no, n, map_desc(d)) in nb:
            return (no, n, map_desc(d))
        descs = new.by_owner_name.get((no, n), [])
        if len(descs) == 1:
            return (no, n, descs[0])
        if d == '*' and (no, n, '*') in nb:
            return (no, n, '*')
        return None

    added_total = Counter()
    diffs = {}
    for key in ob:
        nk = match_caller(key)
        if not nk:
            continue
        a, b = ob[key], nb[nk]
        a_mapped = {(k, class_map.get(o2, o2), n2, map_desc(d2)) for (k, o2, n2, d2) in a}
        added = {r for r in b if r not in a_mapped}
        removed = {r for r in a if (r[0], class_map.get(r[1], r[1]), r[2], map_desc(r[3])) not in b}
        if removed and added:
            diffs[key] = (nk, removed, added)
            for r in added:
                added_total[r] += 1

    rows = []
    new_declared = set(new.methods) | {(o, n, '') for (o, n) in new.fields}
    for kind, o, n, d in missing:
        mk = (kind, o, n, d)
        no = class_map.get(o, o)
        cands = {}

        def add(ref, conf, why, example=None):
            k = ref
            prev = cands.get(k)
            if prev is None or conf > prev['conf']:
                cands[k] = {'conf': conf, 'why': why, 'example': example or (prev or {}).get('example')}
            elif why not in prev['why']:
                prev['why'] += '; ' + why
                prev['conf'] = min(0.99, prev['conf'] + 0.05)

        # signature change on the same (moved) owner or its supertypes
        if kind == 'i':
            for anc in new.ancestors(no):
                for nd in new.by_owner_name.get((anc, n), []):
                    if nd != map_desc(d) and not new.methods[(anc, n, nd)][0] & ACC_PRIVATE:
                        overloads = len(new.by_owner_name.get((anc, n), []))
                        add(('i', anc, n, nd), 0.8 if overloads == 1 else 0.65, 'same name, new signature')

        # call-site diff
        cs = callers_of.get(mk, [])
        evid = Counter()
        examples = {}
        n_ev = 0
        for ck in cs:
            dd = diffs.get(ck)
            if not dd or mk not in dd[1]:
                continue
            n_ev += 1
            # constructors and static init rewrite lots of unrelated field setup: weaker evidence
            w = 0.5 if ck[1] in ('<init>', '<clinit>') else 1.0
            for r in dd[2]:
                evid[r] += w
                if w == 1.0 or r not in examples:
                    examples[r] = f'{ck[0].rsplit("/", 1)[-1]}.{ck[1]}'
        if n_ev:
            n_ev_w = n_ev
        for r, cnt in evid.most_common(12):
            frac = min(1.0, cnt / n_ev)
            spec = cnt / max(1, added_total[r])
            rel = 1.0 if r[1] == no or r[1] in new.ancestors(no) or no in new.ancestors(r[1]) else 0.0
            ns = name_sim(n, r[2])
            conf = 0.45 * frac + 0.2 * min(1.0, spec * 3) + 0.2 * ns + 0.15 * rel
            if n_ev == 1:
                conf *= 0.8
            if r[0] != kind:
                a_, b_ = n.lower(), r[2].lower()
                same = len(a_) >= 3 and len(b_) >= 3 and (a_ in b_ or b_ in a_)
                conf = min(0.97, conf * 1.15) if same else conf * 0.75  # field <-> accessor of the same name is common
            if cnt >= 2 or n_ev == 1:
                add(r, round(min(conf, 0.97), 2), f'callsite {cnt:g}/{n_ev}', examples[r])

        # body overlap: renamed member in the same class
        if kind == 'i' and (o, n, d) in old.methods:
            mine = norm_refs(old, old.methods[(o, n, d)][2])
            if mine:
                for (co, cn, cd) in new.methods_of.get(no, []):
                    if (o, cn, cd) in old.methods or LAMBDA.match(cn):
                        continue
                    acc = new.methods[(co, cn, cd)][0]
                    if acc & ACC_PRIVATE:
                        continue
                    theirs = norm_refs(new, new.methods[(co, cn, cd)][2])
                    if not theirs:
                        continue
                    j = len(set(mine) & set(theirs)) / len(set(mine) | set(theirs))
                    if j >= 0.4:
                        add(('i', co, cn, cd), round(0.45 * j + 0.25 * name_sim(n, cn) + 0.2 + (0.1 if cd == d else 0), 2), f'body overlap {j:.0%}')

        for r, c in cands.items():
            acc = (new.methods.get((r[1], r[2], r[3]), (0,))[0] if r[0] == 'i'
                   else new.fields.get((r[1], r[2]), (None, 0))[1])
            if acc & ACC_DEPRECATED:
                c['conf'] = round(max(0.05, c['conf'] - 0.25), 2)
                c['why'] += '; target deprecated'
            c['conf'] = round(c['conf'], 2)
        ranked = sorted(cands.items(), key=lambda kv: -kv[1]['conf'])[:4]
        rows.append({
            'kind': 'field' if kind == 'g' else 'method',
            'old': pretty(kind, o, n, d, old), 'key': f'{o}.{n}{":" + d if d else ""}',
            'evidence': n_ev, **({'np': len(jdesc(d)[0])} if kind == 'i' and d.startswith('(') else {}),
            'new': [{'to': pretty(r[0], r[1], r[2], r[3], new), 'key': f'{r[1]}.{r[2]}{":" + r[3] if r[3] else ""}',
                     **({'np': len(jdesc(r[3])[0])} if r[0] == 'i' and r[3].startswith('(') else {}),
                     'conf': c['conf'], 'why': c['why'], **({'example': c['example']} if c.get('example') else {})}
                    for r, c in ranked],
        })

    with gzip.open(sys.argv[3], 'wt', encoding='utf-8') as f:
        f.write(json.dumps({'mapdb': label, 'classes': len(class_rows), 'members': len(rows)}) + '\n')
        for r in class_rows + rows:
            f.write(json.dumps(r, separators=(',', ':')) + '\n')
    hi = sum(1 for r in rows if r['new'] and r['new'][0]['conf'] >= 0.7)
    print(f'wrote {len(class_rows)} class rows, {len(rows)} member rows ({hi} with a >=0.7 candidate)', file=sys.stderr)


if __name__ == '__main__':
    label = sys.argv[sys.argv.index('--label') + 1] if '--label' in sys.argv else 'old->new'
    build(sys.argv[1], sys.argv[2], label)
