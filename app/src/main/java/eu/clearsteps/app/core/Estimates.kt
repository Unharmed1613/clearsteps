package eu.clearsteps.app.core

import kotlin.math.roundToInt

// Formulas and sources: docs/adr/0004-estimates.md.
private const val STEP_PER_HEIGHT = 0.414
private const val STEPS_PER_MINUTE = 100.0
private const val WALKING_MET = 3.0

data class Body(val heightCm: Int?, val weightKg: Double?, val stepLengthCm: Double?) {
    fun distanceMeters(steps: Int): Double? {
        val stepCm = stepLengthCm ?: heightCm?.let { it * STEP_PER_HEIGHT } ?: return null
        return steps * stepCm / 100
    }

    fun kilocalories(steps: Int): Int? =
        weightKg?.let { (WALKING_MET * it * (steps / STEPS_PER_MINUTE / 60)).roundToInt() }
}

fun walkingMinutes(steps: Int): Int = (steps / STEPS_PER_MINUTE).roundToInt()

enum class Units { METRIC, IMPERIAL }

fun defaultUnits(country: String): Units =
    if (country in setOf("US", "GB", "LR", "MM")) Units.IMPERIAL else Units.METRIC
