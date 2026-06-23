package com.dzero.lethe.spell.glyph

import com.dzero.lethe.Lethe
import com.dzero.lethe.spell.mana.Faction

object GlyphRegistry {
  private val registry = mutableMapOf<String, GlyphDef>()

  // ── Spell root ──────────────────────────────────────────────────────────────
  // Synthetic head of the root circle: its args are the ordered effect list. Never drawn or
  // placed; the editor lowers RootNode to `spell(effect…)` and the compiler special-cases it.

  val SPELL =
      register(
          GlyphDef(
              id = id("spell"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.META,
              returns = ValueType.NONE,
              description = "The spell root: an ordered list of effects",
          )
      )

  // ── Selectors (entity targets) ───────────────────────────────────────────────
  // Value glyphs returning a set of entities (ValueType.ENTITY). They fill each effect's leading
  // `target` slot.

  val SELF =
      register(
          GlyphDef(
              id = id("self"),
              form = GlyphForm.parse("28e"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              description = "The caster",
          )
      )
  // The single entity an effect is currently acting on, as it iterates its target set. Use it as the
  // entity arg to a get_entity_* glyph to read that exact target (e.g. push each entity opposite its
  // own velocity). Outside an effect's per-target evaluation it resolves to nothing.
  val EACH =
      register(
          GlyphDef(
              id = id("each"),
              form = GlyphForm.parse("ae26cca4400cc6"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              description = "The entity this effect is currently affecting",
          )
      )
  val AREA =
      register(
          GlyphDef(
              id = id("area"),
              form = GlyphForm.parse("53db"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.LIST_ENTITY,
              inputs =
                  listOf(
                      InputSlot(ValueType.NUMBER, "radius"),
                      InputSlot(ValueType.VEC3, "center"),
                  ),
              mana = ManaCost.Power(0.05, 2.0), // AoE prices by disc area r²
              description = "All entities within radius of a center point",
          )
      )

  // ── EFFECT ────────────────────────────────────────────────────────────────
  // role EFFECT → root inner ordered list.
  // Input slot 0 is always the ENTITY `target` the effect acts on.

  val EFFECT_HEAL =
      register(
          GlyphDef(
              id = id("effect_heal"),
              form = GlyphForm.parse("66aaeeee222266aa"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "magnitude"),
                  ),
              mana = ManaCost.Power(1.0, 1.2),
              preferredAspect = Faction.PHARMAKON,
              description = "Restores health",
          )
      )
  val EFFECT_DAMAGE =
      register(
          GlyphDef(
              id = id("effect_damage"),
              form = GlyphForm.parse("66aaeeee222266aaca00ac"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "magnitude"),
                  ),
              mana = ManaCost.Power(1.5, 1.2),
              preferredAspect = Faction.PHARMAKON,
              description = "Deals damage",
          )
      )
  val EFFECT_IGNITE =
      register(
          GlyphDef(
              id = id("effect_ignite"),
              form = GlyphForm.parse("44d44d44dc886"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "seconds"),
                  ),
              mana = ManaCost.Power(0.8, 1.2),
              preferredAspect = Faction.PHTHORA,
              description = "Sets target on fire",
          )
      )
  val EFFECT_SLOW =
      register(
          GlyphDef(
              id = id("effect_slow"),
              form = GlyphForm.parse("000ccc8884400c8"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "duration"),
                  ),
              mana = ManaCost.Power(0.8, 1.2),
              preferredAspect = Faction.PHARMAKON,
              description = "Applies slowness",
          )
      )
  val EFFECT_SPEED =
      register(
          GlyphDef(
              id = id("effect_speed"),
              form = GlyphForm.parse("4e4ea4a4"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "duration"),
                  ),
              mana = ManaCost.Power(1.0, 1.2),
              preferredAspect = Faction.PHARMAKON,
              description = "Applies a speed impulse",
          )
      )
  // teleport consumes a VEC3 destination expression (M5.1); a bare teleport is an arity error.
  val EFFECT_TELEPORT =
      register(
          GlyphDef(
              id = id("effect_teleport"),
              form = GlyphForm.parse("69f28882cc6"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.VEC3, "destination"),
                  ),
              // Flat placeholder: teleport's real cost should scale with distance from the caster,
              // a per-glyph vec3 formula deferred to a later pass.
              mana = ManaCost.Const(5.0),
              preferredAspect = Faction.PHTHORA,
              description = "Teleports the target to a position",
          )
      )
  val ADD_ENTITY_VELOCITY =
      register(
          GlyphDef(
              id = id("add_entity_velocity"),
              form = GlyphForm.parse("ae26f9"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.VEC3, "velocity"),
                  ),
              // Priced on |velocity| at cast (SigilRuntime.manaPerTarget): a faster launch costs
              // superlinearly more. The static HUD can't see a runtime velocity, so it reads ~0.
              mana = ManaCost.Power(0.5, 2.0),
              preferredAspect = Faction.PHTHORA,
              description = "Adds a velocity vector to the target entity",
          )
      )

  // A position-targeted effect: slot 0 is a VEC3 position, not an ENTITY (the runtime branches on
  // target type). Pair with get_ray_block to break the block under the crosshair.
  val EFFECT_BREAK_BLOCK =
      register(
          GlyphDef(
              id = id("effect_break_block"),
              form = GlyphForm.parse("aaee2266ca00ac"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              // No scalar magnitude (slot 0 is a position), so price flat like teleport.
              mana = ManaCost.Const(3.0),
              preferredAspect = Faction.PHTHORA,
              description = "Breaks the block at a position",
          )
      )

  // A position-targeted area effect: slot 0 is the VEC3 origin, slot 1 the blast power (= radius in
  // blocks, clamped at runtime). Block-breaking is gated by ModConfig.explosionGriefing.
  val EFFECT_EXPLOSION =
      register(
          GlyphDef(
              id = id("effect_explosion"),
              form = GlyphForm.parse("3df9b5712eeaa662c2ea6c004488"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "origin"),
                      InputSlot(ValueType.NUMBER, "power"),
                  ),
              // Scales steeply with radius (area ∝ r²); first-pass, calibrate via /lethe metricstest.
              mana = ManaCost.Power(1.5, 2.0),
              preferredAspect = Faction.PHTHORA,
              description = "Detonates an explosion of the given power at a position",
          )
      )

  val EFFECT_PLACE_WATER =
      register(
          GlyphDef(
              id = id("effect_place_water"),
              form = GlyphForm.parse("ae26be25"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              // No scalar magnitude (slot 0 is a position), so price flat like break_block.
              mana = ManaCost.Const(2.0),
              preferredAspect = Faction.MORPHE,
              description = "Places a water source at a position",
          )
      )
  val EFFECT_REMOVE_LIQUID =
      register(
          GlyphDef(
              id = id("effect_remove_liquid"),
              form = GlyphForm.parse("26ae36ad"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              mana = ManaCost.Const(2.0),
              preferredAspect = Faction.PHTHORA,
              description = "Removes a liquid (water/lava) block at a position",
          )
      )
  // Bone meal applied to a position: grows whatever sits there (crops, saplings, grass…) exactly as
  // the vanilla item would. Growth → Physis aspect (mana-economy §2). Formless for now — draw a stroke
  // in the editor and paste its code into `form` to make it placeable by drawing.
  val EFFECT_BONEMEAL =
      register(
          GlyphDef(
              id = id("effect_bonemeal"),
              form = GlyphForm.parse("4449a00000067"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              mana = ManaCost.Const(2.0),
              preferredAspect = Faction.PHYSIS,
              description = "Forces growth at a position as if bone meal were applied",
          )
      )

  // ── TIMER ───────────────────────────────────────────────────────────────────
  // An inner-ring item (role EFFECT, so it sits among the effects and drag-reorders) that carries no
  // entity target and applies no effect: it pauses execution for `ticks` before the steps after it
  // run. TECHNICAL / free mana — delays are uncounted in v1 (see metrics-redesign decision).
  val TIMER =
      register(
          GlyphDef(
              id = id("timer"),
              form = GlyphForm.parse("6ae28c"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              inputs = listOf(InputSlot(ValueType.NUMBER, "ticks")),
              description = "Delays the following effects by a number of ticks",
          )
      )
  val NO_EFFECT =
      register(
          GlyphDef(
              id = id("no_effect"),
              form = GlyphForm.parse("62ea"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              inputs = listOf(InputSlot(ValueType.ANY, "value")),
              description = "Computes a value and does nothing — an anchor to reuse (gambit) it",
          )
      )
  // Records its value-subtree child onto the held Runic Tablet (off-hand first, then main). Like
  // no_effect it is a target-less inner-ring step (compiles to a held value); the actual write is a
  // submit-time directive (SpellSubmission), gated by severe mana and a φ/drift roll on the subtree's ξ.
  val WRITE_RUNIC_TABLET =
      register(
          GlyphDef(
              id = id("write_runic_tablet"),
              form = GlyphForm.parse("6266aae22"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              inputs = listOf(InputSlot(ValueType.ANY, "subtree")),
              description = "Records the drawn subtree onto a held Runic Tablet (costs mana; φ limits size)",
          )
      )
  // Editor-only paste glyph: drawn into a value slot, it is replaced in place by the subtree recorded on
  // the held Runic Tablet (off-hand first, then main) — it never enters the IR. role VALUE / returns ANY
  // so it fits any value slot; the spliced subtree's real type is checked after it expands.
  val READ_RUNIC_TABLET =
      register(
          GlyphDef(
              id = id("read_runic_tablet"),
              form = GlyphForm.parse("2466aae"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ANY,
              description = "Pastes the subtree recorded on a held Runic Tablet into this slot",
          )
      )
  // Spreads an effect's resolved targets over time: the target set is snapshotted at cast order and
  // one element fires every `period` ticks (blocking — later steps resume after the last element).
  // Surface form (G2 lift): a VALUE node drawn into an effect's *iterable* slot, wrapping the list —
  // `break_block(stagger(cube(a,b), 20))`; the compiler lifts it to the IR's `Step.Stagger` wrapper
  // (the `(stagger period (effect …))` text form also still compiles). Never a real value: `returns`
  // NONE, and outside an iterable effect slot it errors (StaggerBadSlot).
  val STAGGER =
      register(
          GlyphDef(
              id = id("stagger"),
              form = GlyphForm.parse("0c0c0c"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NONE,
              inputs =
                  listOf(
                      InputSlot(ValueType.ANY, "values"),
                      InputSlot(ValueType.NUMBER, "period"),
                  ),
              description = "Spreads an effect over its list, one element per period of ticks",
          )
      )

  // Explicit iteration: runs its body of effects once per element of a list (`area`), with `each`
  // bound to the current element. Text/editor form `(for_each <list> <effect>…)`: the one value child
  // is the list, the effect children are the body. An inner-ring step (role EFFECT, drag-reorderable);
  // TECHNICAL/free — the body's own effects carry the mana. See docs/for-each.md.
  val FOR_EACH =
      register(
          GlyphDef(
              id = id("for_each"),
              form = GlyphForm.parse("026ae"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              inputs = listOf(InputSlot(ValueType.LIST_ENTITY, "targets")),
              description = "Runs its body once per entity in a list, binding `each` to the element",
          )
      )

  // ── TECHNICAL — number values (3.0) ──────────────────────────────────────────
  // Numbers are written digit-by-digit inside a `number` circle (positional decimal). Each digit /
  // sign / point is its own glyph; the compiler folds the ordered sequence into one literal.
  // role VALUE → fills a slot.

  /** Synthetic container: its ordered args are digit/sign/point glyphs, folded to one literal. */
  val NUMBER =
      register(
          GlyphDef(
              id = id("number"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              description = "A decimal number written digit-by-digit",
          )
      )

  /** Decimal digits 0–9, the sign, and the decimal point — only meaningful inside a [NUMBER]. */
  private val digitForms = listOf("40c8", "c", "0a0", "0c8", "2c8", "8e8", "8c06", "0a", "28e8", "a060c")
  val DIGITS =
      (0..9).map { d ->
        register(
            GlyphDef(
                id = id("val_$d"),
                form = GlyphForm.parse(digitForms[d]),
                type = GlyphType.TECHNICAL,
                role = GlyphRole.VALUE,
                returns = ValueType.NUMBER,
                description = "Digit $d",
            )
        )
      }
  val NEG =
      register(
          GlyphDef(
              id = id("val_neg"),
              form = GlyphForm.parse("0c"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              description = "Negative sign (leading)",
          )
      )
  val DOT =
      register(
          GlyphDef(
              id = id("val_dot"),
              form = GlyphForm.parse("2"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              description = "Decimal point",
          )
      )

  val PLUS =
      register(
          GlyphDef(
              id = id("plus"),
              form = GlyphForm.parse("006a"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              returnKind = GlyphReturnKind.SCALAR,
              commutative = true,
              inputs = listOf(InputSlot(ValueType.NUMBER, "a"), InputSlot(ValueType.NUMBER, "b")),
              description = "Adds two numbers",
          )
      )
  val MINUS =
      register(
          GlyphDef(
              id = id("minus"),
              form = GlyphForm.parse("600a4"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              returnKind = GlyphReturnKind.SCALAR,
              inputs =
                  listOf(
                      InputSlot(ValueType.NUMBER, "minuend"),
                      InputSlot(ValueType.NUMBER, "subtrahend"),
                  ),
              description = "Subtracts the second number from the first",
          )
      )
  val MUL =
      register(
          GlyphDef(
              id = id("mul"),
              form = GlyphForm.parse("42ec88"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              returnKind = GlyphReturnKind.SCALAR,
              commutative = true,
              inputs = listOf(InputSlot(ValueType.NUMBER, "a"), InputSlot(ValueType.NUMBER, "b")),
              description = "Multiplies two numbers",
          )
      )
  val DIV =
      register(
          GlyphDef(
              id = id("div"),
              form = GlyphForm.parse("6400ca44"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              returnKind = GlyphReturnKind.SCALAR,
              inputs =
                  listOf(
                      InputSlot(ValueType.NUMBER, "dividend"),
                      InputSlot(ValueType.NUMBER, "divisor"),
                  ),
              description = "Divides the first number by the second",
          )
      )
  val POW =
      register(
          GlyphDef(
              id = id("pow"),
              form = GlyphForm.parse("42ec882e"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              returnKind = GlyphReturnKind.SCALAR,
              inputs =
                  listOf(
                      InputSlot(ValueType.NUMBER, "base"),
                      InputSlot(ValueType.NUMBER, "exponent"),
                  ),
              description = "Raises the base to the exponent (sqrt = pow x 0.5)",
          )
      )
  val LENGTH =
      register(
          GlyphDef(
              id = id("length"),
              form = GlyphForm.parse("44d44d44"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              returnKind = GlyphReturnKind.SCALAR,
              inputs = listOf(InputSlot(ValueType.VEC3, "vector")),
              description = "The length (magnitude) of a vector",
          )
      )
  // A Gambit reference: reuses the value computed by another node (its bound source). returns = ANY
  // is editor metadata only — the compiler resolves the real type from the bound source (Option A,
  // SigilNode.label). Placement + source-binding wiring lands with the editor model (subtask 3).
  val GAMBIT =
      register(
          GlyphDef(
              id = id("gambit"),
              form = GlyphForm.parse("62ee26"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ANY,
              description = "Reuses the value of another node — bind it to a source",
          )
      )

  // ── TECHNICAL — comparisons ────────────────────────────────────────
  // Operators taking two NUMBER operands and returning a BOOL. Ordered ones (lt/gt/le/ge) are
  // non-commutative → the editor shows ordinal markers; eq/neq are commutative. Feed an `if_else`
  // condition slot (technical); the comparison's structure still counts in ξ via its operands.

  val LT =
      register(
          GlyphDef(
              id = id("lt"),
              form = GlyphForm.parse("2c3cc88"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left < right",
          )
      )
  val GT =
      register(
          GlyphDef(
              id = id("gt"),
              form = GlyphForm.parse("44d4e88"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left > right",
          )
      )
  val LE =
      register(
          GlyphDef(
              id = id("le"),
              form = GlyphForm.parse("24b04"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left ≤ right",
          )
      )
  val GE =
      register(
          GlyphDef(
              id = id("ge"),
              form = GlyphForm.parse("6c05c"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left ≥ right",
          )
      )
  val EQ =
      register(
          GlyphDef(
              id = id("eq"),
              form = GlyphForm.parse("4e2c88"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              commutative = true,
              inputs = listOf(InputSlot(ValueType.NUMBER, "a"), InputSlot(ValueType.NUMBER, "b")),
              description = "True when a equals b",
          )
      )
  val NEQ =
      register(
          GlyphDef(
              id = id("neq"),
              form = GlyphForm.parse("6c8d440"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              commutative = true,
              inputs = listOf(InputSlot(ValueType.NUMBER, "a"), InputSlot(ValueType.NUMBER, "b")),
              description = "True when a does not equal b",
          )
      )

  // ── TECHNICAL — branching ──────────────────────────────────────────
  // Expression-level conditional: yields `then` when the condition holds, else `otherwise`. The
  // condition is the container's own content (a flat comparator+operand glyph list edited like number
  // digits — see ConditionNode), so it is NOT a sprouted slot; only the two branches sprout outward. Polymorphic
  // like arith — `then`/`otherwise` accept any value type (the NUMBER slots are an editor hint; the
  // compiler resolves the node's real return type from the branches and enforces both match).

  val IF_ELSE =
      register(
          GlyphDef(
              id = id("if_else"),
              form = GlyphForm.parse("ca006c"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER, // placeholder: SigilCompiler overrides from the branch type
              // One child: the condition circle (a ConditionNode). The then/otherwise branch slots hang
              // off that ConditionNode, not off this glyph (topology).
              inputs = listOf(InputSlot(ValueType.BOOL, "condition")),
              description = "Yields 'then' when the condition holds, else 'otherwise'",
          )
      )

  /** Control-flow sentinel: a bottom-typed (⊥) leaf that fills any value slot. Reaching it at cast
   *  time abandons the enclosing effect — feed it to an `if_else` branch to skip an effect when a
   *  condition fails (the only way to "no value" a position/target slot). */
  val CONTINUE =
      register(
          GlyphDef(
              id = id("continue"),
              form = GlyphForm.parse("0004ea46ae2"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NEVER,
              description = "Skips the enclosing effect (use in an if_else branch)",
          )
      )
  val BREAK =
      register(
          GlyphDef(
              id = id("break"),
              form = GlyphForm.parse("02e4e2cc6a4a6"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NEVER,
              description = "Terminates the whole cast (use in an if_else branch)",
          )
      )

  // ── TECHNICAL — accessors ───────────────────────────────────────────────────
  // Selector-as-head: each accessor is a standalone glyph that reads one property of its subject
  // triangle (no `get` companion). The selector carries the read type.

  val GET_ENTITY_FEET =
      register(
          GlyphDef(
              id = id("get_entity_feet"),
              form = GlyphForm.parse("5e2b4"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's feet position",
          )
      )
  val GET_ENTITY_EYES =
      register(
          GlyphDef(
              id = id("get_entity_eyes"),
              form = GlyphForm.parse("e5b24"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's eye position",
          )
      )
  val GET_ENTITY_VIEW_DIRECTION =
      register(
          GlyphDef(
              id = id("get_entity_view_direction"),
              form = GlyphForm.parse("06ae2006"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's look direction",
          )
      )
  val GET_ENTITY_VELOCITY =
      register(
          GlyphDef(
              id = id("get_entity_velocity"),
              form = GlyphForm.parse("b2e5ae26c"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's current velocity (per tick)",
          )
      )
  val GET_ENTITY_HEALTH =
      register(
          GlyphDef(
              id = id("get_entity_health"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's current health",
          )
      )
  val GET_ENTITY_MAX_HEALTH =
      register(
          GlyphDef(
              id = id("get_entity_max_health"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's maximum health",
          )
      )
  // Raycasts from `origin` along `direction` and returns the centre of the first block hit (or
  // ZERO on a miss). Both origin and direction are free VEC3 value args — not a subject accessor —
  // so it composes with get_entity_feet / get_entity_view_direction.
  val GET_RAY_BLOCK =
      register(
          GlyphDef(
              id = id("get_ray_block"),
              form = GlyphForm.parse("06ae2007ea1400cc884"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "origin"),
                      InputSlot(ValueType.VEC3, "direction"),
                  ),
              description = "The block hit by a ray cast from origin along direction",
          )
      )
  // Assembles a VEC3 from three NUMBER components (x, y, z). Order is the argument source of truth;
  // non-commutative so the editor shows ordinal pips.
  val MAKE_VEC3 =
      register(
          GlyphDef(
              id = id("make_vec3"),
              form = GlyphForm.parse("7ea1"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs =
                  listOf(
                      InputSlot(ValueType.NUMBER, "x"),
                      InputSlot(ValueType.NUMBER, "y"),
                      InputSlot(ValueType.NUMBER, "z"),
                  ),
              description = "Assembles a vector from three numbers",
          )
      )

  // Constant axis/unit vectors — 0-arity VEC3 literals (handy direction presets). The compiler
  // lowers each to make_vec3 of constant components, so no dedicated IR is needed.
  val VEC_X =
      register(
          GlyphDef(
              id = id("vec_x"),
              form = GlyphForm.parse("7ea15e2b"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              description = "The unit vector ⟨1, 0, 0⟩",
          )
      )
  val VEC_Y =
      register(
          GlyphDef(
              id = id("vec_y"),
              form = GlyphForm.parse("7ea11ae7"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              description = "The unit vector ⟨0, 1, 0⟩",
          )
      )
  val VEC_Z =
      register(
          GlyphDef(
              id = id("vec_z"),
              form = GlyphForm.parse("7ea1b2e5"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              description = "The unit vector ⟨0, 0, 1⟩",
          )
      )
  val VEC_ONE =
      register(
          GlyphDef(
              id = id("vec_one"),
              form = GlyphForm.parse("7ea1b2e5f6293a6d"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              description = "The vector ⟨1, 1, 1⟩",
          )
      )

  // Ray-casts from origin along direction and returns the first living entity hit (the ray stops at
  // the first solid block). The entity value you feed an effect's target slot or an accessor subject.
  val GET_RAYCAST_ENTITY =
      register(
          GlyphDef(
              id = id("get_raycast_entity"),
              form = GlyphForm.parse("06ae2007ea120aa0288"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "origin"),
                      InputSlot(ValueType.VEC3, "direction"),
                  ),
              description = "The first living entity hit by a ray from origin along direction",
          )
      )
  val SUMMON_ENTITY_ARROW_NOGRAV =
      register(
          GlyphDef(
              id = id("summon_entity_arrow_nograv"),
              form = GlyphForm.parse("b005a006444a006be252c86c0"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              inputs = listOf(InputSlot(ValueType.VEC3, "position")),
              // Spawning a gravity-free projectile is dear (flat for now; the cheaper gravity arrow is
              // a future glyph). Charged once at fire time like any per-cast cost.
              mana = ManaCost.Const(8.0),
              description = "Spawns a gravity-free arrow at a position and yields it",
          )
      )

  // Like get_ray_block but returns the unit normal of the hit block's face (the side the ray
  // struck), or ZERO on a miss. Both args are free VEC3 value sub-expressions.
  val GET_RAY_FACING =
      register(
          GlyphDef(
              id = id("get_ray_facing"),
              form = GlyphForm.parse("06ae2007ea11ae7400cc884"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "origin"),
                      InputSlot(ValueType.VEC3, "direction"),
                  ),
              description = "The facing normal of the block hit by a ray from origin along direction",
          )
      )

  // ── TECHNICAL — list generators ─────────────────────────────────────────────
  // Produce a LIST_* value fed into an iterable effect slot (the effect maps over each element). A
  // generator is one structural node and itself free; the *consuming effect* pays per element on both
  // axes — μ × static cardinality (energy, never time-discounted) and ξ_load (peak, windowed) — so
  // mana here stays the default flat 0.

  // cube(corner_a, corner_b) → LIST_VEC3: every block-centre position in the box spanned by the two
  // corners. Feed an iterable VEC3 effect slot (break_block / place_water / remove_liquid).
  val CUBE =
      register(
          GlyphDef(
              id = id("cube"),
              form = GlyphForm.parse("971fcc9744"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.LIST_VEC3,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "corner_a"),
                      InputSlot(ValueType.VEC3, "corner_b"),
                  ),
              description = "Every block position in the box between two corners",
          )
      )

  // ── META — root gap ─────────────────────────────────────────────────────────

  val EMBED =
      register(
          GlyphDef(
              id = id("embed"),
              form = GlyphForm.parse("6ae288c004"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.META,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.META,
              description = "Stores the sigil on the item in hand instead of casting it",
          )
      )
  val ON_USE =
      register(
          GlyphDef(
              id = id("on_use"),
              form = GlyphForm.parse("cae2"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.META,
              returns = ValueType.NONE,
              returnKind = GlyphReturnKind.ACTIVATION,
              description =
                  "Activation: fires the embedded sigil when the focus is used (right-click)",
          )
      )

  // ── Registry access ───────────────────────────────────────────────────────

  fun getById(id: String): GlyphDef? = registry[id]

  fun getByType(type: GlyphType): List<GlyphDef> =
      registry.values.filter { it.type == type }.sortedBy { it.id }

  fun getByRole(role: GlyphRole): List<GlyphDef> =
      registry.values.filter { it.role == role }.sortedBy { it.id }

  fun all(): Collection<GlyphDef> = registry.values

  fun initialize() {
    /* accessing this object triggers static init */
  }

  private fun id(name: String) = "${Lethe.MOD_ID}:$name"

  private fun register(def: GlyphDef): GlyphDef {
    check(!registry.containsKey(def.id)) { "Duplicate glyph id: ${def.id}" }
    registry[def.id] = def
    return def
  }
}
