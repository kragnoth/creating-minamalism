# B2 - Brass funnel and brass belt funnel

**Goal:** Create's brass funnel and brass belt funnel: the andesite funnel plus a filter slot (item filter with
amount). Needs B1 (brass ingot, block texture). All assets and data are staged in `handoff/B2/`.

The andesite funnel landed in 6.9.0 (commit `cb5a68e`, see `git show --stat cb5a68e`) and its block entity
already has Create's filter and amount logic, switched off by one method. Read
`src/main/java/com/simibubi/create/content/logistics/funnel/` first (all files, mainly `FunnelBlockEntity` and
`AndesiteFunnelBlock`).

## 1. Install the staged files

Run the install block from `docs/handoff/README.md` with `<ID>` = `B2`. That adds the `brass_funnel` and
`brass_belt_funnel` blockstates, their 16 block models (already with `render_type` cutout), the item model +
`items/brass_funnel.json`, the five `textures/block/funnel/brass_funnel_*.png` not yet in the repo, both loot
tables (the belt funnel drops the brass funnel), the recipe, and the lang keys.

**Recipe:** `data/create/recipe/crafting/logistics/brass_funnel.json` is Create's (electron tube + brass ingot +
dried kelp). The port has no electron tube yet, so that recipe fails to load (logged, harmless, the funnel is just
uncraftable). Owner decision: leave it as is and test with `/give` until the electron tube is ported. Note it
under "not ported yet" in your CHANGELOG entry; it is not an open question.

## 2. Code

1. New `content/logistics/funnel/BrassFunnelBlock.java`, a copy of `AndesiteFunnelBlock` with
   `AllBlocks.BRASS_BELT_FUNNEL` in `getEquivalentBeltFunnel`, javadoc
   `/** Port of Create's BrassFunnelBlock: the filtering funnel; its belt funnel is the brass belt funnel. */`.
2. `FunnelBlockEntity.supportsFiltering()`: replace `return false;` with Create's check and fix its javadoc:
   ```java
   BlockState blockState = getBlockState();
   return blockState.is(AllBlocks.BRASS_BELT_FUNNEL.get()) || blockState.is(AllBlocks.BRASS_FUNNEL.get());
   ```
   (add `import com.simibubi.create.AllBlocks;` if missing).
3. `AllBlocks.java`, right after `ANDESITE_BELT_FUNNEL`:
   ```java
   public static final DeferredBlock<BrassFunnelBlock> BRASS_FUNNEL = BLOCKS.registerBlock("brass_funnel",
       BrassFunnelBlock::new, p -> stone(p).mapColor(MapColor.TERRACOTTA_YELLOW)
           .noOcclusion());

   public static final DeferredBlock<BeltFunnelBlock> BRASS_BELT_FUNNEL = BLOCKS.registerBlock("brass_belt_funnel",
       p -> new BeltFunnelBlock(BRASS_FUNNEL, p), p -> stone(p).mapColor(MapColor.TERRACOTTA_YELLOW)
           .noOcclusion());
   ```
   plus the `BrassFunnelBlock` import (imports are sorted in groups; put it with the other funnel import).
4. `AllBlockEntityTypes.FUNNEL`: add `AllBlocks.BRASS_FUNNEL.get(), AllBlocks.BRASS_BELT_FUNNEL.get()` to its
   `Set.of(...)`.
5. `AllItems.java`: `BRASS_FUNNEL` as a `FunnelItem`, copied from `ANDESITE_FUNNEL`. No item for the belt funnel.
6. `AllCreativeModeTabs.java`: `AllItems.BRASS_FUNNEL` right after `AllItems.ANDESITE_FUNNEL`.
7. `data/minecraft/tags/block/mineable/pickaxe.json`: add `create:brass_funnel`, `create:brass_belt_funnel`.

Nothing else in Java changes. The filter slot is drawn and clicked by the shared `FilteringBehaviour` /
`FilteringRenderer` (the basin's recipe filter uses the same pair). `FunnelFilterSlotPositioning` is already ported.

## 3. Checks, docs, push

- AGENT_GUIDE section 6 checks clean; `handoff/B2` removed.
- CHANGELOG "Brass funnel (B2)" (recipe waits for the electron tube). README: in the "Andesite Funnel" row replace
  "No filtering (brass funnels not ported)" with "Filtering: see Brass Funnel", and add a "Brass Funnel" row:
  "Create's brass funnel: the andesite funnel with an item filter and an extraction amount (scroll on the filter
  slot). Not craftable yet (needs the electron tube)."
- Commit and push the branch.

## Owner test list

`/give @s create:brass_funnel`. Brass funnel on a chest, extracting, filter set to one item; set an amount
(exactly / up to) by scrolling; brass belt funnel on a belt only takes the filtered item; filter on a depot's belt
funnel; the filter item drops when the funnel is broken.
