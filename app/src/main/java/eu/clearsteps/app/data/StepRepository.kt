package eu.clearsteps.app.data

import androidx.room.withTransaction
import eu.clearsteps.app.core.DatedGoal
import eu.clearsteps.app.core.DaySteps
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class StepRepository(private val db: StepsDb) {
    val goals: Flow<List<DatedGoal>> = db.goals().all()
        .map { rows -> rows.map { DatedGoal(LocalDate.ofEpochDay(it.validFrom), it.steps) } }
        .distinctUntilChanged()

    /** Days without data are missing. */
    fun days(from: LocalDate, toInclusive: LocalDate): Flow<List<DaySteps>> =
        db.steps().between(from.toEpochDay(), toInclusive.toEpochDay())
            .map { rows ->
                rows.groupBy { it.day }.map { (day, hours) ->
                    DaySteps(LocalDate.ofEpochDay(day), hours.associate { it.hour to it.steps })
                }
            }
            .distinctUntilChanged()

    val firstDay: Flow<LocalDate?> =
        db.steps().firstDay().map { it?.let(LocalDate::ofEpochDay) }.distinctUntilChanged()

    /** Overwrites the given hours and leaves the others alone. */
    suspend fun put(days: List<DaySteps>) = db.steps().put(days.flatMap(::rows))

    suspend fun setGoal(from: LocalDate, steps: Int?) =
        db.goals().put(listOf(GoalEntity(from.toEpochDay(), steps)))

    /** The hours only; the goals stay. */
    suspend fun deleteHistory() = db.steps().deleteAll()

    suspend fun replaceAll(days: List<DaySteps>, goals: List<DatedGoal>) = db.withTransaction {
        db.steps().deleteAll()
        db.goals().deleteAll()
        db.steps().put(days.flatMap(::rows))
        db.goals().put(goals.map { GoalEntity(it.validFrom.toEpochDay(), it.steps) })
    }

    private fun rows(day: DaySteps) =
        day.hours.map { (hour, steps) -> HourStepsEntity(day.day.toEpochDay(), hour, steps) }
}
