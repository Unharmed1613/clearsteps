package eu.clearsteps.app.ui

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun format(day: LocalDate, skeleton: String, locale: Locale) =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(day)

/** "Wednesday, December 30". */
fun longDate(day: LocalDate, locale: Locale): String = format(day, "EEEEMMMMd", locale)
