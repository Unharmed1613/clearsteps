package eu.clearsteps.app.ui

import android.content.Context
import eu.clearsteps.app.R
import eu.clearsteps.app.core.Basis
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.UsualDay
import eu.clearsteps.app.core.roundForSentence
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

private const val METERS_PER_MILE = 1609.344

/** Sentences and numbers in the language of [context]. */
class Wording(private val context: Context) {
    val locale: Locale get() = context.resources.configuration.locales[0]

    fun number(value: Int): String = NumberFormat.getIntegerInstance(locale).format(value)

    fun stepsText(steps: Int): String =
        context.resources.getQuantityString(R.plurals.steps, steps, number(steps))

    fun distanceText(meters: Double, units: Units): String {
        val format = NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 1
        }
        return when (units) {
            Units.METRIC -> context.getString(R.string.approx_km, format.format(meters / 1000))
            Units.IMPERIAL -> context.getString(R.string.approx_mi, format.format(meters / METERS_PER_MILE))
        }
    }

    fun minutesText(minutes: Int): String =
        if (minutes < 60) context.getString(R.string.approx_min, number(minutes))
        else context.getString(R.string.approx_h_min, number(minutes / 60), number(minutes % 60))

    fun kilocaloriesText(kilocalories: Int): String = context.getString(R.string.approx_kcal, number(kilocalories))

    fun usualSentence(day: LocalDate, usual: UsualDay?, time: LocalTime): String {
        if (usual == null) return context.getString(R.string.usual_not_yet)
        val steps = roundForSentence(usual.at(time))
        return when {
            steps == 0 -> context.getString(R.string.usual_hardly_any)
            usual.basis == Basis.WEEKDAY -> context.getString(
                R.string.usual_weekday,
                context.resources.getStringArray(R.array.on_weekdays)[day.dayOfWeek.value - 1],
                number(steps),
            )
            else -> context.getString(R.string.usual_all_days, number(steps))
        }
    }
}
