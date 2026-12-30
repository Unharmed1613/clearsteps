package eu.clearsteps.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Only hours with data have a row. */
@Entity(tableName = "hour_steps", primaryKeys = ["day", "hour"])
data class HourStepsEntity(val day: Long, val hour: Int, val steps: Int)

@Entity(tableName = "goal")
data class GoalEntity(@PrimaryKey val validFrom: Long, val steps: Int?)
