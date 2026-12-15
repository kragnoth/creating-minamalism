#!/usr/bin/env python3
"""Apply stage C1s1 to a checkout (docs/handoff/STAGED.md, handoff/C1s1/README.md).

    python3 handoff/C1s1/apply.py [--check] [--root DIR]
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
s.delete(J + 'api/contraption/storage/item/MountedItemStorage.java', expect_contains='Placeholder for Create')

# --- new files: port/ mirrors the repo root
s.copy_tree('port')

# --- edits to existing files, in step order: one small op per change (see README "Edits apply.py makes")
# s.add_import(J + 'CreateClient.java', 'com.simibubi.create.content.contraptions.render.actor.AllMovementRenders')
# s.insert_after(J + 'Create.java', 'AllMovementBehaviours.registerDefaults(); // C1a', '\t\t\tFoo.registerDefaults(); // C1s1')

s.done()
