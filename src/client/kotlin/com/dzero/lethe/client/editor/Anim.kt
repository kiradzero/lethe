package com.dzero.lethe.client.editor

import kotlin.math.exp

/**
 * Frame-rate-independent exponential ease of [cur] toward [target] (S2 infra; reused by S3–S5).
 * Each frame moves a fraction `1 − e^(−rate·dt)` of the remaining gap, so the result is independent
 * of frame rate and retarget-safe (changing [target] mid-flight just bends the curve). [dt] in seconds;
 * [rate] is how fast (higher = snappier — ≈10 settles in ~0.25 s).
 */
fun approach(cur: Float, target: Float, dt: Float, rate: Float): Float =
    cur + (target - cur) * (1f - exp(-rate * dt))
