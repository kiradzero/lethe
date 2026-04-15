package com.dzero.lethe.spell

/**
 * Defines the execution phase of a spell node.
 * Phases enforce structural constraints: edges can only go forward (or stay within a phase for merging).
 */
enum class NodePhase(val order: Int) {
    TRIGGER(0),     // Entry points — no inputs, define when the spell fires
    CONDITION(1),   // Filters — inputs from triggers or other conditions
    EFFECT(2),      // Actions — inputs from conditions
    TARGET(3),      // Scope — what the effect applies to
    TERMINATION(4), // End conditions — when the effect stops
}
