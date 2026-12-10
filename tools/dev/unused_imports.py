#!/usr/bin/env python3
"""List imports whose simple name never appears in the file body.

Usage: python3 tools/dev/unused_imports.py [FILE...]   (default: all of src/main/java). No output = clean.
"""
import os, re, sys

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(REPO, 'src', 'main', 'java')
files = sys.argv[1:] or [os.path.join(d, f) for d, _, fs in os.walk(JAVA) for f in fs if f.endswith('.java')]
for f in files:
    s = open(f).read()
    body = re.sub(r'^import .*$', '', s, flags=re.M)
    for m in re.finditer(r'^import (static )?([\w.]+);', s, re.M):
        name = m.group(2).split('.')[-1]
        if not re.search(r'\b' + re.escape(name) + r'\b', body):
            print(f"{os.path.relpath(f, REPO)}: unused {m.group(2)}")
