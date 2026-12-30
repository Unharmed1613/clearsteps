package eu.clearsteps.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.LocalDate

const val START_GOAL = 7000

@Database(entities = [HourStepsEntity::class, GoalEntity::class], version = 1)
abstract class StepsDb : RoomDatabase() {
    abstract fun steps(): StepDao
    abstract fun goals(): GoalDao

    companion object {
        /** A new database starts with the goal of 7,000 from [today] on. */
        fun open(context: Context, name: String = "steps.db", today: () -> LocalDate): StepsDb =
            Room.databaseBuilder(context, StepsDb::class.java, name)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "INSERT INTO goal (validFrom, steps) VALUES (?, ?)",
                            arrayOf<Any>(today().toEpochDay(), START_GOAL),
                        )
                    }
                })
                .build()
    }
}
