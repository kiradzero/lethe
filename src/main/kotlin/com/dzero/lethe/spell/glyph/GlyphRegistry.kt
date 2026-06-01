package com.dzero.lethe.spell.glyph

import com.dzero.lethe.Lethe

object GlyphRegistry {
  private val registry = mutableMapOf<String, GlyphDef>()

  // ── TARGET ────────────────────────────────────────────────────────────────
  // xi = breadth multiplier used in ξ formula (M2). role TARGET → fills a triangle slot.

  val SELF =
      register(
          GlyphDef(
              id = id("self"),
              type = GlyphType.TARGET,
              role = GlyphRole.TARGET,
              returns = ValueType.ENTITY,
              xi = 1.0,
              returnKind = GlyphReturnKind.SCOPE,
              description = "Applies to the caster",
          )
      )
  val SINGLE =
      register(
          GlyphDef(
              id = id("single"),
              type = GlyphType.TARGET,
              role = GlyphRole.TARGET,
              returns = ValueType.ENTITY,
              xi = 1.5,
              returnKind = GlyphReturnKind.SCOPE,
              description = "Applies to the entity the caster is looking at",
          )
      )
  val AREA =
      register(
          GlyphDef(
              id = id("area"),
              type = GlyphType.TARGET,
              role = GlyphRole.TARGET,
              returns = ValueType.ENTITY,
              xi = 3.0,
              returnKind = GlyphReturnKind.SCOPE,
              inputs = listOf(InputSlot(ValueType.NUMBER, "radius")),
              description = "Applies to all entities within radius",
          )
      )

  // ── EFFECT ────────────────────────────────────────────────────────────────
  // xi = base weight base_e used in ξ formula (M2). role EFFECT → root inner ordered list.

  val HEAL =
      register(
          GlyphDef(
              id = id("heal"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.0,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.NUMBER, "magnitude")),
              description = "Restores health",
          )
      )
  val DAMAGE =
      register(
          GlyphDef(
              id = id("damage"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.5,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.NUMBER, "magnitude")),
              description = "Deals damage",
          )
      )
  val IGNITE =
      register(
          GlyphDef(
              id = id("ignite"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.8,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.NUMBER, "seconds")),
              description = "Sets target on fire",
          )
      )
  val SLOW =
      register(
          GlyphDef(
              id = id("slow"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 0.8,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.NUMBER, "duration")),
              description = "Applies slowness",
          )
      )
  val SPEED =
      register(
          GlyphDef(
              id = id("speed"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 1.0,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.NUMBER, "duration")),
              description = "Applies a speed impulse",
          )
      )
  // teleport consumes a VEC3 destination expression (M5.1); a bare teleport is an arity error.
  val TELEPORT =
      register(
          GlyphDef(
              id = id("teleport"),
              type = GlyphType.EFFECT,
              role = GlyphRole.EFFECT,
              returns = ValueType.NONE,
              xi = 2.0,
              returnKind = GlyphReturnKind.VOID,
              inputs = listOf(InputSlot(ValueType.VEC3, "destination")),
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

  // ── TECHNICAL — number values ───────────────────────────────────────────────
  // xi = 0.0 for all technical glyphs (they do not contribute to ξ). role VALUE → fills a slot.

  val VAL_1 =
      register(
          GlyphDef(
              id = id("val_1"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              returnKind = GlyphReturnKind.SCALAR,
              description = "Scalar constant 1",
          )
      )
  val VAL_5 =
      register(
          GlyphDef(
              id = id("val_5"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              returnKind = GlyphReturnKind.SCALAR,
              description = "Scalar constant 5",
          )
      )
  val VAL_10 =
      register(
          GlyphDef(
              id = id("val_10"),
              type = GlyphType.TECHNICAL,
              role = GlyphRole.VALUE,
              returns = ValueType.NUMBER,
              xi = 0.0,
              returnKind = GlyphReturnKind.SCALAR,
              description = "Scalar constant 10",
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
              id = id("coords"),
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
              id = id("view_direction"),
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
              id = id("health"),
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
              id = id("max_health"),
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
