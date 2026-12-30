package eu.clearsteps.app.health

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.clearsteps.app.R
import eu.clearsteps.app.ui.theme.ClearStepsTheme

private const val PRIVACY_POLICY = "https://clearapps.eu/clearsteps/privacy.html"

/** Health Connect opens this to show why clearsteps wants to read steps. */
class PermissionRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClearStepsTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(stringResource(R.string.rationale_title), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.rationale_steps))
                        Text(stringResource(R.string.rationale_stays))
                        TextButton(onClick = ::openPolicy) { Text(stringResource(R.string.privacy_policy)) }
                    }
                }
            }
        }
    }

    private fun openPolicy() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY)))
        } catch (e: ActivityNotFoundException) {
            // No browser on this phone; the text above says what matters.
        }
    }
}
