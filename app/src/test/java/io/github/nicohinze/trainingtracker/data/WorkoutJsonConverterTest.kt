package io.github.nicohinze.trainingtracker.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private fun workoutWithDetails(
    workout: Workout,
    exercises: List<Exercise> = emptyList(),
    completions: List<WorkoutCompletion> = emptyList(),
) = WorkoutWithDetails(workout, exercises, completions)

class WorkoutJsonConverterTest {
    @Test
    fun toJson_emptyList_producesEmptyWorkoutsArray() {
        val json = WorkoutJsonConverter.toJson(emptyList())
        val parsed = WorkoutJsonConverter.fromJson(json)
        assertEquals(0, parsed.size)
    }

    @Test
    fun roundtrip_singleWorkoutNoExercises() {
        val workout = Workout(name = "Rest Day", completionCount = 2, totalDurationSeconds = 600)
        val input = listOf(workoutWithDetails(workout))

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        val (parsedWorkout, parsedExercises, parsedCompletions) = result[0]
        assertEquals("Rest Day", parsedWorkout.name)
        assertEquals(2, parsedWorkout.completionCount)
        assertEquals(600L, parsedWorkout.totalDurationSeconds)
        assertEquals(0, parsedExercises.size)
        assertEquals(0, parsedCompletions.size)
    }

    @Test
    fun roundtrip_workoutWithExercises() {
        val workout = Workout(name = "Push Day", completionCount = 5, totalDurationSeconds = 3600)
        val exercises = listOf(
            Exercise(
                workoutId = 1,
                name = "Bench Press",
                sets = 3,
                amount = 10,
                type = ExerciseType.REPS,
                intensity = "80kg",
                pauseSeconds = 90,
                orderIndex = 0,
            ),
            Exercise(
                workoutId = 1,
                name = "Plank",
                sets = 2,
                amount = 60,
                type = ExerciseType.SECONDS,
                intensity = null,
                pauseSeconds = 30,
                orderIndex = 1,
            ),
        )
        val input = listOf(workoutWithDetails(workout, exercises))

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        val (_, parsedExercises) = result[0]
        assertEquals(2, parsedExercises.size)

        val first = parsedExercises[0]
        assertEquals("Bench Press", first.name)
        assertEquals(3, first.sets)
        assertEquals(10, first.amount)
        assertEquals(ExerciseType.REPS, first.type)
        assertEquals("80kg", first.intensity)
        assertEquals(90, first.pauseSeconds)
        assertEquals(0, first.orderIndex)

        val second = parsedExercises[1]
        assertEquals("Plank", second.name)
        assertEquals(2, second.sets)
        assertEquals(60, second.amount)
        assertEquals(ExerciseType.SECONDS, second.type)
        assertNull(second.intensity)
        assertEquals(30, second.pauseSeconds)
        assertEquals(1, second.orderIndex)
    }

    @Test
    fun roundtrip_multipleWorkouts() {
        val input = listOf(
            workoutWithDetails(
                Workout(name = "Push", completionCount = 1, totalDurationSeconds = 1800),
                listOf(
                    Exercise(
                        workoutId = 1,
                        name = "Press",
                        sets = 3,
                        amount = 8,
                        pauseSeconds = 60,
                        orderIndex = 0,
                    ),
                ),
            ),
            workoutWithDetails(
                Workout(name = "Pull", completionCount = 3, totalDurationSeconds = 2400),
                listOf(
                    Exercise(
                        workoutId = 2,
                        name = "Row",
                        sets = 4,
                        amount = 12,
                        pauseSeconds = 90,
                        orderIndex = 0,
                    ),
                    Exercise(
                        workoutId = 2,
                        name = "Curl",
                        sets = 3,
                        amount = 10,
                        intensity = "12kg",
                        pauseSeconds = 45,
                        orderIndex = 1,
                    ),
                ),
            ),
        )

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(2, result.size)
        assertEquals("Push", result[0].workout.name)
        assertEquals(1, result[0].exercises.size)
        assertEquals("Pull", result[1].workout.name)
        assertEquals(2, result[1].exercises.size)
    }

    @Test
    fun fromJson_missingOptionalFields_usesDefaults() {
        val json =
            """
            {
              "workouts": [
                {
                  "name": "Minimal",
                  "exercises": [
                    {
                      "name": "Pushups",
                      "sets": 3,
                      "amount": 20,
                      "pauseSeconds": 60,
                      "orderIndex": 0
                    }
                  ]
                }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        val (workout, exercises, completions) = result[0]
        assertEquals("Minimal", workout.name)
        assertEquals(0, workout.completionCount)
        assertEquals(0L, workout.totalDurationSeconds)
        assertEquals(1, exercises.size)
        assertEquals(ExerciseType.REPS, exercises[0].type)
        assertNull(exercises[0].intensity)
        assertEquals(0, completions.size)
    }

    @Test
    fun fromJson_noExercisesKey_treatsAsEmpty() {
        val json =
            """
            {
              "workouts": [
                {
                  "name": "Empty Workout",
                  "completionCount": 0,
                  "totalDurationSeconds": 0
                }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        assertEquals(0, result[0].exercises.size)
        assertEquals(0, result[0].completions.size)
    }

    @Test(expected = org.json.JSONException::class)
    fun fromJson_invalidJson_throws() {
        WorkoutJsonConverter.fromJson("not json")
    }

    @Test(expected = org.json.JSONException::class)
    fun fromJson_missingWorkoutsKey_throws() {
        WorkoutJsonConverter.fromJson("""{"data": []}""")
    }

    private fun singleExerciseJson(sets: Int = 3, amount: Int = 10, pauseSeconds: Int = 60, name: String = "Ex") =
        """
        {"workouts": [{"name": "W", "exercises": [
          {"name": "$name", "sets": $sets, "amount": $amount, "pauseSeconds": $pauseSeconds, "orderIndex": 0}
        ]}]}
        """.trimIndent()

    @Test(expected = IllegalArgumentException::class)
    fun fromJson_zeroSets_throws() {
        WorkoutJsonConverter.fromJson(singleExerciseJson(sets = 0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun fromJson_negativeAmount_throws() {
        WorkoutJsonConverter.fromJson(singleExerciseJson(amount = -5))
    }

    @Test(expected = IllegalArgumentException::class)
    fun fromJson_negativePause_throws() {
        WorkoutJsonConverter.fromJson(singleExerciseJson(pauseSeconds = -1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun fromJson_blankExerciseName_throws() {
        WorkoutJsonConverter.fromJson(singleExerciseJson(name = " "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun fromJson_blankWorkoutName_throws() {
        WorkoutJsonConverter.fromJson("""{"workouts": [{"name": ""}]}""")
    }

    @Test
    fun fromJson_zeroPause_isAccepted() {
        val result = WorkoutJsonConverter.fromJson(singleExerciseJson(pauseSeconds = 0))
        assertEquals(0, result[0].exercises[0].pauseSeconds)
    }

    @Test
    fun fromJson_parsedExercisesHaveZeroWorkoutId() {
        val json =
            """
            {
              "workouts": [
                {
                  "name": "Test",
                  "exercises": [
                    {
                      "name": "Ex",
                      "sets": 1,
                      "amount": 1,
                      "pauseSeconds": 30,
                      "orderIndex": 0
                    }
                  ]
                }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)
        assertEquals(0L, result[0].exercises[0].workoutId)
    }

    @Test
    fun roundtrip_preservesColor() {
        val color = 0xFF00AF07.toInt()
        val workout = Workout(name = "Green", color = color)
        val input = listOf(workoutWithDetails(workout))

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(color, result[0].workout.color)
    }

    @Test
    fun fromJson_missingColor_usesDefault() {
        val json =
            """
            {
              "workouts": [
                {
                  "name": "No Color",
                  "completionCount": 0,
                  "totalDurationSeconds": 0,
                  "exercises": []
                }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)
        assertEquals(DEFAULT_WORKOUT_COLOR, result[0].workout.color)
    }

    @Test
    fun roundtrip_multipleWorkoutsPreserveDifferentColors() {
        val input = listOf(
            workoutWithDetails(Workout(name = "Blue", color = 0xFF0087F3.toInt())),
            workoutWithDetails(Workout(name = "Red", color = 0xFFF41100.toInt())),
        )

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(0xFF0087F3.toInt(), result[0].workout.color)
        assertEquals(0xFFF41100.toInt(), result[1].workout.color)
    }

    @Test
    fun fromJson_legacyColors_areReplaced() {
        val json =
            """
            {
              "workouts": [
                { "name": "Blue", "color": ${0xFF2196F3.toInt()}, "exercises": [] },
                { "name": "Brown", "color": ${0xFF795548.toInt()}, "exercises": [] },
                { "name": "Orange", "color": ${0xFFFF9800.toInt()}, "exercises": [] }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)
        assertEquals(0xFF0087F3.toInt(), result[0].workout.color)
        assertEquals(0xFFFF3D00.toInt(), result[1].workout.color)
        assertEquals(0xFFFF9800.toInt(), result[2].workout.color)
    }

    @Test
    fun roundtrip_workoutWithCompletions() {
        val workout = Workout(name = "Push Day", completionCount = 2, totalDurationSeconds = 7200)
        val completions = listOf(
            WorkoutCompletion(workoutId = 1, completedAt = 1694534400000, durationSeconds = 3600),
            WorkoutCompletion(workoutId = 1, completedAt = 1694620800000, durationSeconds = 3600),
        )
        val input = listOf(workoutWithDetails(workout, completions = completions))

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        val (_, _, parsedCompletions) = result[0]
        assertEquals(2, parsedCompletions.size)
        assertEquals(1694534400000, parsedCompletions[0].completedAt)
        assertEquals(3600L, parsedCompletions[0].durationSeconds)
        assertEquals(1694620800000, parsedCompletions[1].completedAt)
        assertEquals(3600L, parsedCompletions[1].durationSeconds)
    }

    @Test
    fun fromJson_parsedCompletionsHaveZeroWorkoutId() {
        val json =
            """
            {
              "workouts": [
                {
                  "name": "Test",
                  "completions": [
                    {
                      "completedAt": 1694534400000,
                      "durationSeconds": 3600
                    }
                  ]
                }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)
        assertEquals(0L, result[0].completions[0].workoutId)
    }

    @Test
    fun fromJson_noCompletionsKey_treatsAsEmpty() {
        val json =
            """
            {
              "workouts": [
                {
                  "name": "Old Export",
                  "completionCount": 5,
                  "totalDurationSeconds": 9000,
                  "exercises": []
                }
              ]
            }
            """.trimIndent()

        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        assertEquals(0, result[0].completions.size)
    }

    @Test
    fun roundtrip_workoutWithExercisesAndCompletions() {
        val workout = Workout(name = "Full", completionCount = 1, totalDurationSeconds = 1800)
        val exercises = listOf(
            Exercise(
                workoutId = 1,
                name = "Squats",
                sets = 3,
                amount = 10,
                pauseSeconds = 60,
                orderIndex = 0,
            ),
        )
        val completions = listOf(
            WorkoutCompletion(workoutId = 1, completedAt = 1694534400000, durationSeconds = 1800),
        )
        val input = listOf(WorkoutWithDetails(workout, exercises, completions))

        val json = WorkoutJsonConverter.toJson(input)
        val result = WorkoutJsonConverter.fromJson(json)

        assertEquals(1, result.size)
        assertEquals("Full", result[0].workout.name)
        assertEquals(1, result[0].exercises.size)
        assertEquals("Squats", result[0].exercises[0].name)
        assertEquals(1, result[0].completions.size)
        assertEquals(1694534400000, result[0].completions[0].completedAt)
    }
}
