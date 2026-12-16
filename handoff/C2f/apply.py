#!/usr/bin/env python3
"""Apply stage C2f to a checkout (docs/handoff/STAGED.md, handoff/C2f/README.md).

    python3 handoff/C2f/apply.py [--check] [--root DIR]
Idempotent: rerunning skips what is already there. Exit 1 on any CONFLICT / FAIL.
"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'tools'))
from stagekit import Stage  # noqa: E402

J = 'src/main/java/com/simibubi/create/'
R = 'src/main/resources/'

s = Stage(__file__)

# --- files this stage supersedes (only the ones its README names)
# (none)

# --- new files: port/ mirrors the repo root (staged resources are already in port/src/main/resources)
s.copy_tree('port')

# --- edits to existing files, in step order: one small op per change (README "Edits apply.py makes")
# s.insert_before(J + 'AllBlocks.java', '<a stable registration line>', '\t... // C2f')
# s.add_import(J + 'AllBlocks.java', 'com.simibubi.create.content....')

s.done()
