#!/usr/bin/env python3
"""Apply stage L3 to a checkout (docs/handoff/STAGED.md, handoff/L3/README.md).

    python3 handoff/L3/apply.py [--check] [--root DIR]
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
A = J + 'AllBlocks.java'
s.insert_before(A, '\tpublic static final DeferredBlock<ChuteBlock> CHUTE = BLOCKS.registerBlock("chute", ChuteBlock::new,',
	'\t// L3. Create: wooden, TERRACOTTA_BROWN, forceSolidOn\n'
	'\tpublic static final DeferredBlock<RedstoneLinkBlock> REDSTONE_LINK = BLOCKS.registerBlock("redstone_link",\n'
	'\t\tRedstoneLinkBlock::new, p -> wooden(p).mapColor(MapColor.TERRACOTTA_BROWN).forceSolidOn());\n')
s.add_import(A, 'com.simibubi.create.content.redstone.link.RedstoneLinkBlock')

I = J + 'AllItems.java'
s.insert_before(I, '\tpublic static final DeferredItem<ChuteItem> CHUTE = ITEMS.registerItem("chute",',
	'\tpublic static final DeferredItem<BlockItem> REDSTONE_LINK = ITEMS.registerSimpleBlockItem(AllBlocks.REDSTONE_LINK); // L3')
s.insert_after(I, '\tpublic static final DeferredItem<Item> ELECTRON_TUBE = ITEMS.registerSimpleItem("electron_tube");',
	'\tpublic static final DeferredItem<Item> TRANSMITTER = ITEMS.registerSimpleItem("transmitter"); // L3')

T = J + 'AllCreativeModeTabs.java'
s.insert_after(T, '\t\t\toutput.accept(AllItems.CHUTE.get());', '\t\t\toutput.accept(AllItems.REDSTONE_LINK.get()); // L3')
s.insert_after(T, '\t\t\toutput.accept(AllItems.ELECTRON_TUBE.get());', '\t\t\toutput.accept(AllItems.TRANSMITTER.get()); // L3')

B = J + 'AllBlockEntityTypes.java'
s.insert_before(B, '\tpublic static final Supplier<BlockEntityType<ChuteBlockEntity>> CHUTE =',
	'\tpublic static final Supplier<BlockEntityType<RedstoneLinkBlockEntity>> REDSTONE_LINK = // L3\n'
	'\t\tBLOCK_ENTITY_TYPES.register("redstone_link", () -> new BlockEntityType<>(\n'
	'\t\t\t(pos, state) -> new RedstoneLinkBlockEntity(AllBlockEntityTypes.REDSTONE_LINK.get(), pos, state),\n'
	'\t\t\tSet.of(AllBlocks.REDSTONE_LINK.get())));\n')
s.add_import(B, 'com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity')

s.insert_before(J + 'AllShapes.java', '\t// M4. Create: CRANK / VALVE_HANDLE = shape(..).add(..).forDirectional() (UP);',
	'\t// L3. Create: REDSTONE_BRIDGE = shape(VERTICAL_TABLET_SHAPE).forDirectional(SOUTH)\n'
	'\t//     .withVerticalShapes(LOGISTICAL_CONTROLLER.get(UP)), LOGISTICAL_CONTROLLER = shape(SQUARE_TABLET_SHAPE).forDirectional(SOUTH)\n'
	'\tpublic static final VoxelShaper REDSTONE_BRIDGE = VoxelShaper.forDirectional(Block.box(3, 1, -1, 13, 15, 3), Direction.SOUTH)\n'
	'\t\t.withVerticalShapes(VoxelShaper.forDirectional(Block.box(2, 2, -1, 14, 14, 3), Direction.SOUTH)\n'
	'\t\t\t.get(Direction.UP));\n')

C = J + 'infrastructure/config/AllConfigs.java'
s.insert_before(C, '\tpublic static final ModConfigSpec.IntValue VAULT_CAPACITY = BUILDER',
	'\tpublic static final ModConfigSpec.IntValue LINK_RANGE = BUILDER // L3\n'
	'\t\t.comment("Maximum possible range in blocks of redstone link connections.")\n'
	'\t\t.defineInRange("linkRange", 256, 1, Integer.MAX_VALUE);\n')
s.insert_before(C, '\tpublic static int defaultExtractionTimer() {',
	'\tpublic static int linkRange() { // L3\n\t\treturn get(LINK_RANGE);\n\t}\n')

M = J + 'Create.java'
s.insert_after(M, '\tpublic static final TorquePropagator TORQUE_PROPAGATOR = new TorquePropagator();',
	'\tpublic static final RedstoneLinkNetworkHandler REDSTONE_LINK_NETWORK_HANDLER = new RedstoneLinkNetworkHandler(); // L3')
s.add_import(M, 'com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler')
s.insert_after(M, '\t\tTORQUE_PROPAGATOR.onLoadWorld(event.getLevel());', '\t\tREDSTONE_LINK_NETWORK_HANDLER.onLoadWorld(event.getLevel()); // L3')
s.insert_after(M, '\t\tTORQUE_PROPAGATOR.onUnloadWorld(event.getLevel());', '\t\tREDSTONE_LINK_NETWORK_HANDLER.onUnloadWorld(event.getLevel()); // L3')

CC = J + 'CreateClient.java'
s.insert_after(CC, '\t\tevent.registerBlockEntityRenderer(AllBlockEntityTypes.BASIN.get(), BasinRenderer::new);',
	'\t\tevent.registerBlockEntityRenderer(AllBlockEntityTypes.REDSTONE_LINK.get(), RedstoneLinkRenderer::new); // L3')
s.add_import(CC, 'com.simibubi.create.content.redstone.link.RedstoneLinkRenderer')

# LinkRenderer draws its frequency items like filter items: share the thin-item nudge
s.replace(J + 'foundation/blockEntity/behaviour/filtering/FilteringRenderer.java',
	'\tprivate static float customZOffset(Item item) {', '\tpublic static float customZOffset(Item item) {')

s.add_tag(R + 'data/minecraft/tags/block/mineable/axe.json', ['create:redstone_link'])
s.add_tag(R + 'data/minecraft/tags/block/mineable/pickaxe.json', ['create:redstone_link'])

s.done()
