package eu.clearsteps.app.health

import org.junit.Assert.assertEquals
import org.junit.Test

class StepAccessTest {
    /** Behaves like Android: a dialog for the first two requests, silence afterwards. */
    private class Android {
        var denials = 0
        var dialogs = 0
        var settings = 0
        lateinit var request: AccessRequest

        init {
            request = AccessRequest(
                launch = {
                    if (denials < 2) {
                        dialogs++
                        denials++
                    }
                    request.answered(granted = false)
                },
                showsRationale = { denials == 1 },
                openSettings = { settings++ },
            )
        }
    }

    @Test fun theSettingsOpenOnceAndroidStopsAsking() {
        val android = Android()
        android.request.ask()
        android.request.ask()
        assertEquals(2, android.dialogs)
        assertEquals(0, android.settings)
        android.request.ask()
        assertEquals(1, android.settings)
    }

    @Test fun aGrantNeedsNoSettings() {
        var settings = 0
        lateinit var request: AccessRequest
        request = AccessRequest(launch = { request.answered(true) }, showsRationale = { false }, openSettings = { settings++ })
        request.ask()
        assertEquals(0, settings)
    }
}
