package com.dzero.lethe.spell.compiler

import com.dzero.lethe.spell.glyph.ValueType

/**
 * A runtime-evaluated, typed value expression. Replaces M0–M4 compile-time scalar folding so
 * accessor-based magnitudes (e.g. `max_health − health`) and vec3 destinations can read live entity
 * state at cast time. [type] is authoritative and checked live by [SigilCompiler].
 *
 * Arithmetic is polymorphic: `plus`/`minus` combine two same-typed operands; `mul`/`div` scale a
 * vec3 by a scalar — so its result [type] is resolved by the compiler from operand types, not by
 * the (fixed NUMBER) glyph slot metadata.
 */
sealed class Expr {
  abstract val type: ValueType

  data class Num(val value: Double) : Expr() {
    override val type
      get() = ValueType.NUMBER
  }

  enum class Op {
    PLUS,
    MINUS,
    MUL,
    DIV,
    POW,
  }

  data class Arith(val op: Op, val lhs: Expr, val rhs: Expr, override val type: ValueType) : Expr()

  /** Euclidean length (magnitude) of a [vector]; always [ValueType.NUMBER]. */
  data class Length(val vector: Expr) : Expr() {
    override val type
      get() = ValueType.NUMBER
  }

  enum class CmpOp {
    LT,
    GT,
    LE,
    GE,
    EQ,
    NEQ,
  }

  /** Compares two NUMBER operands; result is always [ValueType.BOOL]. */
  data class Compare(val op: CmpOp, val lhs: Expr, val rhs: Expr) : Expr() {
    override val type
      get() = ValueType.BOOL
  }

  /**
   * Selects [then] when [cond] holds, else [otherwise]. Polymorphic: both branches share [type]
   * (enforced by [SigilCompiler]); only the taken branch is evaluated at runtime.
   */
  data class If(val cond: Expr, val then: Expr, val otherwise: Expr, override val type: ValueType) :
      Expr()

  /**
   * Reads a property of the entity [subject] resolves to (the caster, or a raycast-hit entity);
   * [type] mirrors the accessor glyph's return type. [subject] is any [ValueType.ENTITY] expr; the
   * runtime takes the first entity it yields.
   */
  data class Read(val property: Property, val subject: Expr, override val type: ValueType) : Expr()

  /**
   * A control-flow sentinel: a bottom-typed ([ValueType.NEVER]) leaf that holds no value. Reaching it
   * during evaluation aborts — [abort] = false (`continue`) abandons just the enclosing effect;
   * [abort] = true (`break`) terminates the whole cast (the runtime drops any parked tail). It coerces
   * to any expected slot type, so it can fill any branch of an `if_else`.
   */
  data class Skip(val abort: Boolean = false) : Expr() {
    override val type
      get() = ValueType.NEVER
  }

  /**
   * A reference to a shared sub-expression (a "binding") in the Gambit value-reuse mechanism: the
   * binding is evaluated once per cast and reused by every gambit referencing it (snapshot-at-source-
   * time). [id] keys into [CompiledSigil.bindings]; [type] mirrors the bound subtree's type
   * (enforced by [SigilCompiler], so a gambit only fills a slot of its own type). The runtime
   * memoizes the binding on [com.dzero.lethe.spell.runtime.SpellContext], so reuse survives `timer`
   * delays for free.
   */
  data class Gambit(val id: BindingId, override val type: ValueType) : Expr()

  /**
   * Ray-casts from [origin] along [direction] and resolves to the centre of the first block hit
   * (or `Vec3.ZERO` on a miss). Always [ValueType.VEC3].
   */
  data class RayBlock(val origin: Expr, val direction: Expr) : Expr() {
    override val type
      get() = ValueType.VEC3
  }

  /** Assembles a vector from three scalar components. Always [ValueType.VEC3]. */
  data class MakeVec3(val x: Expr, val y: Expr, val z: Expr) : Expr() {
    override val type
      get() = ValueType.VEC3
  }

  /**
   * Ray-casts from [origin] along [direction] and resolves to the unit normal of the hit block's
   * face (or `Vec3.ZERO` on a miss). Always [ValueType.VEC3].
   */
  data class RayFacing(val origin: Expr, val direction: Expr) : Expr() {
    override val type
      get() = ValueType.VEC3
  }

  /**
   * Ray-casts from [origin] along [direction] and resolves to the first living entity hit (the ray
   * stops at the first solid block, so you can't target through walls). Always [ValueType.ENTITY],
   * set-valued 0..1.
   */
  data class RayEntity(val origin: Expr, val direction: Expr) : Expr() {
    override val type
      get() = ValueType.ENTITY
  }

  /**
   * Enumerates every block-centre position in the axis-aligned box spanned by [cornerA] and
   * [cornerB] (inclusive). Always [ValueType.LIST_VEC3] — fed to an iterable VEC3 effect slot, which
   * then maps the effect over each position. Cardinality is bounded later by the max-length cap
   * (stability-system subtask D).
   */
  data class Cube(val cornerA: Expr, val cornerB: Expr) : Expr() {
    override val type
      get() = ValueType.LIST_VEC3
  }

  /**
   * Spawns an arrow at [pos] (owned by the caster) and yields it as an [ValueType.ENTITY]. Effectful:
   * evaluating it spawns the entity, so it is reached once — as an effect's target — and a gambit
   * reuses the same handle. [noGravity] = true makes the flight a straight line (constant-velocity
   * intercepts hold). The arrow gets its velocity from a downstream effect, not here.
   */
  data class SummonArrow(val pos: Expr, val noGravity: Boolean) : Expr() {
    override val type
      get() = ValueType.ENTITY
  }

  /**
   * An entity selector — the target an effect acts on. `self` is a single [ValueType.ENTITY]
   * (0..1, also usable as an accessor subject); `area` is a [ValueType.LIST_ENTITY] (the entities
   * within [radius]), consumed by an effect's iterable target slot. `each` is the single
   * [ValueType.ENTITY] currently being acted on while an effect iterates its target set — only
   * meaningful inside that effect's value args (a `get_entity_*(each)` reads the iterated entity); it
   * resolves to nothing outside iteration.
   */
  data class Targets(val kind: TargetKind, val radius: Expr? = null, val center: Expr? = null) :
      Expr() {
    override val type
      get() =
          when (kind) {
            TargetKind.SELF -> ValueType.ENTITY
            // `each` is the current loop element, typed ⊤ (ANY): one surface glyph serves both an entity
            // loop and a position loop, the consuming slot picks how it resolves (entity → currentTarget,
            // vec3 → currentPos). See docs/for-each.md §6.
            TargetKind.EACH -> ValueType.ANY
            TargetKind.AREA -> ValueType.LIST_ENTITY
          }
  }

  enum class TargetKind {
    SELF,
    EACH,
    AREA,
  }

  enum class Property {
    COORDS,
    EYES,
    VIEW_DIRECTION,
    VELOCITY,
    HEALTH,
    MAX_HEALTH,
  }

  /**
   * The compile-time constant this expr folds to, or null if it depends on runtime state / is not
   * scalar.
   */
  fun constValue(): Double? =
      when (this) {
        is Num -> value
        is Read -> null
        is RayBlock -> null
        is RayFacing -> null
        is RayEntity -> null
        is Cube -> null
        is SummonArrow -> null
        is MakeVec3 -> null
        is Targets -> null
        is Compare -> null
        is If -> null
        is Skip -> null
        is Gambit -> null // depends on runtime state; never folded
        is Length -> null // depends on a runtime vec3
        is Arith -> {
          if (type != ValueType.NUMBER) null
          else {
            val a = lhs.constValue() ?: return null
            val b = rhs.constValue() ?: return null
            val r =
                when (op) {
                  Op.PLUS -> a + b
                  Op.MINUS -> a - b
                  Op.MUL -> a * b
                  Op.DIV -> if (b == 0.0) return null else a / b
                  Op.POW -> Math.pow(a, b)
                }
            if (r.isFinite()) r else null
          }
        }
      }

  fun describe(): String =
      when (this) {
        is Num ->
            if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
        is Arith -> "(${lhs.describe()} ${op.symbol} ${rhs.describe()})"
        is Read -> "${property.name.lowercase()}(${subject.describe()})"
        is RayBlock -> "ray_block(${origin.describe()}, ${direction.describe()})"
        is RayFacing -> "ray_facing(${origin.describe()}, ${direction.describe()})"
        is RayEntity -> "ray_entity(${origin.describe()}, ${direction.describe()})"
        is Cube -> "cube(${cornerA.describe()}, ${cornerB.describe()})"
        is SummonArrow -> "summon_arrow(${pos.describe()})"
        is MakeVec3 -> "vec3(${x.describe()}, ${y.describe()}, ${z.describe()})"
        is Targets -> {
          val args = listOfNotNull(radius, center).joinToString(", ") { it.describe() }
          kind.name.lowercase() + if (args.isEmpty()) "" else "($args)"
        }
        is Compare -> "(${lhs.describe()} ${op.symbol} ${rhs.describe()})"
        is If -> "if(${cond.describe()}, ${then.describe()}, ${otherwise.describe()})"
        is Skip -> if (abort) "break" else "continue"
        is Gambit -> "gambit#${id.raw}"
        is Length -> "length(${vector.describe()})"
      }
}

private val Expr.Op.symbol: String
  get() =
      when (this) {
        Expr.Op.PLUS -> "+"
        Expr.Op.MINUS -> "-"
        Expr.Op.MUL -> "*"
        Expr.Op.DIV -> "/"
        Expr.Op.POW -> "^"
      }

private val Expr.CmpOp.symbol: String
  get() =
      when (this) {
        Expr.CmpOp.LT -> "<"
        Expr.CmpOp.GT -> ">"
        Expr.CmpOp.LE -> "<="
        Expr.CmpOp.GE -> ">="
        Expr.CmpOp.EQ -> "=="
        Expr.CmpOp.NEQ -> "!="
      }
