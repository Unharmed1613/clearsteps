package eu.clearsteps.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.UsualDay
import java.time.LocalTime

/** The day as a curve, with the usual day pale behind it. [until] ends today's curve; null = a whole day. */
@Composable
fun DayLine(steps: DaySteps, usual: UsualDay?, until: LocalTime?) {
    val context = LocalContext.current
    val wording = Wording(context)
    val course = steps.cumulative()
    val total = steps.total
    val description = if (total == null) {
        stringResource(R.string.day_line_empty)
    } else if (usual == null) {
        stringResource(R.string.day_line, wording.stepsText(total))
    } else {
        stringResource(R.string.day_line_usual, wording.stepsText(total), wording.stepsText(usual.cumulative.last().toInt()))
    }
    val line = MaterialTheme.colorScheme.primary
    val pale = MaterialTheme.colorScheme.outlineVariant
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.fillMaxWidth().height(120.dp).semantics { contentDescription = description }) {
        val top = maxOf(course.last().toDouble(), usual?.cumulative?.last() ?: 0.0, 1.0)
        val inset = 3.dp.toPx()
        val height = size.height - 2 * inset
        fun point(hours: Float, value: Double) =
            Offset(hours / 24f * size.width, inset + height * (1 - (value / top).toFloat()))

        fun path(points: List<Offset>) = Path().apply {
            points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        }
        // Time runs the other way in right-to-left layouts.
        scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
            drawLine(base, point(0f, 0.0), point(24f, 0.0), 1.dp.toPx())
            val style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            usual?.let { u -> drawPath(path(u.cumulative.mapIndexed { h, v -> point(h.toFloat(), v) }), pale, style = style) }
            if (total != null) {
                val end = until?.let { it.hour + it.minute / 60f } ?: 24f
                val marks = (0..24).filter { it <= end }.map { point(it.toFloat(), course[it].toDouble()) }
                val last = if (until != null) listOf(point(end, total.toDouble())) else emptyList()
                drawPath(path(marks + last), line, style = style)
            }
        }
    }
}
