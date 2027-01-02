package eu.clearsteps.app.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import eu.clearsteps.app.ACTION_OPEN_TODAY
import eu.clearsteps.app.MainActivity
import eu.clearsteps.app.R
import eu.clearsteps.app.ui.Wording
import eu.clearsteps.app.ui.hourMinute
import eu.clearsteps.app.ui.theme.ClearDark
import eu.clearsteps.app.ui.theme.ClearLight
import java.time.format.TextStyle

private const val BAR_WIDTH = 40
private const val BAR_SPACE = 14
private const val BAR_HEIGHT = 200
private const val MIN_BAR = 6

/** The number, what it is or how old it is, and the last seven days as bars. */
fun widgetViews(context: Context, content: WidgetContent, is24Hour: Boolean): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_steps)
    val wording = Wording(context)
    val number = content.steps?.let(wording::number) ?: "–"
    val label = content.asOf?.let { asOf ->
        val time = hourMinute(asOf.toLocalTime(), wording.locale, is24Hour)
        val day = asOf.dayOfWeek.getDisplayName(TextStyle.SHORT, wording.locale)
        context.getString(R.string.widget_as_of, if (content.isToday) time else "$day, $time")
    } ?: context.resources.getQuantityString(R.plurals.steps_unit, content.steps ?: 0)
    views.setTextViewText(R.id.widget_number, number)
    views.setTextViewText(R.id.widget_label, label)
    // A picture is not mirrored by itself: today is at the end of the line, as in the app.
    val rightToLeft = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
    val days = if (rightToLeft) content.bars.reversed() else content.bars
    views.setImageViewBitmap(R.id.widget_bars_reached, bars(days) { it.reached })
    views.setImageViewBitmap(R.id.widget_bars_other, bars(days) { !it.reached })

    fun colour(id: Int, method: String, light: androidx.compose.ui.graphics.Color, dark: androidx.compose.ui.graphics.Color) =
        views.setColorInt(id, method, light.toArgb(), dark.toArgb())
    colour(R.id.widget_ground, "setColorFilter", ClearLight.surface, ClearDark.surfaceContainer)
    colour(R.id.widget_number, "setTextColor", ClearLight.onSurface, ClearDark.onSurface)
    colour(R.id.widget_label, "setTextColor", ClearLight.onSurfaceVariant, ClearDark.onSurfaceVariant)
    colour(R.id.widget_bars_reached, "setColorFilter", ClearLight.tertiary, ClearDark.tertiary)
    colour(R.id.widget_bars_other, "setColorFilter", ClearLight.outlineVariant, ClearDark.outlineVariant)

    val spoken = content.steps?.let(wording::stepsText) ?: context.getString(R.string.no_data_today)
    views.setContentDescription(R.id.widget_root, if (content.asOf == null) spoken else "$spoken, $label")
    val open = Intent(context, MainActivity::class.java)
        .setAction(ACTION_OPEN_TODAY)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    views.setOnClickPendingIntent(
        R.id.widget_root, PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE),
    )
    return views
}

/** White bars on nothing, so that the colour filter gives them any colour; a day without data has none. */
private fun bars(all: List<Bar>, draw: (Bar) -> Boolean): Bitmap {
    val bitmap = Bitmap.createBitmap(all.size * (BAR_WIDTH + BAR_SPACE) - BAR_SPACE, BAR_HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint().apply { color = android.graphics.Color.WHITE }
    all.forEachIndexed { i, bar ->
        if (!bar.hasData || !draw(bar)) return@forEachIndexed
        val left = i * (BAR_WIDTH + BAR_SPACE).toFloat()
        val height = maxOf(bar.fraction * BAR_HEIGHT, MIN_BAR.toFloat())
        canvas.drawRect(left, BAR_HEIGHT - height, left + BAR_WIDTH, BAR_HEIGHT.toFloat(), paint)
    }
    return bitmap
}
