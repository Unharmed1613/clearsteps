package eu.clearsteps.app.ui

import eu.clearsteps.app.core.Units
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.roundToInt

private const val CM_PER_INCH = 2.54
private const val KG_PER_POUND = 0.45359237

private val HEIGHT_CM = 100..250
private val WEIGHT_KG = 25.0..300.0
private val STEP_CM = 30.0..150.0
private val GOAL = 500..100_000

/** [value] is null for an empty field (valid, skipped) and for a wrong entry (not valid). */
data class Parsed<T>(val value: T?, val valid: Boolean)

private fun <T> skipped() = Parsed<T>(null, true)
private fun <T> wrong() = Parsed<T>(null, false)
private fun <T> within(value: T?, ok: (T) -> Boolean) = if (value != null && ok(value)) Parsed(value, true) else wrong()

private fun decimal(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

fun parseHeightCm(text: String): Parsed<Int> =
    if (text.isBlank()) skipped() else within(text.trim().toIntOrNull()) { it in HEIGHT_CM }

fun parseHeightImperial(feet: String, inches: String): Parsed<Int> {
    if (feet.isBlank() && inches.isBlank()) return skipped()
    val ft = feet.trim().toIntOrNull() ?: return wrong()
    val inch = if (inches.isBlank()) 0 else inches.trim().toIntOrNull() ?: return wrong()
    if (inch !in 0..11) return wrong()
    return within(((ft * 12 + inch) * CM_PER_INCH).roundToInt()) { it in HEIGHT_CM }
}

fun parseWeight(text: String, units: Units): Parsed<Double> {
    if (text.isBlank()) return skipped()
    val kg = decimal(text)?.let { if (units == Units.IMPERIAL) it * KG_PER_POUND else it }
    return within(kg) { it in WEIGHT_KG }
}

fun parseStepLength(text: String, units: Units): Parsed<Double> {
    if (text.isBlank()) return skipped()
    val cm = decimal(text)?.let { if (units == Units.IMPERIAL) it * CM_PER_INCH else it }
    return within(cm) { it in STEP_CM }
}

/** A goal cannot be skipped: the field starts with 7,000. */
fun parseGoal(text: String): Parsed<Int> = within(text.trim().toIntOrNull()) { it in GOAL }

fun feetAndInches(cm: Int): Pair<String, String> {
    val inches = (cm / CM_PER_INCH).roundToInt()
    return (inches / 12).toString() to (inches % 12).toString()
}

private fun short(value: Double): String =
    BigDecimal(value).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

fun weightField(kg: Double, units: Units): String = short(if (units == Units.IMPERIAL) kg / KG_PER_POUND else kg)

fun stepLengthField(cm: Double, units: Units): String = short(if (units == Units.IMPERIAL) cm / CM_PER_INCH else cm)
