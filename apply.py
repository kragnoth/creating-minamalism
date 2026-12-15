#!/usr/bin/env python3
"""Apply stage R1b to a checkout (docs/handoff/STAGED.md, handoff/R1b/README.md).

    python3 handoff/R1b/apply.py [--check] [--root DIR]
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

# --- new files: port/ mirrors the repo root
s.copy_tree('port')

# --- edits to existing files, in step order: one small op per change (see README "Edits apply.py makes")
# step 2: the client registry of actor renders (R1a), after the drill's line
RENDERS = J + 'content/contraptions/render/actor/AllMovementRenders.java'
s.add_import(RENDERS, 'com.simibubi.create.content.kinetics.deployer.DeployerMovementRenderBehaviour')
s.insert_after(RENDERS, 'register(AllBlocks.MECHANICAL_DRILL.get(), new DrillMovementRenderBehaviour());',
               '\t\tregister(AllBlocks.DEPLOYER.get(), new DeployerMovementRenderBehaviour()); // R1b')

s.done()
