#!/usr/bin/env python3
"""Resolve every import in the port's Java files against reference sources (no compiler needed).

Usage: python3 tools/dev/check_imports.py [FILE...]   (default: all of src/main/java)
Env:   MC_SRC  = decompiled Minecraft 26.1.2 sources (default /home/claude/src/mc26)
       NEO_SRC = NeoForge 26.1.2.130 sources        (default /home/claude/src/neo26/src)
Imports from libraries without sources here (java., joml, DFU, netty, guava, fastutil, ...) are skipped.
Prints "unresolved: N"; N must be 0.
"""
import os, re, sys

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
JAVA = os.path.join(REPO, 'src', 'main', 'java')
ROOTS = [os.environ.get('MC_SRC', '/home/claude/src/mc26'), os.environ.get('NEO_SRC', '/home/claude/src/neo26/src'), JAVA]
EXT = ('java.', 'org.lwjgl', 'javax.', 'org.jspecify', 'org.joml', 'com.mojang.serialization', 'com.mojang.datafixers',
       'io.netty', 'mezz.', 'net.neoforged.bus', 'net.neoforged.fml', 'org.slf4j', 'com.google', 'it.unimi', 'org.jetbrains',
       'org.apache', 'com.mojang.logging', 'com.mojang.brigadier', 'net.neoforged.api.distmarker')


def exists(cls):
    parts = cls.split('.')
    for i in range(len(parts), 0, -1):
        path = '/'.join(parts[:i]) + '.java'
        for r in ROOTS:
            if os.path.exists(os.path.join(r, path)):
                if i == len(parts):
                    return True
                src = open(os.path.join(r, path), errors='ignore').read()
                return all(re.search(r'\b(class|interface|enum|record)\s+' + p + r'\b', src) for p in parts[i:])
    return False


files = sys.argv[1:] or [os.path.join(d, f) for d, _, fs in os.walk(JAVA) for f in fs if f.endswith('.java')]
bad = 0
for f in files:
    s = open(f).read()
    for m in re.finditer(r'^import (static )?([\w.]+);', s, re.M):
        cls = m.group(2)
        if cls.startswith(EXT):
            continue
        if m.group(1):
            cls = cls.rsplit('.', 1)[0]
        if not exists(cls):
            print(f"{os.path.relpath(f, REPO)}: unresolved {cls}")
            bad += 1
print("unresolved:", bad)
