package io.github.nicohinze.trainingtracker.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

val WORKOUT_COLORS = listOf(
    0xFFF41100.toInt(), // Red
    0xFFFF3D00.toInt(), // Deep Orange
    0xFFFF9800.toInt(), // Orange
    0xFFFFBF00.toInt(), // Amber
    0xFFFFEB3B.toInt(), // Yellow
    0xFFC6FF00.toInt(), // Lime A400
    0xFF76FF03.toInt(), // Light Green A400
    0xFF00AF07.toInt(), // Green
    0xFF00E676.toInt(), // Green A400
    0xFF1DE9B6.toInt(), // Teal A400
    0xFF009688.toInt(), // Teal
    0xFF00BCD4.toInt(), // Cyan
    0xFF00B0FF.toInt(), // Light Blue A400
    0xFF0087F3.toInt(), // Blue
    0xFF003FA1.toInt(), // Navy
    0xFF001CB5.toInt(), // Indigo
    0xFF651FFF.toInt(), // Deep Purple A400
    0xFF4200B7.toInt(), // Deep Purple
    0xFFAA00FF.toInt(), // Purple A700
    0xFF9600B0.toInt(), // Purple
    0xFFD500F9.toInt(), // Purple A400
    0xFFFF00FF.toInt(), // Magenta
    0xFF880048.toInt(), // Maroon
    0xFFE9004F.toInt(), // Pink
    0xFFFF1744.toInt(), // Red A400
)

val DEFAULT_WORKOUT_COLOR = 0xFF0087F3.toInt() // Blue

// Maps the workout colors of version 1.4.0 to their more saturated successors.
// Brown and Blue Grey were removed and are mapped to the closest remaining hue.
// No new color equals an old one, so the replacements cannot affect each other.
val LEGACY_WORKOUT_COLOR_REPLACEMENTS = mapOf(
    0xFF2196F3.toInt() to 0xFF0087F3.toInt(), // Blue
    0xFF4CAF50.toInt() to 0xFF00AF07.toInt(), // Green
    0xFFF44336.toInt() to 0xFFF41100.toInt(), // Red
    0xFF9C27B0.toInt() to 0xFF9600B0.toInt(), // Purple
    0xFFE91E63.toInt() to 0xFFE9004F.toInt(), // Pink
    0xFF795548.toInt() to 0xFFFF3D00.toInt(), // Brown -> Deep Orange
    0xFF607D8B.toInt() to 0xFF00B0FF.toInt(), // Blue Grey -> Light Blue A400
)

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val completionCount: Int = 0,
    val totalDurationSeconds: Long = 0,
    val color: Int = DEFAULT_WORKOUT_COLOR,
)

enum class ExerciseType {
    REPS,
    SECONDS,
}

@Entity(
    tableName = "exercises",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId")],
)
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val name: String,
    val sets: Int,
    val amount: Int,
    val type: ExerciseType = ExerciseType.REPS,
    val intensity: String? = null,
    val pauseSeconds: Int,
    val orderIndex: Int = 0,
)

@Entity(
    tableName = "workout_completions",
    foreignKeys = [
        ForeignKey(
            entity = Workout::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId"), Index("completedAt")],
)
data class WorkoutCompletion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val completedAt: Long,
    val durationSeconds: Long,
)

data class WorkoutWithDetails(
    @Embedded val workout: Workout,
    @Relation(parentColumn = "id", entityColumn = "workoutId")
    val exercises: List<Exercise>,
    @Relation(parentColumn = "id", entityColumn = "workoutId")
    val completions: List<WorkoutCompletion>,
)
