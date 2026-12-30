package eu.clearsteps.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.util.Log
import eu.clearsteps.app.App
import java.time.Instant
import kotlinx.coroutines.launch

/** The widget with the steps of today and the week. What it shows comes from [Widgets]. */
class StepsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    /** The last one is gone, and with it the need for the job. */
    override fun onDisabled(context: Context) = refresh(context)
}

class NewDayReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = refresh(context)
}

private fun BroadcastReceiver.refresh(context: Context) {
    val app = context.applicationContext as App
    val pending = goAsync()
    app.scope.launch {
        try {
            app.widgets.refresh()
        } finally {
            pending.finish()
        }
    }
}

class AndroidWidgetHost(private val context: Context) : WidgetHost {
    /** Null on devices that have no widgets. */
    private val manager: AppWidgetManager? = context.getSystemService(AppWidgetManager::class.java)

    override fun widgetIds(): IntArray =
        manager?.getAppWidgetIds(ComponentName(context, StepsWidget::class.java)) ?: intArrayOf()

    override fun show(id: Int, content: WidgetContent) {
        try {
            manager?.updateAppWidget(id, widgetViews(context, content, DateFormat.is24HourFormat(context)))
        } catch (e: RuntimeException) {
            // As when the system is gone or refuses the size: a sync must not fail over a widget.
            Log.w("clearsteps", "The widget was not updated", e)
        }
    }
}

/** Not exact and without waking the device: nobody sees the widget before it wakes by itself. */
fun planNewDay(context: Context, at: Instant?) {
    val manager = context.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(
        context, 0, Intent(context, NewDayReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    if (at == null) manager.cancel(intent)
    else manager.setWindow(AlarmManager.RTC, at.toEpochMilli(), 10 * 60_000L, intent)
}
