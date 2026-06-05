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
  val SINGLE =
      register(
          GlyphDef(
              id = id("single"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              xi = 1.5,
              description = "The entity the caster is looking at",
          )
      )
  val AREA =
      register(
          GlyphDef(
              id = id("area"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.ENTITY,
              xi = 3.0,
              inputs = listOf(InputSlot(ValueType.NUMBER, "radius")),
              mana = ManaCost.Power(0.05, 2.0), // AoE prices by disc area r²
              description = "All entities within radius",
          )
      )

  // ── EFFECT ────────────────────────────────────────────────────────────────
  // xi = base weight base_e used in ξ formula (M2). role EFFECT → root inner ordered list.
  // Input slot 0 is always the ENTITY `target` the effect acts on.

  val HEAL =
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
                      InputSlot(ValueType.ENTITY, "target"),
                      InputSlot(ValueType.NUMBER, "magnitude"),
                  ),
              mana = ManaCost.Power(1.0, 1.2),
              description = "Restores health",
          )
      )
  val DAMAGE =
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
                      InputSlot(ValueType.ENTITY, "target"),
                      InputSlot(ValueType.NUMBER, "magnitude"),
                  ),
              mana = ManaCost.Power(1.5, 1.2),
              description = "Deals damage",
          )
      )
  val IGNITE =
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
                      InputSlot(ValueType.ENTITY, "target"),
                      InputSlot(ValueType.NUMBER, "seconds"),
                  ),
              mana = ManaCost.Power(0.8, 1.2),
              description = "Sets target on fire",
          )
      )
  val SLOW =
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
                      InputSlot(ValueType.ENTITY, "target"),
                      InputSlot(ValueType.NUMBER, "duration"),
                  ),
              mana = ManaCost.Power(0.8, 1.2),
              description = "Applies slowness",
          )
      )
  val SPEED =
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
                      InputSlot(ValueType.ENTITY, "target"),
                      InputSlot(ValueType.NUMBER, "duration"),
                  ),
              mana = ManaCost.Power(1.0, 1.2),
              description = "Applies a speed impulse",
          )
      )
  // teleport consumes a VEC3 destination expression (M5.1); a bare teleport is an arity error.
  val TELEPORT =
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
                      InputSlot(ValueType.ENTITY, "target"),
                      InputSlot(ValueType.VEC3, "destination"),
                  ),
              // Flat placeholder: teleport's real cost should scale with distance from the caster,
              // a per-glyph vec3 formula deferred to a later pass.
              mana = ManaCost.Const(5.0),
              description = "Teleports the target to a position",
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

  // ── TECHNICAL — accessors ───────────────────────────────────────────────────
  // Selector-as-head: each accessor is a standalone glyph that reads one property of its subject
  // triangle (no `get` companion). The selector carries the read type.

  val COORDS =
      register(
          GlyphDef(
              id = id("get_entity_xyz"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              subject = true,
              description = "The subject's position",
          )
      )
  val VIEW_DIRECTION =
      register(
          GlyphDef(
              id = id("get_entity_view_direction"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.VEC3,
              xi = 0.0,
              subject = true,
              description = "The subject's look direction",
          )
      )
  val HEALTH =
      register(
          GlyphDef(
              id = id("get_entity_health"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              subject = true,
              description = "The subject's current health",
          )
      )
  val MAX_HEALTH =
      register(
          GlyphDef(
              id = id("get_entity_max_health"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              subject = true,
              description = "The subject's maximum health",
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
