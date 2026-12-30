package eu.clearsteps.app.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.clearsteps.app.core.Body
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.core.Gap
import eu.clearsteps.app.core.Units
import eu.clearsteps.app.core.UsualDay
import eu.clearsteps.app.core.findGaps
import eu.clearsteps.app.core.usualDay
import eu.clearsteps.app.data.Settings
import eu.clearsteps.app.data.StepRepository
import eu.clearsteps.app.health.Access
import eu.clearsteps.app.health.StepSource
import eu.clearsteps.app.health.StepSync
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** How far back the usual day of "all days" looks. */
private const val HISTORY_DAYS = 365L

sealed interface TodayCard {
    data object NoAccess : TodayCard
    data object OldAndroid : TodayCard
    data object Widget : TodayCard
    data class Missing(val gap: Gap) : TodayCard
}

data class TodayState(
    val today: LocalDate,
    val time: LocalTime,
    val steps: DaySteps,
    val usual: UsualDay?,
    /** Seven days up to today, also the ones without data. */
    val week: List<DaySteps>,
    val goals: List<DatedGoal>,
    val body: Body,
    val units: Units,
    val card: TodayCard?,
)

private data class Moment(
    val now: ZonedDateTime,
    val access: Access,
    val background: Access,
    val countsItself: Boolean,
    val hasWidget: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(
    private val sync: StepSync,
    private val repository: StepRepository,
    private val settings: Settings,
    private val source: StepSource,
    private val clock: () -> ZonedDateTime,
    private val hasWidget: () -> Boolean,
) : ViewModel() {
    private val moment = MutableStateFlow(look())

    private val history = moment.map { it.now.toLocalDate() }.distinctUntilChanged()
        .flatMapLatest { repository.days(it.minusDays(HISTORY_DAYS), it) }

    private val person = combine(settings.body, settings.units, settings.backgroundAsked, ::Triple)

    val state: StateFlow<TodayState?> = combine(moment, history, repository.goals, person) { at, days, goals, (body, units, asked) ->
        val today = at.now.toLocalDate()
        val byDay = days.associateBy { it.day }
        val week = (6L downTo 0L).map { ago -> today.minusDays(ago).let { byDay[it] ?: DaySteps(it, emptyMap()) } }
        val card = when {
            at.access != Access.GRANTED -> TodayCard.NoAccess
            !at.countsItself && week.all { it.total == null } -> TodayCard.OldAndroid
            at.hasWidget && at.background != Access.GRANTED && !asked -> TodayCard.Widget
            // Older gaps are listed in the help only.
            else -> findGaps(listOf(today, today.minusDays(1)), days, at.now.toLocalDateTime())
                .firstOrNull()?.let(TodayCard::Missing)
        }
        TodayState(today, at.now.toLocalTime(), week.last(), usualDay(today, days), week, goals, body, units, card)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun look() = Moment(clock(), source.access(), source.backgroundAccess(), source.countsItself, hasWidget())

    /** A new look at the clock and the rights, then at Health Connect. */
    fun tick() {
        moment.value = look()
        viewModelScope.launch { sync.sync() }
    }

    fun notNow() {
        viewModelScope.launch { settings.setBackgroundAsked(true) }
    }
}
