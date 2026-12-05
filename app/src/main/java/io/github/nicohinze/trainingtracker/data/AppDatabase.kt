package io.github.nicohinze.trainingtracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Workout::class, Exercise::class, WorkoutCompletion::class], version = 7)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN completionCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises RENAME COLUMN reps TO amount")
                db.execSQL("ALTER TABLE exercises ADD COLUMN type TEXT NOT NULL DEFAULT 'REPS'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN intensity TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN totalDurationSeconds INTEGER NOT NULL DEFAULT 0")
            }
        }

        // DEFAULT -14575885 = 0xFF2196F3 (Material Blue 500)
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN color INTEGER NOT NULL DEFAULT -14575885")
                db.execSQL(
                    """
                    CREATE TABLE workout_completions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        workoutId INTEGER NOT NULL,
                        completedAt INTEGER NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        FOREIGN KEY (workoutId) REFERENCES workouts(id) ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX index_workout_completions_workoutId ON workout_completions(workoutId)",
                )
                db.execSQL(
                    "CREATE INDEX index_workout_completions_completedAt ON workout_completions(completedAt)",
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                LEGACY_WORKOUT_COLOR_REPLACEMENTS.forEach { (old, new) ->
                    db.execSQL("UPDATE workouts SET color = ? WHERE color = ?", arrayOf<Any>(new, old))
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room
                .databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "workout_database",
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                ).build()
                .also { instance = it }
        }
    }
}
