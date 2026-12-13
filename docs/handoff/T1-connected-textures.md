# T1 - Connected textures (CT) on 26.1.2

**Goal:** Create's connected-texture system, so casings, the fluid tank, layered / pillar / cap palette stones (and
later vaults, windows, shingles) draw one continuous texture across neighbouring blocks. Visual only; no gameplay.

## Port from the Create snapshot (`$MODKIT_REF`, never the live repo)
`foundation/block/connected/*` : `CTType`, `AllCTTypes`, `CTSpriteShiftEntry`, `CTSpriteShifter`,
`ConnectedTextureBehaviour` (+ `Base`), `SimpleCTBehaviour`, `HorizontalCTBehaviour`, `RotatedPillarCTBehaviour`,
`GlassPaneCTBehaviour` (needed later for windows; port it if it costs little), and the CT-related entries of
`AllSpriteShifts` (casings, fluid tank, palette cap / layered / pillar). Skip `CTModel` (Create's one is a 1.21
`BakedModelWrapper`); write the 26.1.2 model below instead. Create assigns behaviours through Registrate
(`.onRegister(connectedTextures(...))`, `CreateRegistrate.casingConnectivity`): replace that with one client-side
table block -> behaviour.

## The 26.1.2 model hook (the real work)
- **Use the port's own pattern:** `foundation/model/TiledBlockStateModel.java` is already a NeoForge
  `DelegateBlockStateModel` that rewrites quad UVs from the world position, installed for chosen blocks in
  `CreateClient.wrapTiledModels` (`ModelEvent.ModifyBakingResult`). Write `CTBlockStateModel` the same way: in
  `collectParts(BlockAndTintGetter, BlockPos, BlockState, RandomSource, List<BlockStateModelPart>)` compute the CT
  index per face (`ConnectedTextureBehaviour.buildContext` + `CTType.getTextureIndex`), then replace each quad's UVs
  whose sprite is the shift's original with `CTSpriteShiftEntry.getTargetU/V(u, index)`.
- **Reference for the 26.1 model API** (Fabric port, read-only: its own changes are CC0, its Catnip / Ponder parts MIT):
  `https://github.com/ZurrTum/Create-Fly/tree/26.1` ->
  `src/client/java/com/zurrtum/create/client/infrastructure/model/CTModel.java` (quad rebuild with
  `QuadCollection.Builder`, `UVPair.pack/unpack`, `BakedQuad.packedUV0..3`, culled vs unculled faces, occluded
  faces skipped with `Block.shouldRenderFace`), `foundation/model/BakedModelHelper.java` (`replaceBakedQuadUV`),
  `foundation/block/connected/*` (same classes on 26.1), `AllModels.java` (which blocks get which behaviour).
  Their `addPartsWithInfo` / `FabricBlockState.getAppearance` are Fabric APIs: on NeoForge use `collectParts(level,
  pos, ...)` (above) and `BlockState.getAppearance(level, pos, face, queryState, queryPos)` (NeoForge
  `IBlockStateExtension`; check with `modkit api IBlockStateExtension --grep getAppearance`).
- The CT model reads neighbours, so it must not be cached by geometry key (TiledBlockStateModel's javadoc explains).
- Sprites: the `*_connected` textures must be in the block atlas. Block atlas sprites come from models / the atlas
  source list: add them through `assets/minecraft/atlases/blocks.json` (directory or single sources) if no model
  references them. Check how 26.1.2 loads atlases (`modkit api SpriteSourceList`, or grep `atlases` in the MC
  sources) before choosing.

## Staged files
`handoff/T1/`: Create's `_connected` textures for andesite / copper casing, fluid tank (side / top / inner) and the
palette cap / layered / pillar sets (brass casing and the encased cog sides are already in the repo).
Install: `python3 tools/modkit/modkit.py install handoff/T1 --rm`.

## Wire it to (first batch)
Andesite, copper, brass casings (omni), encased cogwheel sides (vertical / horizontal shifts, as in Create), the
palette layered (horizontal), pillar (rotated pillar) and cap blocks, the fluid tank (rectangle; Create drives
the tank's CT from the multiblock size, see Create's `FluidTankCTBehaviour` and Fly's `FluidTankModel`).
Leave out: framed glass / windows / shingles (not ported), railway / creative casings.

## Checks / docs
`modkit check`; CHANGELOG "Connected textures (T1)"; README: remove "Not yet: connected textures" notes (fluid tank,
palettes) and add a row; add the hook pattern to `docs/PORTING_NOTES.md` (Rendering).

## Owner test list
A 3x3 wall of andesite / copper / brass casing shows one frame around the whole wall; single blocks unchanged;
layered and pillar stones connect vertically / along the axis; a 2x2x3 fluid tank shows one frame per side; no
missing-texture purple; performance with a few hundred casings.
