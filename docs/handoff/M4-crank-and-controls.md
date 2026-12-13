# M4 - Hand crank, valve handles, sequenced gearshift, rotation speed controller

**Goal:** the control pack: hand-powered rotation (crank, copper + 16 dyed valve handles that turn a set angle),
the sequenced gearshift (instruction screen: turn angle, turn distance, wait, await signal) and the rotation speed
controller (sets a cogwheel's RPM).

Port (snapshot): `content/kinetics/crank/` (`HandCrankBlock(Entity)`, `HandCrankRenderer`, `ValveHandleBlock(Entity)`),
`content/kinetics/transmission/sequencer/*` (block, BE, `SequencerInstructions`, `Instruction`, screen),
`content/kinetics/speedController/*`. `scope/M4.txt` lists what the crank / valve need.

Templates: generator BE = port's `content/kinetics/waterwheel` / creative motor; screens = the port has only `foundation/blockEntity/behaviour/ValueSettingsScreen`; take Create's
`AbstractSimiScreen` + `SequencedGearshiftScreen` on 26.1 from `modkit fly SequencedGearshiftScreen --show` /
`modkit fly AbstractSimiScreen --show`;
speed controller value box = `ScrollValueBehaviour` (creative motor uses one). Valve handle dyeing: Create's
shapeless dye recipes are staged.

Staged `handoff/M4`: blockstates / models / partials for crank, 17 valve handles, sequenced gearshift, speed controller,
recipes, loot, lang.

Owner test: crank turns a shaft while held (hunger cost as Create), valve handle turns a set angle; dye a valve
handle; sequenced gearshift program runs (turn 90 deg, wait, reverse) and reacts to redstone; speed controller sets
RPM of a large cogwheel on top.
