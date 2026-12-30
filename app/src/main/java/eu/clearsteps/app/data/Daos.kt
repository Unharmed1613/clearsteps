package eu.clearsteps.app.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface StepDao {
    @Query("SELECT * FROM hour_steps WHERE day BETWEEN :from AND :to ORDER BY day, hour")
    fun between(from: Long, to: Long): Flow<List<HourStepsEntity>>

    @Query("SELECT MIN(day) FROM hour_steps")
    fun firstDay(): Flow<Long?>

    @Upsert
    suspend fun put(hours: List<HourStepsEntity>)

    @Query("DELETE FROM hour_steps")
    suspend fun deleteAll()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goal ORDER BY validFrom")
    fun all(): Flow<List<GoalEntity>>

    @Upsert
    suspend fun put(goals: List<GoalEntity>)

    @Query("DELETE FROM goal")
    suspend fun deleteAll()
}
