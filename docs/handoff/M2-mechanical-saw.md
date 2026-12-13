# M2 - Mechanical saw (stationary)

**Goal:** the saw as a block: cuts items on a belt / depot / thrown in (new recipe type `create:cutting`, plus
stonecutting recipes, filter picks one), and fells the tree / breaks the block in front of it (horizontal saw).

Port (snapshot): `content/kinetics/saw/` `SawBlock`, `SawBlockEntity`, `SawFilterSlot`, `SawRenderer`,
`CuttingRecipe`, `TreeCutter`; `content/kinetics/base/BlockBreakingKineticBlockEntity`,
`foundation/utility/AbstractBlockBreakQueue`. Skip `SawMovementBehaviour`, `SawActorVisual`, `SawVisual`,
`DrillBlock` refs, `VirtualRenderWorld` (contraptions / ponder). `scope/M2.txt` lists everything.

Recipe type: register `create:cutting` like the port's other processing recipes (`AllRecipeTypes`,
`ProcessingRecipe` / params pattern, e.g. milling), add it to the client recipe sync in `Create.onDatapackSync`, and a
JEI category (`compat/jei/CreateJEI` + `ProcessingCategory`; Create also shows wood cutting / stonecutting
"via saw": keep it simple, cutting category + saw as stonecutting catalyst). Belt / depot processing:
copy the press / deployer belt callbacks (`content/kinetics/press/BeltPressingCallbacks`,
`content/kinetics/deployer/BeltDeployerCallbacks`).

Staged `handoff/M2`: saw blockstate / models / blade partials, 32 cutting recipes (port format), saw recipe, loot, lang.

Owner test: logs on a belt under a saw -> stripped logs -> planks; stone on a depot -> filtered stonecutting result;
horizontal saw fells a whole tree (drops) and breaks a block in front; reversed speed blade model; JEI cutting
category.
