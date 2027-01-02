package eu.clearsteps.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import java.time.DayOfWeek
import java.util.Locale

/** Short names of the weekdays, or single letters for all seven when one does not fit into [width] pixels. */
@Composable
fun weekdayStyle(locale: Locale, width: Int, style: TextStyle = MaterialTheme.typography.labelSmall): java.time.format.TextStyle {
    val measurer = rememberTextMeasurer()
    val fits = remember(measurer, locale, width, style) {
        DayOfWeek.entries.all {
            val name = it.getDisplayName(java.time.format.TextStyle.SHORT, locale)
            measurer.measure(name, style, softWrap = false, constraints = Constraints()).size.width <= width
        }
    }
    return if (fits) java.time.format.TextStyle.SHORT else java.time.format.TextStyle.NARROW_STANDALONE
}
