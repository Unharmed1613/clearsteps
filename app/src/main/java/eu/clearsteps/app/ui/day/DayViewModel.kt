package eu.clearsteps.app.ui.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.UsualDay
import eu.clearsteps.app.core.usualDay
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DayState(
    val day: LocalDate,
    val steps: DaySteps,
    val usual: UsualDay?,
    /** Where the curve ends; null = the whole day. */
    val until: LocalTime?,
    val body: Body,
    val units: Units,
)

class DayViewModel(day: LocalDate, repository: StepRepository, settings: Settings, clock: () -> ZonedDateTime) : ViewModel() {
    val state = combine(repository.days(day.minusDays(365), day), settings.body, settings.units) { days, body, units ->
        val now = clock()
        DayState(
            day = day,
            steps = days.firstOrNull { it.day == day } ?: DaySteps(day, emptyMap()),
            usual = usualDay(day, days),
            until = if (day == now.toLocalDate()) now.toLocalTime() else null,
            body = body,
            units = units,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
