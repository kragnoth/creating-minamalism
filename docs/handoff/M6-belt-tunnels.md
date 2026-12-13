# M6 - Andesite and brass tunnels

**Goal:** belt tunnels: andesite tunnels split stacks to side belts; brass tunnels distribute between parallel belts
(split, forced split, round robin, prefer nearest, randomize, synchronize) with a filter per side; flaps animate.

Port (snapshot): `content/logistics/tunnel/*` (`BeltTunnelBlock(Entity)`, `BeltTunnelItem`, `BeltTunnelRenderer`,
`BeltTunnelShapes`, `BrassTunnelBlock(Entity)`, `BrassTunnelFilterSlot`, `BrassTunnelItemHandler` (transfer API),
`BrassTunnelModeSlot`, `BrassTunnelCTBehaviour` (CT is merged: T1), `TunnelFlapPacket`), `content/logistics/FlapStuffs`,
`foundation/blockEntity/behaviour/filtering/SidedFilteringBehaviour`. Belt side: the port's `BeltInventory` skips
tunnels ("tunnels are skipped until they are ported"): port Create's `BeltTunnelInteractionHandler` and hook it in
where Create does. Needs M0 (`ScrollOptionBehaviour`, `AllIcons`, `BlockEntityDataPacket`). `scope/M6.txt`.

Templates: funnel flaps (`content/logistics/funnel/FunnelRenderer`: flaps sent as block events instead of a packet;
do the same for tunnels unless Create needs data), belt funnel interaction (`BeltFunnelInteractionHandler`).

Staged `handoff/M6`: tunnel blockstates / models / flap partial, brass tunnel CT textures, recipes, loot, lang.

Owner test: andesite tunnel over a belt with a side belt splits stacks; brass tunnels on 3 parallel belts in each
mode; filters per side; flaps; synchronize mode.
