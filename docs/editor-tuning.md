# Editor tuning — knobs you can turn by hand

Practical constants for the spell editor and the glyph-drawing system, with file + current value +
effect. All are plain compile-time constants — change, `./gradlew compileClientKotlin`, relaunch. None
need new code. (Geometry is y-down on screen/world; glyph *forms* are y-up — see §forms.)

## Camera — `client/editor/Camera.kt`
| Constant | Now | Effect |
|---|---|---|
| `MIN` / `MAX` | `0.3` / `8` | zoom-out / zoom-in clamp |
| zoom step | `1.1` (in `SpellEditorScreen.mouseScrolled`) | how fast the wheel zooms (per notch) |

## Drawing grid — `client/editor/GridRenderer.kt`
| Constant | Now | Effect |
|---|---|---|
| `SPACING` | `12` | world units between grid nodes = **drawn glyph size**. Bigger = larger glyphs / coarser grid |
| `ZOOM_MIN` | `1.5` | zoom at which the grid (and drawing) start to appear. Also the draw-enable threshold |
| `ZOOM_FULL` | `3` | zoom at which grid dots reach full opacity |
| `PATCH` | `6` | grid-step radius of the dot patch around the cursor |
| `CORE` | `2` | half-extent of the sharp core (`2` ⇒ a 5×5 block at full alpha) |
| `RGB` | `0x00B6C4FF` | dot colour (alpha is computed) |

## Stroke capture — `client/editor/SpellEditorScreen.kt`
| Constant | Now | Effect |
|---|---|---|
| `snapR` | `0.32 * SPACING` | snap dead-zone. **Lower** (→`0.28`) if knight moves are hard to land; higher = easier to hit nodes but harder knights |
| `maxStrokeCells` | `16` | hard cap on stroke length (guards cyclic junk strokes) |
| `STROKE` / `STROKE_FAINT` | warm yellow | in-progress stroke colours |

Capture rules (in `appendStroke`): a node registers only within `snapR`; stepping back onto the previous
node **undoes** the last move; an edge already drawn this stroke can't be redrawn (node revisits are fine).

## Layout / circle sizes — `client/editor/EditorLayout.kt` (companion)
| Constant | Now | Effect |
|---|---|---|
| `ROOT_R` | `100` | root inner-circle radius = main drawing area |
| `NODE_R` | `52` | regular node radius |
| `ROOT_CONTENT_R` | `58` | radius of the effect-label ring inside the root |
| `CHILD_DIST` | `190` | distance from a parent to its sprouted children (keep > parent+child radii) |
| `GAP_W` | `18` | inner→outer band width (embed slot); also the outer-arc offset + commit hit-test |
| `GHOST_R` | `22` | empty-slot ghost-circle radius |
| `TRI_ROOT` / `TRI_NODE` | `16` / `12` | centred target/subject triangle size |
| `RING_NODE` | `22` | radius the head glyph sits at when a node has a subject triangle |
| `FAN` | `42°` | angular spread of sprouted siblings |

## Connection wires + shapes — `client/editor/EditorRenderer.kt` / `CanvasRenderer.kt`
| Where | Constant | Now | Effect |
|---|---|---|---|
| `EditorRenderer.wire` | `bow` | `0.15` | wire curvature (× length). `0` = straight |
| `EditorRenderer` colours | `INK/FAINT/ACCENT/PIP/GHOST/WARN/READY` | — | line / accent / warning / ready-arc colours |
| `CanvasRenderer.bezierDashed` | `dash` / `gap` | `5` / `4` | wire dash pattern (px) |
| `CanvasRenderer.*` calls | `amp` arg | per call | idle wobble amplitude (`0` = rigid) |
| stroke thickness | the `1f` args | `1` | circle/arc/triangle line width (px) |

## Glyph forms (shapes you draw) — `spell/glyph/GlyphForms.kt`
Add or edit `id → GlyphForm.parse("<hex>")`. Each hex digit is one relative step (y-up):

```
king 0–7 (CW from NW):  0 NW  1 N  2 NE  3 E  4 SE  5 S  6 SW  7 W
knight 8–f (CW from NNW): 8 NNW 9 NNE a ENE b ESE c SSE d SSW e WSW f WNW
```
e.g. `"274"` = self, `"72552"` = heal (revisits origin), `"42"` = a V (val_5). Forms are
translation-invariant and match either draw direction. Verify with `/lethe formtest`. Keep forms
distinct or `match` returns null (ambiguous). The move table lives in `spell/glyph/GlyphForm.kt`.

## Useful commands
- `/lethe formtest` — glyph-form encoding/matcher self-test.
- `/lethe editortest` — headless lowering + validation of the worked examples.
- `G` — open the editor. Scroll = zoom, MMB-drag = pan; zoom in over a circle/triangle/gap to draw.
