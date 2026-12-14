# Catnip replacements (`foundation.lib`)

Create 6 depends on Catnip (shipped inside the Ponder jar) for maths, data types, animation, rendering, GUI,
networking and more. Catnip is not ported. The port uses its own replacements instead, written for
26.1.2 / NeoForge 26.1.2. They keep **Catnip's class and method names**, so Create code ports with an import
rewrite instead of a redesign.

- `com.simibubi.create.foundation.lib` holds the replacements. They come from two sources:
  - Some are small classes adapted from Create Fly's Catnip-derived 26.1 code. That code is MIT (Catnip) and CC0
    (Create Fly's changes). Each adapted file names its origin, and the MIT text is in
    `licenses/Catnip-Ponder-LICENSE`.
  - The rest are written for this port from what Create's call sites need.
- Helpers that existed before `foundation.lib` stay where they were. Their old static methods now delegate to it,
  so existing call sites are unchanged.
- `tools/port_imports.py FILE_OR_DIR` handles imports when porting a Create file:
  - It rewrites `net.createmod.catnip.*` imports (and Flywheel `PartialModel`) to ours.
  - It reports imports with no replacement as `missing`.
  - It reports calls to members our classes lack as `unknown member`.
  - Run it first, then fill the gaps.

## Mapping

| Catnip / Flywheel | Port | Notes |
|---|---|---|
| `math.AngleHelper` | `foundation.lib.math.AngleHelper` | Adapted, same API |
| `math.VecHelper` | `foundation.lib.math.VecHelper` | Adapted, same API |
| `math.VoxelShaper` | `foundation.lib.math.VoxelShaper` | Adapted. Existing blocks still use hand-written `AllShapes` |
| `math.Pointing` | `foundation.lib.math.Pointing` | Adapted, same API (steam engine value box) |
| `math.BlockFace` | `foundation.lib.math.BlockFace` | Adapted. No `serializeNBT`/`fromNBT`: use `BlockFace.CODEC` with `ValueOutput.store` |
| `data.Couple`, `data.Pair` | `foundation.lib.data.*` | Adapted. No `ListTag` `serializeEach`/`deserializeEach`: use `Couple.codec(...)` |
| `data.Iterate` | `foundation.utility.Iterate` | Pre-existing subset |
| `animation.LerpedFloat` | `foundation.lib.animation.LerpedFloat` | Adapted, same API (`ValueOutput`/`ValueInput` read/write) |
| `animation.AnimationTickHolder` | `foundation.lib.animation.AnimationTickHolder` | Client only. Ticked from `CreateClient` on `ClientTickEvent.Post`, reset on logout. No Ponder or wrapped-level branches |
| `theme.Color` | `foundation.lib.theme.Color` | Adapted, same API |
| `render.SuperByteBuffer` | `foundation.lib.render.SuperByteBuffer` | White-room, 26.1.2-native. See below |
| `render.CachedBuffers` | `foundation.lib.render.CachedBuffers` | White-room. `block`, `partial`, `partialFacing`, `rotateToFace`. Takes `AllPartialModels.Partial` / `DirectionalPartial` |
| `render.SpriteShiftEntry`, `render.SpriteShifter` | `foundation.lib.render.*` | White-room, same API. Sprites resolve lazily from the block atlas and re-resolve after a reload |
| Create / Catnip `ItemHelper` (`canItemStackAmountsStack`, `addToList`) | `foundation.item.ItemHelper` | Adds `dropContents` for transfer-API handlers |
| `lang.LangBuilder` | `foundation.utility.LangBuilder` / `CreateLang` | Pre-existing subset |
| `placement.*` | `foundation.placement.*` | Pre-existing |
| `lang.FontHelper.Palette` | `foundation.lib.lang.FontHelper.Palette` | White-room record (primary / highlight `Style`), same constants. Wrapping is `TooltipHelper.cutStringTextComponent` (by character count, highlights run across words) |
| `levelWrappers.WrappedLevel` | `foundation.lib.levelWrappers.WrappedLevel` | From Create-Fly's 26.1.2 Catnip (MIT). NeoForge `dragonParts` signature; `addFreshEntity` does not re-home the entity |
| Flywheel `PartialModel` | `AllPartialModels.Partial` / `DirectionalPartial` | NeoForge standalone models. Directional ones are rotated at bake time. Addons: `Partial.of(id)` (= `PartialModel.of`, call before models register) |
| `net.*` packets | NeoForge payloads in `foundation.networking.AllPackets` | Records with `StreamCodec`s |
| `nbt.NBTHelper` | `foundation.lib.nbt.NBTHelper` | Adapted, Catnip names. Adds `ValueInput`/`ValueOutput` overloads (`readEnum`, `writeEnum`, `readBlockPos`, `putMarker`); `writeItemList`/`readItemList` on `ItemStack.OPTIONAL_CODEC` |
| `lang.Lang` | `foundation.utility.Lang` | Adapted (`asId`, `nonPluralId`, `builder`) |
| `platform.CatnipServices` | `foundation.lib.platform.CatnipServices` | White-room: `PLATFORM.getEnv().isClient()/isServer()`, `PLATFORM.isDevelopmentEnvironment()` on FMLEnvironment |
| Flywheel `lib.transform.*` (`TransformStack`, `PoseTransformStack`, `Translate`, `Rotate`, `Scale`, `Affine`, `Transform`) | `foundation.lib.transform.*` | Adapted (Flywheel MIT, `licenses/Flywheel-LICENSE`). `TransformStack.of(poseStack)` wraps the stack; same fluent API (`center`, `rotateYDegrees`, `nudge`...) |
| `codecs.stream.CatnipStreamCodecs`, `CatnipStreamCodecBuilders` | `foundation.lib.codecs.*` | Adapted. Fly dropped `VEC3`, `VEC3I`, `ROTATION`; added back |
| `outliner.Outliner` (+ `Outline.OutlineParams`) | `foundation.lib.outliner.Outliner` | Same API as Catnip. **Only `showAABB` draws** (M3 arm selection: 12 vanilla edge lines, fixed 3 px, colour only, `ttl` ticks; `tickOutlines()` and `submit(event)` from `CreateClient`). Lines, chasing boxes, clusters and items are still no-ops until the real renderer is ported |
| `net.base.*PacketPayload` | none (imports deleted by rule `catnip_packet_base_imports`) | Port packets are NeoForge `CustomPacketPayload` records with a static `handle(packet, IPayloadContext)`, registered in `AllPackets` |
| `gui.AbstractSimiScreen`, `gui.TickableGuiEventListener`, `gui.widget.AbstractSimiWidget`, `gui.element.ScreenElement` | `foundation.lib.gui.*` | Adapted from Create Fly's 26.1 code (M4). The screen keeps its own renderable list (vanilla's is private); widgets draw their tooltip in `extractWidgetRenderState` (vanilla's `extractRenderState` is final). No ponder (`NavigatableSimiScreen`), no `GuiGameElement` (use `GuiGraphicsExtractor.item` with a scaled pose). `AllIcons` implements `ScreenElement` |
| `gui.ScreenOpener` | none | Open screens with `Minecraft.getInstance().setScreen(..)` from a client-only static method (see `SequencedGearshiftScreen.open`) |
| `gui.*` (rest), `levelWrappers.*` | Not yet | Added when the first ported feature needs them |

## SuperByteBuffer

Create's fluent use reads the same in the port:

```java
CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, facing)
    .rotateCentered(angle, axis)
    .light(light)
    .submit(poseStack, collector);           // or .renderInto(pose, vertexConsumer)
```

How it works underneath:
- **No geometry is built.** A buffer wraps the baked quads (shared through `CachedBuffers`) plus a transform stack.
- **Submitting.** `submit` folds the transform into the pose. It then hands a small immutable snapshot (quads,
  colour, light, overlay, UV shift, and optional per-vertex level light) to `SubmitNodeCollector.submitCustomGeometry`.
- **Vertices.** The snapshot writes vertices exactly like vanilla's `VertexConsumer.putBakedQuad`. Create's UV
  shift is applied between unpacking and writing each UV.
- **Reset.** Submitting resets the buffer, as Catnip does, so one cached buffer serves every block entity in a
  frame.
- **Render type.** The default is `Sheets.cutoutBlockSheet()`, the same one the port's `submitBlockModel` calls use.

Differences from Catnip:
- No async build or pooling (Create Fly's design). It is not needed when no geometry is copied.
- `disableDiffuse()` is accepted but has no effect. 26.1.2 lights block-entity geometry in the shader from its
  normals; Catnip shaded it on the CPU.
- Quad tint indices are ignored, as in Catnip when no colour is set.
- `useLevelLight(level[, toWorld])` samples light per vertex when submitted. It takes the max with `light(...)`.

Existing renderers (`KineticBlockEntityRenderer.submitPart` / `submitPartial`) are unchanged. New ports (the belt
first) use `SuperByteBuffer`. Old renderers can move over when they are next touched.
