# B2 - Brass funnel and brass belt funnel

**Goal:** Create's brass funnel and brass belt funnel: the andesite funnel plus a filter slot (item filter with
amount). Needs B1 (brass ingot / casing items exist).

**Everything is already there except the blocks.** The andesite funnel landed in 6.9.0 and its block entity
already has the filter and amount logic; it is switched off by one method. Read these first:
- `src/main/java/com/simibubi/create/content/logistics/funnel/` (all files, especially `FunnelBlockEntity` and
  `AndesiteFunnelBlock`)
- CHANGELOG entry "Andesite funnels and chutes (6.9.0)"
- Create's `CREATE/.../content/logistics/funnel/BrassFunnelBlock.java` (24 lines) and `FunnelBlockEntity`
  `supportsFiltering()`

## Code changes

1. New `content/logistics/funnel/BrassFunnelBlock.java`: copy `AndesiteFunnelBlock`, return
   `AllBlocks.BRASS_BELT_FUNNEL` in `getEquivalentBeltFunnel`. Javadoc "Port of Create's BrassFunnelBlock".
2. `FunnelBlockEntity.supportsFiltering()`: replace the `return false` with Create's check:
   ```java
   BlockState blockState = getBlockState();
   return blockState.is(AllBlocks.BRASS_BELT_FUNNEL.get()) || blockState.is(AllBlocks.BRASS_FUNNEL.get());
   ```
   and fix its javadoc.
3. `AllBlocks.java`, next to `ANDESITE_FUNNEL` / `ANDESITE_BELT_FUNNEL`:
   - `BRASS_FUNNEL` = `new BrassFunnelBlock`, properties `stone(p).mapColor(MapColor.TERRACOTTA_YELLOW).noOcclusion()`
   - `BRASS_BELT_FUNNEL` = `new BeltFunnelBlock(BRASS_FUNNEL, p)`, same properties
4. `AllBlockEntityTypes.FUNNEL`: add both brass blocks to its `Set.of(...)`.
5. `AllItems.java`: `BRASS_FUNNEL` as a `FunnelItem` (copy `ANDESITE_FUNNEL`). No item for the belt funnel.
6. `AllCreativeModeTabs.java`: brass funnel after the andesite funnel.

Nothing else in Java should change. The filter slot is drawn and clicked by the shared `FilteringBehaviour` /
`FilteringRenderer` already (the basin uses them; look at how if you need to check).

## Data / assets

Copy from Create, same way 6.9.0 did the andesite ones (see that commit: `git show --stat <6.9.0 commit>`):
- `blockstates/brass_funnel.json`, `brass_belt_funnel.json`
- `models/block/brass_funnel_*.json`, `brass_belt_funnel_*.json` (the parents `funnel/*` and `belt_funnel/*` are
  already in the port). Add `"render_type": "minecraft:cutout"` after `"parent"` in each, like the andesite ones.
- `models/item/brass_funnel.json`, `items/brass_funnel.json`
- textures `textures/block/funnel/brass_funnel*.png` (`brass_funnel.png` is already there), `brass_block.png` if B1
  didn't add it
- loot: `brass_funnel.json`, `brass_belt_funnel.json` (belt funnel drops the brass funnel)
- recipe `crafting/logistics/brass_funnel.json` (convert to the plain-string ingredient format)
- `minecraft/tags/block/mineable/pickaxe.json`: both blocks
- lang: `block.create.brass_funnel`, `block.create.brass_belt_funnel` at the end of `en_us.json`

Check every model's textures resolve (see B1's check).

## README / CHANGELOG

CHANGELOG "Brass funnel (B2)". README: in the "Andesite Funnel" row, change "No filtering (brass funnels not
ported)" to point at a new "Brass Funnel" row: "Create's brass funnel: the andesite funnel with an item filter and
an extraction amount (scroll on the filter slot)".

## Owner test list

Brass funnel on a chest, extracting, filter set to one item; set an amount (exactly / up to); brass belt funnel on
a belt only taking the filtered item; filter on a depot's belt funnel; the filter item drops when the funnel is
broken.
