package eu.clearsteps.app.ui

import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import eu.clearsteps.app.App
import eu.clearsteps.app.R
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.health.READ_IN_BACKGROUND
import eu.clearsteps.app.health.openHealthConnect
import eu.clearsteps.app.health.openHealthPermissions
import eu.clearsteps.app.health.rememberStepAccess
import eu.clearsteps.app.info.InfoScreen
import eu.clearsteps.app.info.ThisApp
import eu.clearsteps.app.ui.day.DayScreen
import eu.clearsteps.app.ui.day.DayViewModel
import eu.clearsteps.app.ui.help.HelpScreen
import eu.clearsteps.app.ui.help.HelpViewModel
import eu.clearsteps.app.ui.history.HistoryScreen
import eu.clearsteps.app.ui.history.HistoryViewModel
import eu.clearsteps.app.ui.settings.Notice
import eu.clearsteps.app.ui.settings.SettingsActions
import eu.clearsteps.app.ui.settings.SettingsScreen
import eu.clearsteps.app.ui.settings.SettingsViewModel
import eu.clearsteps.app.ui.today.TodayActions
import eu.clearsteps.app.ui.today.TodayScreen
import eu.clearsteps.app.ui.today.TodayViewModel
import eu.clearsteps.app.ui.welcome.WelcomeScreen
import eu.clearsteps.app.ui.welcome.WelcomeViewModel
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

object Routes {
    const val WELCOME = "welcome"
    const val TODAY = "today"
    const val HISTORY = "history"
    const val DAY = "day/{epochDay}"
    const val SETTINGS = "settings"
    const val HELP = "help"
    const val INFO = "info"

    fun day(epochDay: Long) = "day/$epochDay"
}

/** [openToday] is set when the widget was tapped while the app showed another screen. */
@Composable
fun AppNavigation(openToday: Boolean = false, onTodayOpened: () -> Unit = {}) {
    val app = LocalContext.current.applicationContext as App
    // Read once: finishing the first steps navigates by itself.
    val start by produceState<String?>(null) {
        value = if (app.settings.setUp.first()) Routes.TODAY else Routes.WELCOME
    }
    val nav = rememberNavController()
    val from = start ?: return
    AppNavHost(nav, from)
    LaunchedEffect(openToday) {
        if (openToday) {
            nav.popBackStack(Routes.TODAY, inclusive = false)
            onTodayOpened()
        }
    }
}

@Composable
private fun AppNavHost(nav: NavHostController, start: String) {
    NavHost(nav, startDestination = start) {
        composable(Routes.WELCOME) { WelcomeRoute(onDone = { nav.navigate(Routes.TODAY) { popUpTo(Routes.WELCOME) { inclusive = true } } }) }
        composable(Routes.TODAY) { TodayRoute(nav) }
        composable(Routes.HISTORY) { HistoryRoute(nav) }
        composable(Routes.DAY, listOf(navArgument("epochDay") { type = NavType.LongType })) { entry ->
            DayRoute(nav, LocalDate.ofEpochDay(entry.arguments!!.getLong("epochDay")))
        }
        composable(Routes.SETTINGS) { SettingsRoute(nav) }
        composable(Routes.HELP) { HelpRoute(nav) }
        composable(Routes.INFO) { InfoScreen(ThisApp, onBack = dropUnlessResumed { nav.popBackStack() }) }
    }
}

@Composable
private fun WelcomeRoute(onDone: () -> Unit) {
    val app = LocalContext.current.applicationContext as App
    val model = viewModel { WelcomeViewModel(app.settings, app.repository, app.sync) { app.now().toLocalDate() } }
    val units by model.units.collectAsStateWithLifecycle()
    var granted by remember { mutableStateOf(app.source.access() == Access.GRANTED) }
    LifecycleResumeEffect(Unit) {
        granted = app.source.access() == Access.GRANTED
        if (granted) model.read()
        onPauseOrDispose {}
    }
    val access = rememberStepAccess { granted = app.source.access() == Access.GRANTED }
    units?.let { WelcomeScreen(it, granted, access::ask) { body, goal -> model.finish(body, goal, onDone) } }
}

@Composable
private fun TodayRoute(nav: NavHostController) {
    val app = LocalContext.current.applicationContext as App
    val model = viewModel {
        TodayViewModel(app.sync, app.repository, app.settings, app.source, app::now, app.widgets::hasWidget)
    }
    val state by model.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    // Health Connect writes at most once a minute, so more often brings nothing.
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.tick()
                delay(30_000)
            }
        }
    }
    val access = rememberStepAccess { model.tick() }
    val background = rememberStepAccess(READ_IN_BACKGROUND) {
        model.notNow()
        model.tick()
    }
    fun go(route: String) = nav.navigate(route) { launchSingleTop = true }
    state?.let {
        TodayScreen(
            it,
            TodayActions(
                onDay = { day -> go(Routes.day(day.toEpochDay())) },
                onHistory = { go(Routes.HISTORY) },
                onSettings = { go(Routes.SETTINGS) },
                onInfo = { go(Routes.INFO) },
                onHelp = { go(Routes.HELP) },
                onAllow = access::ask,
                onAllowBackground = background::ask,
                onNotNow = model::notNow,
            ),
        )
    }
}

@Composable
private fun HistoryRoute(nav: NavHostController) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val model = viewModel { HistoryViewModel(app.repository) { app.now().toLocalDate() } }
    val state by model.state.collectAsStateWithLifecycle()
    state?.let {
        HistoryScreen(
            it,
            remember { deviceWeekStart(context) },
            onDay = { day -> nav.navigate(Routes.day(day.toEpochDay())) { launchSingleTop = true } },
            onMonth = model::show,
            onBack = dropUnlessResumed { nav.popBackStack() },
        )
    }
}

@Composable
private fun DayRoute(nav: NavHostController, day: LocalDate) {
    val app = LocalContext.current.applicationContext as App
    val model = viewModel { DayViewModel(day, app.repository, app.settings, app::now) }
    val state by model.state.collectAsStateWithLifecycle()
    state?.let {
        DayScreen(
            it,
            onHelp = dropUnlessResumed { nav.navigate(Routes.HELP) },
            onBack = dropUnlessResumed { nav.popBackStack() },
        )
    }
}

@Composable
private fun HelpRoute(nav: NavHostController) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val model = viewModel { HelpViewModel(app.repository, app.source, app::now) }
    val state by model.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        model.look()
        onPauseOrDispose {}
    }
    val access = rememberStepAccess { model.look() }
    state?.let {
        HelpScreen(
            it,
            DateFormat.is24HourFormat(context),
            onAllow = access::ask,
            onHealthConnect = { openHealthConnect(context) },
            onBack = dropUnlessResumed { nav.popBackStack() },
        )
    }
}

@Composable
private fun SettingsRoute(nav: NavHostController) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val model = viewModel {
        SettingsViewModel(app.settings, app.repository, app.sync, app.source, app.backup, { app.now().toLocalDate() }) {
            app.widgets.refresh()
        }
    }
    val state by model.state.collectAsStateWithLifecycle()
    val notice by model.notice.collectAsStateWithLifecycle()
    val pending by model.pending.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        model.look()
        onPauseOrDispose {}
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        it?.let(model::export)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(model::read) }
    state?.let {
        SettingsScreen(
            it,
            SettingsActions(
                onBack = dropUnlessResumed { nav.popBackStack() },
                onGoal = model::setGoal,
                onBody = model::setBody,
                onUnits = model::setUnits,
                onSave = { save.launch(model.fileName) },
                // Some file providers do not call a .json file JSON.
                onRead = { open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                onDelete = model::delete,
                onHealthConnect = { openHealthConnect(context) },
                onPermissions = { openHealthPermissions(context) },
                onHelp = dropUnlessResumed { nav.navigate(Routes.HELP) },
            ),
        )
    }
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { model.pending.value = null },
            text = { Text(stringResource(R.string.read_warning)) },
            confirmButton = { TextButton(onClick = model::import) { Text(stringResource(R.string.replace)) } },
            dismissButton = {
                TextButton(onClick = { model.pending.value = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    notice?.let {
        val text = when (it) {
            Notice.SAVED -> R.string.notice_saved
            Notice.NOT_SAVED -> R.string.notice_not_saved
            Notice.READ -> R.string.notice_read
            Notice.TOO_NEW -> R.string.notice_too_new
            Notice.NOT_A_BACKUP -> R.string.notice_not_a_backup
            Notice.NOT_READ -> R.string.notice_not_read
            Notice.DELETED_NOT_READ -> R.string.notice_deleted_not_read
        }
        AlertDialog(
            onDismissRequest = { model.notice.value = null },
            text = { Text(stringResource(text)) },
            confirmButton = { TextButton(onClick = { model.notice.value = null }) { Text(stringResource(R.string.ok)) } },
        )
    }
}
