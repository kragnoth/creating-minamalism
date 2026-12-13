# M0 - Shared pieces for the machines wave (do first, small)

**Goal:** the shared classes M1, M3, M4, M6 all need, ported once so the parallel tasks don't collide.

Port (Create snapshot; for the 26.1 GUI / render calls use `modkit fly <Name> --show`, Create-Fly has them on 26.1.2):
- `foundation/gui/AllIcons` (icon sheet `textures/gui/icons.png`, staged) and its icon rendering (value boxes draw
  option icons). Port's GUI textures pattern: `foundation/gui/AllGuiTextures.java`.
- `foundation/blockEntity/behaviour/scrollValue/INamedIconOptions`, `ScrollOptionBehaviour` (enum options on a
  value box; extends the port's `ScrollValueBehaviour`), plus whatever `ScrollValueRenderer` needs to draw an icon
  option (Create's `ScrollValueRenderer` / Fly's).
- `foundation/networking/BlockEntityConfigurationPacket`, `BlockEntityDataPacket` (generic BE packets), registered
  like the port's `ValueSettingsPacket` in `foundation/networking/AllPackets.java`.

Install `handoff/M0` (`modkit install handoff/M0 --rm`). No blocks. Check, CHANGELOG "Shared UI / packets (M0)".
Owner test: nothing visible yet beyond "it still runs"; M1 / M3 / M6 use it.
