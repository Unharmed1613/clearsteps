package eu.clearsteps.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import eu.clearsteps.app.data.StepRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class HistoryState(
    val month: YearMonth,
    val today: LocalDate,
    /** Null: nothing has been counted yet. */
    val firstDay: LocalDate?,
    val days: Map<LocalDate, DaySteps>,
    val goals: List<DatedGoal>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(repository: StepRepository, private val today: () -> LocalDate) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.from(today()))

    private val days = month.flatMapLatest { shown ->
        repository.days(shown.atDay(1), shown.atEndOfMonth())
    }

    val state = combine(month, days, repository.goals, repository.firstDay) { shown, list, goals, first ->
        HistoryState(shown, today(), first, list.associateBy { it.day }, goals)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun show(shown: YearMonth) {
        month.value = shown
    }
}
