# L3 progress

Read `docs/handoff/STAGED.md`, then `README.md`. Update this file and push after every step.

Depends on: -. Branch: `stage/L3`.

## Steps

- [x] 1. Link block + BE + frequency slots
- [x] 2. Network handler (as in Create: not saved; links join when their block entity loads)

## Next step

Done: owner test, then merge.

## Notes for the next agent

- Anchors: the CHUTE registrations (AllBlocks / AllItems / AllBlockEntityTypes / creative tab), ELECTRON_TUBE (transmitter
  item + tab), AllShapes' M4 comment, AllConfigs VAULT_CAPACITY / defaultExtractionTimer(), Create's TORQUE_PROPAGATOR
  lines, CreateClient's BASIN renderer line.
- `FilteringRenderer.customZOffset` made public (one `replace`): the frequency items use the same thin-item nudge.
- `LinkHandler` / `LinkRenderer` subscribe themselves (game bus / client); `Create.REDSTONE_LINK_NETWORK_HANDLER` is
  in Create.java because later jobs (L4 controllers, C11 contacts, T3 schedules) use it there.
- `ValueBoxTransform.Dual.makeSlots` returns Mojang's `Pair` in the port (Create: commons-lang3).
- The `RedstoneLinkGenerator` (datagen blockstates) is not ported: the blockstate JSON is staged.

## Finished: apply output, differences from Create, owner test list

apply: `30 added, 21 edited, 0 conflict(s)`; second run `51 already there`; compileJava 0 errors; `modkit check` at the
baseline (380 asset / 1 lang / 0 traps).

Differences from Create:
- Not yet: clipboard copy of frequencies (L7), factory panel power (P5), linked controller pass-through (L4),
  schematic safe-NBT.
- Hover boxes: only the slot under the cursor gets an outline (the port's FilteringRenderer does the same).
- Losing the block behind breaks the link through `updateShape` (26.1.2 `neighborChanged` has no `fromPos`).

Owner test:
1. Craft or take a redstone link and a transmitter from the creative tab; place two links on blocks (wall, floor, ceiling).
2. Hover a link: the slot under the cursor is outlined, the tip shows "Frequency #1 / #2".
3. Right-click both slots of each link with the same items (e.g. dirt + stone): the items show in the slots.
4. Shift-right-click (or wrench) one link to make it a receiver (antenna model changes).
5. Lever next to the transmitter: the receiver turns on and powers redstone dust / a lamp next to it; lever off: off.
6. Different frequency items on the receiver: it no longer reacts. Empty hand on a slot clears it.
7. Break the block a link sits on: the link drops. Save, quit, reload: frequencies and the powered state are kept.
