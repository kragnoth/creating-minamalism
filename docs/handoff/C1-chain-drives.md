# C1 - Encased chain drive and adjustable chain gearshift

**Goal:** Create's encased chain drive (a line of these passes rotation sideways, 1:1, along the chain) and the
adjustable chain gearshift (a chain drive that, powered by redstone, doubles speed or halves it by signal strength).

## Port from the Create snapshot
`content/kinetics/chainDrive/`: `ChainDriveBlock` (part property, connection logic), `ChainGearshiftBlock`,
`ChainGearshiftBlockEntity`. Skip `ChainDriveGenerator` (datagen; the generated blockstates are staged).
Create's `RotationPropagator` lines 84-86 (`ChainDriveBlock.areBlocksConnected` /
`getRotationSpeedModifier`) go into the port's `content/kinetics/RotationPropagator.java` where it says
"Attached Encased Belts (chain drives) - not ported yet"; update its class javadoc (line ~28) too.

## Templates in the repo
- Block / BE: `content/kinetics/transmission/GearshiftBlock.java` + `SplitShaftBlockEntity.java` (redstone-driven
  modifier, re-propagation on change), `content/kinetics/simpleRelays/encased/EncasedShaftBlock.java`.
- The encased chain drive uses Create's `ENCASED_SHAFT` block entity type: add it to the port's
  `AllBlockEntityTypes.ENCASED_SHAFT` set (renderer `EncasedShaftRenderer` draws the shaft). The gearshift gets its
  own type `ADJUSTABLE_CHAIN_GEARSHIFT` with the same renderer.
- Neighbour updates on 26.1.2 go through `updateShape` (PORTING_NOTES "Blocks").

## Registration / data
`AllBlocks.ENCASED_CHAIN_DRIVE` (stone, `noOcclusion`, `MapColor.PODZOL`), `ADJUSTABLE_CHAIN_GEARSHIFT`
(`MapColor.NETHER`), both stress impact 0 (`AllConfigs.DEFAULT_IMPACTS`), items, creative tab, axe + pickaxe tags,
encasing: none. Staged in `handoff/C1/`: blockstates (Create's generated multiparts), all part models, item models +
definitions, loot, recipes (`encased_chain_drive`, `encased_chain_drive_from_zinc`, `adjustable_chain_gearshift`),
lang. Install: `modkit install handoff/C1 --rm`.

**Open question for the owner (don't decide alone):** gear slipping. Recommended: chain drives are not a mesh
(like gearshift / clutch, see that CHANGELOG entry); list it under "Open questions".

## Checks / docs
`modkit check`; CHANGELOG "Chain drives (C1)"; README row.

## Owner test list
A row of chain drives carries rotation sideways in both directions; vertical and horizontal chains; the end / middle
models connect; the gearshift unpowered = 1:1, powered = speed change per Create (check with a speedometer);
redstone changes re-propagate without a crash; breaking a middle block splits the chain.
