package eu.clearsteps.app.ui.help

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.clearsteps.app.core.Gap
import eu.clearsteps.app.core.findGaps
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.health.StepSource
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HelpState(
    val today: LocalDate,
    val gaps: List<Gap>,
    val access: Boolean,
    val countsItself: Boolean,
)

class HelpViewModel(repository: StepRepository, private val source: StepSource, private val clock: () -> ZonedDateTime) : ViewModel() {
    private val access = MutableStateFlow(source.access())

    val state = combine(
        repository.days(clock().toLocalDate().minusDays(365), clock().toLocalDate()),
        access,
    ) { days, granted ->
        val now = clock()
        val today = now.toLocalDate()
        val gaps = findGaps((0L..6L).map(today::minusDays), days, now.toLocalDateTime())
        HelpState(today, gaps, granted == Access.GRANTED, source.countsItself)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** After coming back, the right may have changed. */
    fun look() {
        access.value = source.access()
    }
}
