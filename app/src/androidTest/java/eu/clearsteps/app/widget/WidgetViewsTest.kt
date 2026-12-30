package eu.clearsteps.app.widget

import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import eu.clearsteps.app.R
import eu.clearsteps.app.ui.englishContext
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetViewsTest {
    private val time = ZonedDateTime.of(2026, 12, 29, 21, 40, 0, 0, ZoneId.of("Europe/Berlin"))
    private val bars = List(7) { Bar(0.5f, reached = it % 2 == 0, hasData = true) }

    private fun show(content: WidgetContent): View =
        widgetViews(englishContext, content, is24Hour = true).apply(englishContext, FrameLayout(englishContext))

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    @Test fun numberAndUnit() {
        val view = show(WidgetContent(6240, asOf = null, isToday = true, bars = bars))
        assertEquals("6,240", view.text(R.id.widget_number))
        assertEquals("steps", view.text(R.id.widget_label))
    }

    @Test fun aStateOfTodayNamesItsTime() {
        val view = show(WidgetContent(6240, time, isToday = true, bars = bars))
        assertEquals("As of 21:40", view.text(R.id.widget_label))
    }

    @Test fun anOlderStateNamesItsDayToo() {
        val view = show(WidgetContent(6240, time, isToday = false, bars = bars))
        assertEquals("As of Tue, 21:40", view.text(R.id.widget_label))
    }

    @Test fun noDataShowsADash() {
        val view = show(WidgetContent(null, asOf = null, isToday = true, bars = bars))
        assertEquals("–", view.text(R.id.widget_number))
    }
}
