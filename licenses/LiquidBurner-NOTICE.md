# Liquid Burner notice

The blaze burner's liquid fuel (a fuel tank on the burner, fuel fluids chosen by tags and by burn / superheat times, the
burning rules) is adapted from the **Liquid Burner** addon by **Ferri_Arnus**
(https://www.curseforge.com/minecraft/mc-mods/liquid-burner, source: the LiquidBurner repository), released under the
**GNU Lesser General Public License v3** (LGPL-3.0).

What was taken from it: the behaviour and the rules (1000 mB tank, 1000 ticks of special fuel and 1600 ticks of
regular fuel for the tag fluids, the refusal rules, the burn / superheat time pair of its `liquidburning` recipe, lava
as a 20000 tick fuel, the `blazing_blood` special fuel entry), and the shape of its tag names.

What is new here: the code. It is written for NeoForge 26.1.2 inside `BlazeBurnerBlockEntity`
(`com.simibubi.create.content.processing.burner`), `api/data/datamaps/BlazeBurnerFluidFuel` and `api/registry/CreateDataMaps`, uses
the transfer API and a data map instead of a mixin, a Forge capability and a recipe type, and none of the addon's source
files are included.

Because the behaviour and data design come from an LGPL-3.0 work, treat the liquid fuel parts as derived from it: keep
this notice, and if you change the licensing of the repository, check with the original author. The LGPL-3.0 text is in
the addon's repository (LICENSE.txt).
