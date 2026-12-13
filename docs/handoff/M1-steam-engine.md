# M1 - Steam engine and boiler

**Goal:** survival power. A fluid tank with water and heaters under it becomes a boiler; steam engines on its sides
drive a powered shaft; gauge on the tank shows the boiler level. Create's numbers exactly.

Port (snapshot): `content/kinetics/steamEngine/` (`PoweredShaftBlock(Entity)`, `SteamEngineBlock(Entity)`,
`SteamEngineRenderer`, `SteamEngineValueBox`, `SteamJetParticle(Data)`), `content/fluids/tank/BoilerData`,
`BoilerHeaters`, `api/boiler/BoilerHeater` (+ the minimal registry it needs; use a plain map or the port's
`api/registry` pattern, not Create's `SimpleRegistry` if that drags more in). Re-add the boiler parts of
`FluidTankBlockEntity` (the port removed them: see its javadoc and the 6.8.0 entry in the changelog archive) and the
tank's boiler goggle tooltip. Heaters: blaze burner (port's `BlazeBurnerBlock` heat levels), passive heaters as in
Create (data tag `create:passive_boiler_heaters`). Skip: steam whistles (decoration, later), Flywheel visuals.
Needs M0 (`ScrollOptionBehaviour` on the engine). Full dependency list: `scope/M1.txt`.

Templates: kinetic BE / renderer = any port kinetic (`content/kinetics/press`); generated speed source =
`content/kinetics/waterwheel` (the port's water wheel is a `GeneratingKineticBlockEntity`); particles = port's
`AllParticleTypes` (fan air flow particle). Staged `handoff/M1`: steam engine + powered shaft blockstates / models,
partials (piston, linkage, shaft connector, gauge, dial), recipe, loot, lang.

Owner test: 1-block tank + water + blaze burner + engine -> powered shaft turns, stress capacity per Create; bigger
tank / more heat / more engines -> boiler levels; gauge dial; no water -> stops; goggles tooltip on the tank.
