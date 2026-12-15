#!/usr/bin/env python3
"""Apply stage C1s3 to a checkout (docs/handoff/STAGED.md, handoff/C1s3/README.md).

    python3 handoff/C1s3/apply.py [--check] [--root DIR]
Idempotent: rerunning skips what is already there. Exit 1 on any CONFLICT / FAIL.
"""
import os
import sys

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'tools'))
from stagekit import Stage  # noqa: E402

J = 'src/main/java/com/simibubi/create/'
R = 'src/main/resources/'

s = Stage(__file__)

# --- files this stage supersedes: none

# --- new files: port/ mirrors the repo root
# (API + registry, lever / door / trapdoor behaviours, C2S packet, client ray trace; the client handler registers
# itself with @EventBusSubscriber, so CreateClient needs no edit)
s.copy_tree('port')

# --- step 1: register the default behaviours at common setup
CR = J + 'Create.java'
s.insert_after(CR, 'AllMovementBehaviours.registerDefaults(); // C1a',
               '\t\t\tAllInteractionBehaviours.registerDefaults(); // C1s3')

# --- step 2: the contraption keeps its interactors (Create's Contraption.interactors) ...
C = J + 'content/contraptions/Contraption.java'
s.add_import(C, 'com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour')
s.insert_after(C, 'protected List<ItemStack> disabledActors;',
               '\tprotected Map<BlockPos, MovingInteractionBehaviour> interactors; // C1s3')
s.insert_after(C, 'disabledActors = new ArrayList<>();',
               '\t\tinteractors = new HashMap<>(); // C1s3')
s.replace(C, '\t\t// Port: moving interactions (C1b) and the creative crate are not ported\n',
          '\t\tMovingInteractionBehaviour interactionBehaviour = MovingInteractionBehaviour.REGISTRY.get(state); // C1s3\n'
          '\t\tif (interactionBehaviour != null)\n'
          '\t\t\tinteractors.put(localPos, interactionBehaviour);\n'
          '\n'
          '\t\t// Port: the creative crate is not ported\n')
s.insert_after(C, 'disabledActors = NBTHelper.readItemList(nbt.getListOrEmpty("DisabledActors"), world.registryAccess());',
               '\t\tinteractors.clear(); // C1s3\n'
               '\t\tnbt.getListOrEmpty("Interactors").forEach(t -> {\n'
               '\t\t\tBlockPos pos = ((CompoundTag) t).read("Pos", BlockPos.CODEC).orElse(null);\n'
               '\t\t\tStructureBlockInfo info = pos == null ? null : getBlocks().get(pos);\n'
               '\t\t\tif (info == null)\n'
               '\t\t\t\treturn;\n'
               '\t\t\tMovingInteractionBehaviour behaviour = MovingInteractionBehaviour.REGISTRY.get(info.state());\n'
               '\t\t\tif (behaviour != null)\n'
               '\t\t\t\tinteractors.put(pos, behaviour);\n'
               '\t\t});')
s.insert_before(C, '\t\tnbt.put("DisabledActors", disabledActorsNBT);',
                '\t\tListTag interactorNBT = new ListTag(); // C1s3\n'
                '\t\tfor (BlockPos pos : interactors.keySet()) {\n'
                '\t\t\tCompoundTag c = new CompoundTag();\n'
                '\t\t\tc.store("Pos", BlockPos.CODEC, pos);\n'
                '\t\t\tinteractorNBT.add(c);\n'
                '\t\t}\n'
                '\t\tnbt.put("Interactors", interactorNBT);')
s.insert_before(C, '\tpublic List<ItemStack> getDisabledActors() {',
                '\tpublic Map<BlockPos, MovingInteractionBehaviour> getInteractors() { // C1s3\n'
                '\t\treturn interactors;\n'
                '\t}\n')

# ... and the entity hands right-clicks to them before storage (Create's handlePlayerInteraction, seats still C1b)
E = J + 'content/contraptions/AbstractContraptionEntity.java'
s.replace(E, '\t\t// Port: Create sits the player on a seat or runs a moving interaction here (both C1b)\n',
          '\t\t// Port: Create sits the player on a seat here (C1b)\n'
          '\t\tif (contraption.getInteractors().containsKey(localPos)) // C1s3\n'
          '\t\t\treturn contraption.getInteractors().get(localPos)\n'
          '\t\t\t\t.handlePlayerInteraction(player, interactionHand, localPos, this);\n')

# --- step 2: C2S packet
PK = J + 'foundation/networking/AllPackets.java'
s.add_import(PK, 'com.simibubi.create.content.contraptions.sync.ContraptionInteractionPacket')
s.insert_after(PK, 'MountedStorageSyncPacket::handle); // C1s2',
               '\t\tregistrar.playToServer(ContraptionInteractionPacket.TYPE, ContraptionInteractionPacket.STREAM_CODEC,\n'
               '\t\t\tContraptionInteractionPacket::handle); // C1s3')

s.done()
