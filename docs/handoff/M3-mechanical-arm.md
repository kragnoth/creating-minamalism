# M3 - Mechanical arm

**Goal:** Create's mechanical arm: pick input / output points with the arm item, it moves items between them
(round robin, prefer first, forced round robin), with the full animated renderer.

Port (snapshot): `content/kinetics/mechanicalArm/` `ArmBlock`, `ArmBlockEntity`, `ArmItem`, `ArmRenderer`,
`ArmAngleTarget`, `ArmInteractionPoint(Type)`, `ArmInteractionPointHandler` (client selection + outline),
`ArmPlacementPacket`, `AllArmInteractionPointTypes`. Interaction point types: only for blocks the port has (belt,
depot, chute / funnel, basin, blaze burner, deployer, crushing wheels, millstone, jukebox, composter, campfire,
respawn anchor, any inventory); skip crafter, saw (unless M2 merged first), tunnels, packagers, contraptions.
Needs M0 (`ScrollOptionBehaviour`, `AllIcons`). `scope/M3.txt` lists everything.

Client selection outlines: Create uses Catnip's `Outliner`: `modkit fly Outliner` (26.1 code) or draw with the
port's `foundation/lib` if it has an equivalent; say which in the CHANGELOG. Inventory access on the transfer API:
`foundation/item/ItemHelper` (`extract`, `insertItemStacked`), `InvManipulationBehaviour`. Packet: register in
`foundation/networking/AllPackets`.

Staged `handoff/M3`: arm blockstate / models, all arm partials (base, bodies, claw, grips, cog), recipe, loot, lang.

Owner test: place arm, select depot input + chest output, items move; belt to belt; arm feeding a basin / deployer;
modes; range limit and selection outline; arm with goggles claw.
