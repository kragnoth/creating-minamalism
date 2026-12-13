# V1 - Item vault

**Goal:** Create's item vault: a multiblock storage block (up to 3x3 wide, any length, horizontal or vertical) whose
blocks share one inventory, exposed as an item capability on every block (hoppers, funnels, chutes, belts).

## Port from the Create snapshot
`content/logistics/vault/`: `ItemVaultBlock`, `ItemVaultBlockEntity`, `ItemVaultItem` (multi-place),
`ItemVaultCTBehaviour` (T1 is merged: extend `ConnectedTextureBehaviour.Base` as in Create, add the vault's
`AllSpriteShifts.vault(...)` entries, and register it in the client table `AllCTBehaviours` with `ct(...)`; see
`docs/PORTING_NOTES.md` Rendering). Skip `ItemVaultMountedStorage(Type)` (contraptions), packager `InventoryIdentifier`, symmetry wand
references, `CART_ASSEMBLER` checks.

## Templates in the repo
- Multiblock: `content/fluids/tank/FluidTankBlockEntity.java`, `FluidTankBlock.java`, `FluidTankItem.java`; shared
  `api/connectivity/ConnectivityHandler.java`, `foundation/blockEntity/IMultiBlockEntityContainer.java` (has an
  `Inventory` variant). The tank's removal / split in `preRemoveSideEffects` is the pattern to copy.
- Inventory on the transfer API: Create's `ItemStackHandler` per block + `SameSizeCombinedInvWrapper` ->
  `ItemStacksResourceHandler` per block (capacity `vaultCapacity` stacks) and NeoForge's `CombinedResourceHandler`
  over the controller's members (`modkit api CombinedResourceHandler`). Capability registration like
  `FluidTankBlockEntity.registerCapabilities`; every member block returns the controller's combined handler.
- Item version tracking (`VersionedInventoryWrapper`) is not ported: leave it out (see
  `VersionedInventoryTrackerBehaviour` javadoc).
- Comparator output: the port's `ItemHelper.calcRedstoneFromInventory` (transfer API) already exists.

## Registration / data
`AllBlocks.ITEM_VAULT` (Create: `SharedProperties::softMetal` = gold block properties, as the port's chute spells
out; `MapColor.TERRACOTTA_BLUE`, `SoundType.NETHERITE_BLOCK`, explosion resistance 1200, pickaxe only), `AllBlockEntityTypes.ITEM_VAULT`,
`AllItems.ITEM_VAULT` (`ItemVaultItem`), creative tab, config `logistics.vaultCapacity` (20, 1-2048) in
`AllConfigs`, pickaxe tag. Staged in `handoff/V1/`: blockstate, model, item model + definition, all vault textures
(small / medium / large for the CT), loot, recipe, lang. Install: `modkit install handoff/V1 --rm`.

## Checks / docs
`modkit check`; CHANGELOG "Item vault (V1)"; README row.

## Owner test list
Place vaults side by side: they join (up to 3 wide), one shared inventory of 20 stacks per block; hopper in / out on
any block; funnel and chute in / out; break one block of a multiblock: the rest keeps its share, the broken block's
items drop; wrench rotates a lone vault; comparator reads fill level; save / reload keeps contents.
