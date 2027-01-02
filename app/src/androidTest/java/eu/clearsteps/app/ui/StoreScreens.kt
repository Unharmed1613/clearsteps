package eu.clearsteps.app.ui

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Display
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.util.LocalePreferences
import androidx.test.platform.app.InstrumentationRegistry
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Gap
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.goalOn
import eu.clearsteps.app.core.usualDay
import eu.clearsteps.app.data.DecodeResult
import eu.clearsteps.app.data.ExportFile
import eu.clearsteps.app.data.body
import eu.clearsteps.app.data.daySteps
import eu.clearsteps.app.data.decodeExport
import eu.clearsteps.app.data.goals
import eu.clearsteps.app.info.InfoScreen
import eu.clearsteps.app.info.ThisApp
import eu.clearsteps.app.ui.day.DayScreen
import eu.clearsteps.app.ui.day.DayState
import eu.clearsteps.app.ui.help.HelpScreen
import eu.clearsteps.app.ui.help.HelpState
import eu.clearsteps.app.ui.history.HistoryScreen
import eu.clearsteps.app.ui.history.HistoryState
import eu.clearsteps.app.ui.settings.SettingsActions
import eu.clearsteps.app.ui.settings.SettingsScreen
import eu.clearsteps.app.ui.settings.SettingsState
import eu.clearsteps.app.ui.theme.ClearStepsTheme
import eu.clearsteps.app.ui.today.TodayActions
import eu.clearsteps.app.ui.today.TodayCard
import eu.clearsteps.app.ui.today.TodayScreen
import eu.clearsteps.app.ui.today.TodayState
import eu.clearsteps.app.ui.welcome.WelcomeScreen
import eu.clearsteps.app.widget.Bar
import eu.clearsteps.app.widget.WidgetContent
import eu.clearsteps.app.widget.widgetViews
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/**
 * Draws the pictures for the store and the website, nothing is tested here. Only runs with `-e store true`.
 * Shows the invented days of files/store.json on a fixed Thursday and leaves the data of the app alone.
 * `-e languages en-US,de-DE`, `-e screens today,dark`, `-e height 2280`, `-e font 1.0`, `-e display <id>`.
 * Writes files/store/<language>-<screen>.png.
 */
class StoreScreens {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val arguments = InstrumentationRegistry.getArguments()
    private val files = instrumentation.targetContext.filesDir
    private val today = LocalDate.of(2026, 12, 31)
    private val time = LocalTime.of(14, 5)

    private data class Shot(val language: String, val screen: String)

    /** On a display of its own when `-e display` names one, so that other apps cannot cover it. */
    private fun open(): ComponentActivity = instrumentation.startActivitySync(
        Intent(instrumentation.targetContext, ComponentActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ActivityOptions.makeBasic()
            .setLaunchDisplayId(arguments.getString("display")?.toInt() ?: Display.DEFAULT_DISPLAY).toBundle(),
    ) as ComponentActivity

    /** Drawn by hand: waiting for the display to show each screen takes seconds on a busy emulator. */
    private fun picture(activity: ComponentActivity): Bitmap {
        val view = activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        instrumentation.runOnMainSync { view.draw(Canvas(bitmap)) }
        return bitmap
    }

    @Test
    fun draw() {
        assumeTrue(arguments.getString("store") == "true")
        val file = (decodeExport(File(files, "store.json").readText()) as DecodeResult.Ok).file
        val languages = arguments.getString("languages", "en-US").split(",")
        val screens = arguments.getString("screens", "today,dark,history,day,settings").split(",")
        val height = arguments.getString("height", "2280").toInt()
        val font = arguments.getString("font", "1.0").toFloat()
        val out = File(files, "store").apply { mkdirs() }
        val shots = languages.flatMap { language -> screens.map { Shot(language, it) } }
        var shot by mutableStateOf(shots.first())
        val activity = open()
        instrumentation.runOnMainSync {
            activity.setContent {
                // Without the bars of the system, whatever the size of the screen.
                val size = with(LocalDensity.current) { Modifier.requiredSize(1080.toDp(), height.toDp()) }
                Box(Modifier.consumeWindowInsets(WindowInsets.safeDrawing).then(size)) {
                    key(shot) { In(shot, activity, font) { Screen(shot.screen, file.daySteps(), file) } }
                }
            }
        }
        for (next in shots) {
            instrumentation.runOnMainSync { shot = next }
            compose.waitForIdle()
            val picture = picture(activity)
            File(out, "${next.language}-${next.screen}.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        instrumentation.runOnMainSync { activity.finish() }
    }

    @Composable
    private fun In(shot: Shot, activity: Context, font: Float, content: @Composable () -> Unit) {
        val night = if (shot.screen.startsWith("dark")) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        val config = Configuration(activity.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(shot.language))
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        val rtl = config.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        CompositionLocalProvider(
            LocalContext provides activity.createConfigurationContext(config),
            LocalConfiguration provides config,
            LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            LocalDensity provides Density(LocalDensity.current.density, font),
        ) { ClearStepsTheme(content) }
    }

    @Composable
    private fun Screen(name: String, days: List<DaySteps>, file: ExportFile) {
        val byDay = days.associateBy { it.day }
        val goals = file.goals()
        fun state(card: TodayCard?) = TodayState(
            today, time, byDay.getValue(today), usualDay(today, days), (6L downTo 0L).map { byDay.getValue(today.minusDays(it)) },
            goals, file.body(), Units.METRIC, card,
        )
        when (name) {
            "today", "dark" -> TodayScreen(state(null), TodayActions())
            "card" -> TodayScreen(state(TodayCard.Widget), TodayActions())
            "noaccess" -> TodayScreen(state(TodayCard.NoAccess), TodayActions())
            "history" -> HistoryScreen(
                HistoryState(YearMonth.from(today), today, days.minOf { it.day }, byDay, goals),
                weekStartOf(LocalePreferences.getFirstDayOfWeek(LocalConfiguration.current.locales[0])), {}, {}, {},
            )
            "day" -> {
                val day = today.minusDays(2)
                DayScreen(DayState(day, byDay.getValue(day), usualDay(day, days), null, file.body(), Units.METRIC), {}, {})
            }
            "settings", "darksettings" -> SettingsScreen(
                SettingsState(goals.goalOn(today), file.body(), Units.METRIC, access = true, background = false, revision = 0),
                SettingsActions(),
            )
            "help" -> HelpScreen(
                HelpState(today, listOf(Gap(today, 9, 13), Gap(today.minusDays(1), 10, 18), Gap(today.minusDays(4), 10, 18)), access = false, countsItself = false),
                is24Hour = true, {}, {}, {},
            )
            "welcome" -> WelcomeScreen(Units.METRIC, granted = false, {}) { _, _ -> }
            "info", "darkinfo" -> InfoScreen(ThisApp, onBack = {})
            "widget", "darkwidget" -> AndroidView({ context ->
                val bars = List(7) { Bar(0.4f + it * 0.1f, reached = it % 2 == 0, hasData = true) }
                val asOf = today.minusDays(1).atTime(21, 40).atZone(ZoneId.of("Europe/Berlin"))
                FrameLayout(context).apply {
                    val side = (170 * resources.displayMetrics.density).toInt()
                    for ((i, content) in listOf(WidgetContent(6240, null, true, bars), WidgetContent(6240, asOf, false, bars)).withIndex()) {
                        addView(
                            widgetViews(context, content, is24Hour = true).apply(context, this),
                            FrameLayout.LayoutParams(side, side).apply { leftMargin = i * (side + 30) },
                        )
                    }
                }
            })
            else -> error("no screen $name")
        }
    }
}
