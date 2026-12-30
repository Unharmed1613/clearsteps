package eu.clearsteps.app.health

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.health.connect.HealthConnectManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

/** The state of one request: once Android stops showing its dialog, the settings take over. */
class AccessRequest(
    private val launch: () -> Unit,
    private val showsRationale: () -> Boolean,
    private val openSettings: () -> Unit,
    private val onResult: () -> Unit = {},
) {
    private var rationaleBefore = false

    fun ask() {
        rationaleBefore = showsRationale()
        launch()
    }

    fun answered(granted: Boolean) {
        // No reason to explain before and none after: Android has not asked at all.
        if (!granted && !rationaleBefore && !showsRationale()) openSettings()
        onResult()
    }
}

class StepAccess(private val request: AccessRequest) {
    fun ask() = request.ask()
}

/** Asks for [permission]; [onResult] runs after every answer. */
@Composable
fun rememberStepAccess(permission: String = READ_STEPS, onResult: () -> Unit): StepAccess {
    val context = LocalContext.current
    val result by rememberUpdatedState(onResult)
    val holder = remember { arrayOfNulls<AccessRequest>(1) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        holder[0]?.answered(granted)
    }
    return remember(context, permission) {
        val request = AccessRequest(
            launch = { launcher.launch(permission) },
            showsRationale = { context.activity()?.shouldShowRequestPermissionRationale(permission) == true },
            openSettings = { openHealthPermissions(context) },
            onResult = { result() },
        )
        holder[0] = request
        StepAccess(request)
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** The page of Health Connect with the rights of this app. */
fun openHealthPermissions(context: Context) = start(
    context,
    Intent(HealthConnectManager.ACTION_MANAGE_HEALTH_PERMISSIONS)
        .putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName),
)

fun openHealthConnect(context: Context) = start(context, Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"))

private fun start(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // A system without Health Connect settings; there is nowhere else to go.
    }
}
