package eu.clearsteps.app.ui

import android.text.format.DateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun format(day: LocalDate, skeleton: String, locale: Locale) =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(day)

/** "Wednesday, December 30". */
fun longDate(day: LocalDate, locale: Locale): String = format(day, "EEEEMMMMd", locale)

/** "December 30". */
fun dayAndMonth(day: LocalDate, locale: Locale): String = format(day, "MMMMd", locale)

/** "December 2026". */
fun monthName(month: YearMonth, locale: Locale): String = format(month.atDay(1), "LLLLyyyy", locale)

/** "10:00" or "10:00 AM"; 24 counts as midnight. */
fun hourText(hour: Int, locale: Locale, is24Hour: Boolean): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
    return DateTimeFormatter.ofPattern(pattern, locale).format(LocalTime.of(hour % 24, 0))
}

/** "14:05" or "2:05 PM". */
fun hourMinute(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
    val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
    return DateTimeFormatter.ofPattern(pattern, locale).format(time)
}
