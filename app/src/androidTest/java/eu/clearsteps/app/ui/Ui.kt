package eu.clearsteps.app.ui

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.test.core.app.ApplicationProvider
import eu.clearsteps.app.ui.theme.ClearStepsTheme
import java.util.Locale

/** English, whatever the emulator is set to. */
val englishContext: Context = ApplicationProvider.getApplicationContext<Context>().let { context ->
    val config = Configuration(context.resources.configuration).apply { setLocale(Locale.US) }
    context.createConfigurationContext(config)
}

fun ComposeContentTestRule.setEnglishContent(content: @Composable () -> Unit) = setContent {
    CompositionLocalProvider(
        LocalContext provides englishContext,
        LocalConfiguration provides englishContext.resources.configuration,
    ) { ClearStepsTheme(content) }
}
