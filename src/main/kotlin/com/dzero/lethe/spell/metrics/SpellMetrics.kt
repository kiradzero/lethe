package com.dzero.lethe.spell.metrics

import com.dzero.lethe.spell.compiler.CompiledCondition
import com.dzero.lethe.spell.compiler.CompiledSigil
import com.dzero.lethe.spell.compiler.CompiledTarget
import kotlin.math.exp
import kotlin.math.pow

// Pure metric functions over a compiled sigil. All tuning constants live in Tuning;
// only the shapes are load-bearing, the numbers are placeholders for playtest calibration.
object SpellMetrics {

    object Tuning {
        const val LAMBDA = 0.3      // λ — per extra effect-composition level in ξ
        const val KAPPA = 1.0       // κ — global mana dial (structural part)
        const val ALPHA = 1.4       // α — superlinear exponent for structural mana
        const val MAG_C = 1.0       // c — magnitude cost coefficient
        const val MAG_Q = 1.2       // q — magnitude cost exponent (per numeric parameter)
        const val DRIFT_SCALE = 0.25 // φ scale in the drift cliff
        const val DRIFT_EXP = 4.0   // quartic steepness of the drift cliff
    }

    data class Metrics(
        val xi: Double,
        val structuralMana: Double,
        val magnitudeMana: Double,
    ) {
        val totalMana: Double get() = structuralMana + magnitudeMana

        // φ = θ/ξ. With ξ = 0 (no real structure) harmony is unbounded: nothing can drift.
        fun harmony(theta: Double): Double =
            if (xi <= 0.0) Double.POSITIVE_INFINITY else theta / xi

        fun driftProbability(theta: Double): Double = driftProbability(harmony(theta))
    }

    fun compute(sigil: CompiledSigil): Metrics {
        val xi = xi(sigil.target)
        val structural = Tuning.KAPPA * xi.pow(Tuning.ALPHA)
        val magnitude = magnitudeMana(sigil.target)
        return Metrics(xi, structural, magnitude)
    }

    // ξ = ( Σ_e base_e · breadth · (1 + λ(depth_e − 1)) / Π_{c∈effect}(1+sel_c) ) / Π_{c∈target}(1+sel_c)
    // v1: effects never nest, so depth_e = 1 and the λ term is inert but kept for correctness.
    private fun xi(target: CompiledTarget): Double {
        val breadth = target.glyph.xi
        val sum = target.effects.sumOf { effect ->
            val baseE = effect.glyph.xi
            val depth = 1
            val term = baseE * breadth * (1.0 + Tuning.LAMBDA * (depth - 1))
            term / selectivity(effect.conditions)
        }
        return sum / selectivity(target.conditions)
    }

    // Magnitude part: each numeric parameter contributes c · value^q, independent of conditions.
    // M5.1: magnitudes are now exprs. Constant-foldable ones keep value pricing; dynamic ones
    // (accessor-based, e.g. max_health − health) contribute 0 for now — per-magnitude cost
    // formulas (e.g. e^n, min(0, n−100)) are a later pass.
    private fun magnitudeMana(target: CompiledTarget): Double {
        var sum = target.effects.sumOf { e -> e.args.sumOf { magCost(it.constValue() ?: 0.0) } }
        target.radius?.constValue()?.let { sum += magCost(it) } // range is a numeric parameter too
        return sum
    }

    private fun magCost(value: Double): Double =
        if (value <= 0.0) 0.0 else Tuning.MAG_C * value.pow(Tuning.MAG_Q)

    // Π_c (1 + sel_c): each condition's selectivity (stored in GlyphDef.xi) discounts ξ.
    private fun selectivity(conditions: List<CompiledCondition>): Double =
        conditions.fold(1.0) { acc, c -> acc * (1.0 + c.glyph.xi) }

    // P(drift) = exp(−(φ/scale)^exp). Infinite φ (ξ=0) → 0.
    fun driftProbability(phi: Double): Double {
        if (phi.isInfinite()) return 0.0
        if (phi <= 0.0) return 1.0
        return exp(-(phi / Tuning.DRIFT_SCALE).pow(Tuning.DRIFT_EXP))
    }
}
