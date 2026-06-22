# MC 26.x API facts — confirmed, don't re-derive

MC 26.x renamed/reshaped a lot vs. older versions. Everything below was verified with javap against
the real jars (workflow in `CLAUDE.md`). Add new findings here once confirmed.

## Server-side / general

- Day/night: `Level.isNight()` is gone. Use `level.getOverworldClockTime() % 24000L >= 13000L`.
- `MobEffects.*` are `Holder<MobEffect>` (not ResourceKey). Names are `SLOWNESS`/`SPEED`, not
  `MOVEMENT_SLOWDOWN`/`MOVEMENT_SPEED`. Pass directly to `MobEffectInstance(holder, ticks, amp)`.
- Attributes: register with `Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, id,
  RangedAttribute(descId, def, min, max))`. Returns `Holder.Reference<RangedAttribute>` — cast to
  `Holder<Attribute>` (unchecked, safe).
- Adding a custom attribute to players: mixin `@Inject` at `Player.createAttributes()` RETURN,
  `cir.getReturnValue().add(holder)`. `FabricDefaultAttributeRegistry.register` does `Map.put`
  (REPLACES the supplier) — do not use it for vanilla entities.
- From a Kotlin `object`, Java sees `Foo.INSTANCE.getBar()`; a Kotlin `val bar` → `getBar()`.
- Monotonic tick count: `serverLevel.server.tickCount` (no `Level.getGameTime()` in 26.x).
- `CommandSourceStack.level` is already `ServerLevel` — no cast/null-check needed.

## Blocks & block entities

- Blocks register like items: `Properties.of()...setId(ResourceKey<Block>)` **before**
  `Registry.register(BuiltInRegistries.BLOCK, key, block)`. The `BlockItem(block,
  Item.Properties().setId(itemKey))` is a separate registration into `BuiltInRegistries.ITEM`.
- For a block with a BE, implement `EntityBlock` directly on a plain `Block` and override
  `newBlockEntity`. Do **not** extend `BaseEntityBlock` for a normally-modelled block — it forces a
  `codec()` override and renders INVISIBLE (that's for BER-only blocks).
- Build the `BlockEntityType` with Fabric's `FabricBlockEntityTypeBuilder.create({ pos, state ->
  … }, block).build()` → register into `BuiltInRegistries.BLOCK_ENTITY_TYPE` (vanilla
  `BlockEntityType$Builder` is not exposed). Kotlin SAM-converts the lambda to its `Factory`.
- BE persistence is `saveAdditional(ValueOutput)` / `loadAdditional(ValueInput)` in 26.x — not
  `CompoundTag`.
- Creative tab: vanilla `CreativeModeTab.builder(Row.TOP, 0).title(Component).icon{ItemStack}
  .displayItems{params,out -> out.accept(itemLike)}.build()` → register into
  `BuiltInRegistries.CREATIVE_MODE_TAB` (`Registries.CREATIVE_MODE_TAB` key). `FabricItemGroup` is
  not on the LSP classpath; vanilla builder works fine.
- `Level.levelEvent(id, pos, data)` for the bonemeal/plant-growth effect
  (`LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH` = 1505, in `net.minecraft.world.level.block.LevelEvent`):
  **`data` is the particle COUNT** — pass `15` like the vanilla `BoneMealItem`; `0` spawns nothing
  (the growth still happens, it just looks/sounds silent). Server-side it broadcasts the packet to
  nearby clients; the block-model textures of cube blocks come from `lethe:block/<name>` by convention.
- Item models moved to `assets/<ns>/items/<name>.json` (`{"model":{"type":"minecraft:model","model":…}}`),
  not `models/item/`. `BlockModelGenerators.createTrivialCube` emits all three (blockstate + block
  model + this item def) into `src/main/generated` via Fabric datagen.
- **Kotlin gotcha:** any Fabric package whose path contains the segment `object`
  (`net.fabricmc.fabric.api.object.builder…`) must be backtick-escaped in the import — `object` is a
  Kotlin keyword: `import net.fabricmc.fabric.api.`object`.builder.v1.block.entity.…`.

## Client GUI — retained mode

- A `Screen` overrides `extractRenderState(GuiGraphicsExtractor, mx, my, partialTick)` (no
  immediate-mode `render`); it runs every frame.
- `GuiGraphicsExtractor` draws only axis-aligned `fill`/`fillGradient`/`outline`/`horizontalLine`/
  `verticalLine`, textured `blit`, and `pose()` (`Matrix3x2fStack` with translate/scale/**rotate**)
  — no native circle/arc/diagonal/triangle.
- Arbitrary geometry: submit a custom `GuiElementRenderState` (`buildVertices(VertexConsumer)` via
  `vc.addVertexWith2DPose(pose, x, y).setColor(argb)`) through a registered `RenderPipeline`,
  posted with `g.guiRenderState.addGuiElement(...)`. **Gotcha:** `GuiRenderer.draw` hardwires the
  QUADS sequential index buffer for *every* element regardless of the pipeline's `Mode`, so custom
  geometry MUST be `Mode.QUADS` (4 verts → 0,1,2,2,3,0); a triangle = a degenerate quad. This is
  how the editor's zappy renderer works (`client/render/`). The captured 2D `pose` carries the
  camera (pan/zoom), so geometry stays world-space.
- Text in a Screen: `g.textRenderer().accept(TextAlignment.CENTER, x, y, Component)`; `font`/`width`
  on `Screen.font`. `g.text()` does NOT work in `extractRenderState`. MC's TextRenderer ignores
  text alpha (bind visibility to state, not alpha) and draws a shadow unless the `Component` has
  `.withoutShadow()`.
- Input is event-objects: `keyPressed(KeyEvent)`, `mouseClicked(MouseButtonEvent, Boolean)`,
  `mouseDragged(MouseButtonEvent, dragX, dragY)` (the two doubles are the per-event delta),
  `mouseReleased(MouseButtonEvent)`; `MouseButtonEvent` record has `x()`/`y()`/`button()`/
  `modifiers()`.
- Keybind: `net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(
  KeyMapping(...))`; `KeyMapping.Category.MISC` (or `register(Identifier)`). No client wall-clock
  helper — use `System.currentTimeMillis()`.
