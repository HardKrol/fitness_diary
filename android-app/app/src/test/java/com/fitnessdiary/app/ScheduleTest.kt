package com.fitnessdiary.app

import com.fitnessdiary.app.data.Workout
import com.fitnessdiary.app.data.TenRmExercise
import com.fitnessdiary.app.data.TenRmRecord
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    @Test
    fun monthCalendarIncludesWholeWeeks() {
        val days = monthCalendarDates(LocalDate.of(2026, 11, 1))

        assertEquals(DayOfWeek.MONDAY, days.first().dayOfWeek)
        assertEquals(0, days.size % 7)
        assertTrue(days.first() < LocalDate.of(2026, 11, 1))
        assertTrue(days.last() > LocalDate.of(2026, 11, 30))
    }

    @Test
    fun tenRmWeeksSurroundSixWeekCycle() {
        val start = LocalDate.of(2026, 11, 25)

        assertTrue(isTenRmWeek(LocalDate.of(2026, 11, 16), start))
        assertTrue(isTenRmWeek(LocalDate.of(2027, 1, 4), start))
        assertTrue(!isTenRmWeek(LocalDate.of(2026, 11, 23), start))
        assertTrue(!isTenRmWeek(LocalDate.of(2027, 1, 11), start))
    }

    @Test
    fun nextCycleDateUsesSelectedTrainingDay() {
        assertEquals(
            LocalDate.of(2026, 11, 30),
            nextCycleDate(LocalDate.of(2026, 11, 25), "mon"),
        )
        assertEquals(
            LocalDate.of(2026, 12, 1),
            nextCycleDate(LocalDate.of(2026, 11, 25), "tue"),
        )
        assertEquals(
            LocalDate.of(2026, 11, 30),
            nextCycleDate(LocalDate.of(2026, 11, 30), "mon"),
        )
    }

    @Test
    fun cycleRequiresEveryTenRmExerciseToBeSaved() {
        val exercises = listOf(
            TenRmExercise(1, 1, "Жим"),
            TenRmExercise(2, 2, "Тяга"),
        )
        val dayOneOnly = listOf(
            TenRmRecord(1, 1, "Жим", 50.0, 10, "кг"),
        )
        val complete = dayOneOnly + TenRmRecord(2, 2, "Тяга", 40.0, 10, "кг")

        assertTrue(!hasCompleteTenRmRecords(dayOneOnly, exercises))
        assertTrue(hasCompleteTenRmRecords(complete, exercises))
    }

    @Test
    fun archivedCycleIsHiddenWhenItsTenRmSessionIsDeleted() {
        val cycle = ArchivedCycle(
            start = LocalDate.of(2026, 11, 2),
            sessionId = 12,
            workouts = emptyList(),
        )

        assertEquals(listOf(cycle), visibleCycles(listOf(cycle), setOf(12)))
        assertTrue(visibleCycles(listOf(cycle), emptySet()).isEmpty())
    }

    @Test
    fun shiftingPreservesMinimumRestAcrossTheNextWeek() {
        val workouts = workouts()
        val result = rescheduleWorkout(
            workouts = workouts,
            index = 1,
            newDate = LocalDate.of(2026, 11, 6),
            cycleStart = LocalDate.of(2026, 11, 2),
            overrides = emptyMap(),
            shiftWeeks = true,
        )

        assertNull(result.error)
        assertEquals(LocalDate.of(2026, 11, 4), result.dates[workouts[0].id])
        assertEquals(LocalDate.of(2026, 11, 6), result.dates[workouts[1].id])
        assertEquals(LocalDate.of(2026, 11, 8), result.dates[workouts[2].id])
        assertEquals(LocalDate.of(2026, 11, 10), result.dates[workouts[3].id])
    }

    @Test
    fun invalidSingleWorkoutMoveIsRejected() {
        val workouts = workouts()
        val result = rescheduleWorkout(
            workouts = workouts,
            index = 0,
            newDate = LocalDate.of(2026, 11, 3),
            cycleStart = LocalDate.of(2026, 11, 2),
            overrides = emptyMap(),
            shiftWeeks = false,
        )

        assertNotNull(result.error)
        assertTrue(result.dates.isEmpty())
    }

    @Test
    fun skippedWorkoutDoesNotBlockAnActiveWorkoutOnSameDate() {
        val workouts = workouts().mapIndexed { index, workout ->
            if (index == 1) workout.copy(skipped = true) else workout
        }
        val result = rescheduleWorkout(
            workouts = workouts,
            index = 0,
            newDate = LocalDate.of(2026, 11, 4),
            cycleStart = LocalDate.of(2026, 11, 2),
            overrides = emptyMap(),
            shiftWeeks = false,
        )

        assertNull(result.error)
        assertEquals(LocalDate.of(2026, 11, 4), result.dates[workouts[0].id])
    }

    private fun workouts() = (0 until 18).map { index ->
        Workout(
            id = index + 1,
            week = index / 3 + 1,
            number = index % 3 + 1,
            completed = false,
            skipped = false,
        )
    }
}
