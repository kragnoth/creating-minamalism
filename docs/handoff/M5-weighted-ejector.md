# M5 - Weighted ejector

**Goal:** Create's weighted ejector: launches items (and entities standing on it) to a target block chosen with the
item, landing on depots / belts / ejectors or the ground.

Port (snapshot): `content/logistics/depot/` `EjectorBlock`, `EjectorBlockEntity`, `EjectorItem`, `EjectorRenderer`,
`EjectorTargetHandler` (client targeting + arc preview), packets `EjectorPlacementPacket`, `EjectorTriggerPacket`,
`EjectorElytraPacket`; `foundation/networking/BlockEntityConfigurationPacket` (or from M0 if merged first). Skip
`EjectorAwardPacket` (advancements), `EjectorVisual`. `scope/M5.txt`.

Templates: the port's depot (`DepotBehaviour`, `DepotBlockEntity`: the ejector holds items with the same behaviour),
`content/kinetics/base/ShaftRenderer` (port the 17-line class if missing), packets in `AllPackets`. Arc preview
outlines: `modkit fly EjectorTargetHandler --show`.

Staged `handoff/M5`: ejector blockstate / model / top partial, recipe, loot, lang.

Owner test: target a depot 5 blocks away, item lands on it; chain of ejectors; launching the player; redstone lock;
max stack setting; items on a belt into the ejector.
