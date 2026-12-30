package eu.clearsteps.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import eu.clearsteps.app.ui.AppNavigation
import eu.clearsteps.app.ui.theme.ClearStepsTheme

/** The widget opens the app with this, to show today. */
const val ACTION_OPEN_TODAY = "eu.clearsteps.app.OPEN_TODAY"

class MainActivity : ComponentActivity() {
    private var openToday by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClearStepsTheme { AppNavigation(openToday, onTodayOpened = { openToday = false }) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_OPEN_TODAY) openToday = true
    }
}
