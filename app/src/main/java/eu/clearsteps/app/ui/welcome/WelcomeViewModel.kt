package eu.clearsteps.app.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.health.StepSync
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WelcomeViewModel(
    private val settings: Settings,
    private val repository: StepRepository,
    private val sync: StepSync,
    private val today: () -> LocalDate,
) : ViewModel() {
    val units = settings.units.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun finish(body: Body, goal: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            settings.setBody(body)
            repository.setGoal(today(), goal)
            settings.setSetUp(true)
            onDone()
        }
    }

    /** Reads right after the permission, so that today is filled when it appears. */
    fun read() {
        viewModelScope.launch { sync.sync() }
    }
}
