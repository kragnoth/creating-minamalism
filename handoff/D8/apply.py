#!/usr/bin/env python3
"""Apply stage D8 to a checkout (docs/handoff/STAGED.md, handoff/D8/README.md).

    python3 handoff/D8/apply.py [--check] [--root DIR]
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
SD = 'com.simibubi.create.content.decoration.slidingDoor.'

# 1. blocks + items (SlidingDoorBlocks), block entity type, creative tab
s.add_import(J + 'Create.java', SD + 'SlidingDoorBlocks')
s.insert_after(J + 'Create.java', 'AllPaletteBlocks.init();', '\t\tSlidingDoorBlocks.init(); // D8')
s.add_import(J + 'AllCreativeModeTabs.java', SD + 'SlidingDoorBlocks')
s.insert_before(J + 'AllCreativeModeTabs.java', 'for (DeferredItem<BlockItem> item : AllPaletteBlocks.ITEMS) {',
	'\t\t\tfor (DeferredItem<BlockItem> item : SlidingDoorBlocks.ITEMS) { // D8\n\t\t\t\toutput.accept(item.get());\n\t\t\t}')
s.add_import(J + 'AllBlockEntityTypes.java', SD + 'SlidingDoorBlockEntity')
s.add_import(J + 'AllBlockEntityTypes.java', SD + 'SlidingDoorBlocks')
s.insert_before(J + 'AllBlockEntityTypes.java', 'public static final Supplier<BlockEntityType<ItemDrainBlockEntity>> ITEM_DRAIN =',
	'\tpublic static final Supplier<BlockEntityType<SlidingDoorBlockEntity>> SLIDING_DOOR = // D8\n'
	'\t\tBLOCK_ENTITY_TYPES.register("sliding_door", () -> new BlockEntityType<>(\n'
	'\t\t\t(pos, state) -> new SlidingDoorBlockEntity(AllBlockEntityTypes.SLIDING_DOOR.get(), pos, state),\n'
	'\t\t\tSet.of(SlidingDoorBlocks.ANDESITE_DOOR.get(), SlidingDoorBlocks.BRASS_DOOR.get(),\n'
	'\t\t\t\tSlidingDoorBlocks.COPPER_DOOR.get(), SlidingDoorBlocks.TRAIN_DOOR.get(),\n'
	'\t\t\t\tSlidingDoorBlocks.FRAMED_GLASS_DOOR.get())));\n')

# renderer for the slide animation
s.add_import(J + 'CreateClient.java', SD + 'SlidingDoorRenderer')
s.insert_after(J + 'CreateClient.java', 'event.registerBlockEntityRenderer(AllBlockEntityTypes.SPOUT.get(), SpoutRenderer::new);',
	'\t\tevent.registerBlockEntityRenderer(AllBlockEntityTypes.SLIDING_DOOR.get(), SlidingDoorRenderer::new); // D8')

# connected textures: framed glass trapdoor
s.add_import(J + 'AllCTBehaviours.java', 'com.simibubi.create.content.decoration.TrapdoorCTBehaviour')
s.add_import(J + 'AllCTBehaviours.java', SD + 'SlidingDoorBlocks')
s.insert_after(J + 'AllCTBehaviours.java', 'ct(models, WindowPaletteBlocks.get("weathered_iron_window_pane").get(), new WeatheredIronWindowPaneCTBehaviour());',
	'\t\tct(models, SlidingDoorBlocks.FRAMED_GLASS_TRAPDOOR.get(), new TrapdoorCTBehaviour()); // D8')

# moving interaction for the two trapdoors (the doors are in the wooden_doors tag, as in Create)
s.add_import(J + 'AllInteractionBehaviours.java', SD + 'SlidingDoorBlocks')
s.insert_after(J + 'AllInteractionBehaviours.java', 'Provider.forBlockTag(BlockTags.FENCE_GATES, new TrapdoorMovingInteraction()));',
	'\t\tMovingInteractionBehaviour.REGISTRY.register(SlidingDoorBlocks.TRAIN_TRAPDOOR.get(), new TrapdoorMovingInteraction()); // D8\n'
	'\t\tMovingInteractionBehaviour.REGISTRY.register(SlidingDoorBlocks.FRAMED_GLASS_TRAPDOOR.get(), new TrapdoorMovingInteraction()); // D8')

s.done()
