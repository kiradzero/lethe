package com.dzero.lethe.spell.glyph

import com.dzero.lethe.Lethe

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
              xi = 0.0,
              description = "The spell root: an ordered list of effects",
          )
      )

  // ── Selectors (entity targets) ───────────────────────────────────────────────
  // Value glyphs returning a set of entities (ValueType.ENTITY). They fill each effect's leading
  // `target` slot. xi = breadth (used by metrics; suppressed for now).

  val SELF =
      register(
          GlyphDef(
              id = id("self"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              xi = 1.0,
              description = "The caster",
          )
      )
  val AREA =
      register(
          GlyphDef(
              id = id("area"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.LIST_ENTITY,
              xi = 3.0,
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
  // xi = base weight base_e used in ξ formula (M2). role EFFECT → root inner ordered list.
  // Input slot 0 is always the ENTITY `target` the effect acts on.

  val EFFECT_HEAL =
      register(
          GlyphDef(
              id = id("effect_heal"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.0,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "magnitude"),
                  ),
              mana = ManaCost.Power(1.0, 1.2),
              description = "Restores health",
          )
      )
  val EFFECT_DAMAGE =
      register(
          GlyphDef(
              id = id("effect_damage"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.5,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "magnitude"),
                  ),
              mana = ManaCost.Power(1.5, 1.2),
              description = "Deals damage",
          )
      )
  val EFFECT_IGNITE =
      register(
          GlyphDef(
              id = id("effect_ignite"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.8,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "seconds"),
                  ),
              mana = ManaCost.Power(0.8, 1.2),
              description = "Sets target on fire",
          )
      )
  val EFFECT_SLOW =
      register(
          GlyphDef(
              id = id("effect_slow"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.8,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "duration"),
                  ),
              mana = ManaCost.Power(0.8, 1.2),
              description = "Applies slowness",
          )
      )
  val EFFECT_SPEED =
      register(
          GlyphDef(
              id = id("effect_speed"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.0,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.NUMBER, "duration"),
                  ),
              mana = ManaCost.Power(1.0, 1.2),
              description = "Applies a speed impulse",
          )
      )
  // teleport consumes a VEC3 destination expression (M5.1); a bare teleport is an arity error.
  val EFFECT_TELEPORT =
      register(
          GlyphDef(
              id = id("effect_teleport"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 2.0,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.ENTITY, "target", iterable = true),
                      InputSlot(ValueType.VEC3, "destination"),
                  ),
              // Flat placeholder: teleport's real cost should scale with distance from the caster,
              // a per-glyph vec3 formula deferred to a later pass.
              mana = ManaCost.Const(5.0),
              description = "Teleports the target to a position",
          )
      )

  // A position-targeted effect: slot 0 is a VEC3 position, not an ENTITY (the runtime branches on
  // target type). Pair with get_ray_block to break the block under the crosshair.
  val EFFECT_BREAK_BLOCK =
      register(
          GlyphDef(
              id = id("effect_break_block"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 2.0,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              // No scalar magnitude (slot 0 is a position), so price flat like teleport.
              mana = ManaCost.Const(3.0),
              description = "Breaks the block at a position",
          )
      )

  // A position-targeted area effect: slot 0 is the VEC3 origin, slot 1 the blast power (= radius in
  // blocks, clamped at runtime). Block-breaking is gated by ModConfig.explosionGriefing.
  val EFFECT_EXPLOSION =
      register(
          GlyphDef(
              id = id("effect_explosion"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 3.0,
              returnKind = GlyphReturnKind.VOID,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "origin"),
                      InputSlot(ValueType.NUMBER, "power"),
                  ),
              // Scales steeply with radius (area ∝ r²); first-pass, calibrate via /lethe metricstest.
              mana = ManaCost.Power(1.5, 2.0),
              description = "Detonates an explosion of the given power at a position",
          )
      )

  val EFFECT_PLACE_WATER =
      register(
          GlyphDef(
              id = id("effect_place_water"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.5,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              // No scalar magnitude (slot 0 is a position), so price flat like break_block.
              mana = ManaCost.Const(2.0),
              description = "Places a water source at a position",
          )
      )
  val EFFECT_REMOVE_LIQUID =
      register(
          GlyphDef(
              id = id("effect_remove_liquid"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.5,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "position", iterable = true)),
              mana = ManaCost.Const(2.0),
              description = "Removes a liquid (water/lava) block at a position",
          )
      )

  // ── TIMER ───────────────────────────────────────────────────────────────────
  // An inner-ring item (role EFFECT, so it sits among the effects and drag-reorders) that carries no
  // entity target and applies no effect: it pauses execution for `ticks` before the steps after it
  // run. TECHNICAL / xi 0 / free mana — delays are uncounted in v1 (see metrics-redesign decision).
  val TIMER =
      register(
          GlyphDef(
              id = id("timer"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.NUMBER, "ticks")),
              description = "Delays the following effects by a number of ticks",
          )
      )
  val NO_EFFECT =
      register(
          GlyphDef(
              id = id("no_effect"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ANY,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NONE,
              xi = 0.0,
              inputs =
                  listOf(
                      InputSlot(ValueType.ANY, "values"),
                      InputSlot(ValueType.NUMBER, "period"),
                  ),
              description = "Spreads an effect over its list, one element per period of ticks",
          )
      )

  // ── SPELL_CONDITION (Type 1) ───────────────────────────────────────────────
  // Root-only gates. xi = selectivity sel_c: discount factor in ξ denominator (M2).

  val IF_NIGHT =
      register(
          GlyphDef(
              id = id("if_night"),
              type = GlyphType.CONDITION,
              role = GlyphRole.SPELL_CONDITION,
              returns = ValueType.BOOL,
              xi = 0.5,
              returnKind = GlyphReturnKind.GATE,
              description = "Gates the spell; passes only at night",
          )
      )
  // NOTE: the spec says SPELL_CONDITION is arity 0, but if_low_health carries a threshold scalar.
  // Kept as an input for now (non-breaking); reshape to a fixed-threshold gate is a later call.
  val IF_LOW_HEALTH =
      register(
          GlyphDef(
              id = id("if_low_health"),
              type = GlyphType.CONDITION,
              role = GlyphRole.SPELL_CONDITION,
              returns = ValueType.BOOL,
              xi = 0.8,
              returnKind = GlyphReturnKind.GATE,
              inputs = listOf(InputSlot(ValueType.NUMBER, "threshold")),
              description = "Gates the spell; passes when caster HP is below threshold",
          )
      )
  val IF_SNEAKING =
      register(
          GlyphDef(
              id = id("if_sneaking"),
              type = GlyphType.CONDITION,
              role = GlyphRole.SPELL_CONDITION,
              returns = ValueType.BOOL,
              xi = 0.5,
              returnKind = GlyphReturnKind.GATE,
              description = "Gates the spell; passes while caster is sneaking",
          )
      )
  val IF_ENEMY =
      register(
          GlyphDef(
              id = id("if_enemy"),
              type = GlyphType.CONDITION,
              role = GlyphRole.SPELL_CONDITION,
              returns = ValueType.BOOL,
              xi = 0.6,
              returnKind = GlyphReturnKind.GATE,
              description = "Gates the spell; passes when the target is hostile",
          )
      )

  // ── TECHNICAL — number values (3.0) ──────────────────────────────────────────
  // Numbers are written digit-by-digit inside a `number` circle (positional decimal). Each digit /
  // sign / point is its own glyph; the compiler folds the ordered sequence into one literal.
  // xi = 0.0 for all technical glyphs (they do not contribute to ξ). role VALUE → fills a slot.

  /** Synthetic container: its ordered args are digit/sign/point glyphs, folded to one literal. */
  val NUMBER =
      register(
          GlyphDef(
              id = id("number"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              description = "A decimal number written digit-by-digit",
          )
      )

  /** Decimal digits 0–9, the sign, and the decimal point — only meaningful inside a [NUMBER]. */
  val DIGITS =
      (0..9).map { d ->
        register(
            GlyphDef(
                id = id("val_$d"),
                type = GlyphType.TECHNICAL,
                role = GlyphRole.VALUE,
                returns = ValueType.NUMBER,
                xi = 0.0,
                description = "Digit $d",
            )
        )
      }
  val NEG =
      register(
          GlyphDef(
              id = id("val_neg"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              description = "Negative sign (leading)",
          )
      )
  val DOT =
      register(
          GlyphDef(
              id = id("val_dot"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              description = "Decimal point",
          )
      )

  val PLUS =
      register(
          GlyphDef(
              id = id("plus"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              returnKind = GlyphReturnKind.SCALAR,
              inputs =
                  listOf(
                      InputSlot(ValueType.NUMBER, "dividend"),
                      InputSlot(ValueType.NUMBER, "divisor"),
                  ),
              description = "Divides the first number by the second",
          )
      )
  val LENGTH =
      register(
          GlyphDef(
              id = id("length"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ANY,
              xi = 0.0,
              description = "Reuses the value of another node — bind it to a source",
          )
      )

  // ── TECHNICAL — comparisons (Type-2) ────────────────────────────────────────
  // Operators taking two NUMBER operands and returning a BOOL. Ordered ones (lt/gt/le/ge) are
  // non-commutative → the editor shows ordinal markers; eq/neq are commutative. Feed an `if_else`
  // condition slot. xi 0.0 (technical); the comparison's structure still counts in ξ via its operands.

  val LT =
      register(
          GlyphDef(
              id = id("lt"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left < right",
          )
      )
  val GT =
      register(
          GlyphDef(
              id = id("gt"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left > right",
          )
      )
  val LE =
      register(
          GlyphDef(
              id = id("le"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left ≤ right",
          )
      )
  val GE =
      register(
          GlyphDef(
              id = id("ge"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.NUMBER, "left"), InputSlot(ValueType.NUMBER, "right")),
              description = "True when left ≥ right",
          )
      )
  val EQ =
      register(
          GlyphDef(
              id = id("eq"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              xi = 0.0,
              commutative = true,
              inputs = listOf(InputSlot(ValueType.NUMBER, "a"), InputSlot(ValueType.NUMBER, "b")),
              description = "True when a equals b",
          )
      )
  val NEQ =
      register(
          GlyphDef(
              id = id("neq"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.BOOL,
              xi = 0.0,
              commutative = true,
              inputs = listOf(InputSlot(ValueType.NUMBER, "a"), InputSlot(ValueType.NUMBER, "b")),
              description = "True when a does not equal b",
          )
      )

  // ── TECHNICAL — branching (Type-2) ──────────────────────────────────────────
  // Expression-level conditional: yields `then` when the condition holds, else `otherwise`. The
  // condition is the container's own content (a flat comparator+operand glyph list edited like number
  // digits — see ConditionNode), so it is NOT a sprouted slot; only the two branches sprout outward. Polymorphic
  // like arith — `then`/`otherwise` accept any value type (the NUMBER slots are an editor hint; the
  // compiler resolves the node's real return type from the branches and enforces both match).

  val IF_ELSE =
      register(
          GlyphDef(
              id = id("if_else"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER, // placeholder: SigilCompiler overrides from the branch type
              xi = 0.0,
              // One child: the condition circle (a ConditionNode). The then/otherwise branch slots hang
              // off that ConditionNode, not off this glyph (Type-2 topology).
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NEVER,
              xi = 0.0,
              description = "Skips the enclosing effect (use in an if_else branch)",
          )
      )

  // ── TECHNICAL — accessors ───────────────────────────────────────────────────
  // Selector-as-head: each accessor is a standalone glyph that reads one property of its subject
  // triangle (no `get` companion). The selector carries the read type.

  val GET_ENTITY_FEET =
      register(
          GlyphDef(
              id = id("get_entity_feet"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's feet position",
          )
      )
  val GET_ENTITY_EYES =
      register(
          GlyphDef(
              id = id("get_entity_eyes"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's eye position",
          )
      )
  val GET_ENTITY_VIEW_DIRECTION =
      register(
          GlyphDef(
              id = id("get_entity_view_direction"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              inputs = listOf(InputSlot(ValueType.ENTITY, "entity")),
              description = "An entity's look direction",
          )
      )
  val GET_ENTITY_HEALTH =
      register(
          GlyphDef(
              id = id("get_entity_health"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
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
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              description = "The unit vector ⟨1, 0, 0⟩",
          )
      )
  val VEC_Y =
      register(
          GlyphDef(
              id = id("vec_y"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              description = "The unit vector ⟨0, 1, 0⟩",
          )
      )
  val VEC_Z =
      register(
          GlyphDef(
              id = id("vec_z"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              description = "The unit vector ⟨0, 0, 1⟩",
          )
      )
  val VEC_ONE =
      register(
          GlyphDef(
              id = id("vec_one"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              description = "The vector ⟨1, 1, 1⟩",
          )
      )

  // Ray-casts from origin along direction and returns the first living entity hit (the ray stops at
  // the first solid block). The entity value you feed an effect's target slot or an accessor subject.
  val GET_RAYCAST_ENTITY =
      register(
          GlyphDef(
              id = id("get_raycast_entity"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              xi = 0.0,
              inputs =
                  listOf(
                      InputSlot(ValueType.VEC3, "origin"),
                      InputSlot(ValueType.VEC3, "direction"),
                  ),
              description = "The first living entity hit by a ray from origin along direction",
          )
      )

  // Like get_ray_block but returns the unit normal of the hit block's face (the side the ray
  // struck), or ZERO on a miss. Both args are free VEC3 value sub-expressions.
  val GET_RAY_FACING =
      register(
          GlyphDef(
              id = id("get_ray_facing"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.LIST_VEC3,
              xi = 0.0,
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
              type = GlyphType.TECHNICAL,
              role = GlyphRole.META,
              returns = ValueType.NONE,
              xi = 0.0,
              returnKind = GlyphReturnKind.META,
              description = "Stores the sigil on the item in hand instead of casting it",
          )
      )
  val ON_USE =
      register(
          GlyphDef(
              id = id("on_use"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.META,
              returns = ValueType.NONE,
              xi = 0.0,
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
