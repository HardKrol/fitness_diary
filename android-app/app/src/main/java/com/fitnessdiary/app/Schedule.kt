package com.fitnessdiary.app

import com.fitnessdiary.app.data.Workout
import com.fitnessdiary.app.data.TenRmExercise
import com.fitnessdiary.app.data.TenRmRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek

data class ArchivedWorkout(
    val date: LocalDate,
    val number: Int,
    val completed: Boolean,
    val skipped: Boolean,
)

data class ArchivedCycle(
    val start: LocalDate,
    val sessionId: Int,
    val workouts: List<ArchivedWorkout>,
)

internal fun visibleCycles(cycles: List<ArchivedCycle>, tenRmSessionIds: Set<Int>) =
    cycles.filter { it.sessionId in tenRmSessionIds }

internal fun hasCompleteTenRmRecords(
    records: List<TenRmRecord>,
    exercises: List<TenRmExercise>,
): Boolean =
    exercises.isNotEmpty() && exercises.all { exercise ->
        records.any {
            it.day == exercise.day && it.exerciseId == exercise.id &&
                it.weight > 0 && it.reps > 0
        }
    }

internal data class RescheduleResult(
    val dates: Map<Int, LocalDate>,
    val error: String? = null,
)

internal fun workoutDate(
    workouts: List<Workout>,
    index: Int,
    start: LocalDate,
    overrides: Map<Int, LocalDate>,
): LocalDate {
    val workout = workouts[index]
    return overrides[workout.id]
        ?: start.plusWeeks(index / 3L).plusDays((index % 3 * 2).toLong())
}

internal fun nextCycleDate(date: LocalDate, format: String): LocalDate {
    val firstDay = if (format == "tue") DayOfWeek.TUESDAY else DayOfWeek.MONDAY
    return date.with(TemporalAdjusters.nextOrSame(firstDay))
}

internal fun isTenRmWeek(date: LocalDate, cycleStart: LocalDate): Boolean {
    val weekStart = cycleStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val beforeStart = weekStart.minusWeeks(1)
    val afterStart = weekStart.plusDays(42)
    return date >= beforeStart && date < weekStart ||
        date >= afterStart && date < afterStart.plusWeeks(1)
}

internal fun rescheduleWorkout(
    workouts: List<Workout>,
    index: Int,
    newDate: LocalDate,
    cycleStart: LocalDate,
    overrides: Map<Int, LocalDate>,
    shiftWeeks: Boolean,
): RescheduleResult {
    if (index !in workouts.indices) {
        return RescheduleResult(overrides, "Не удалось определить тренировку")
    }

    val dates = overrides.toMutableMap()
    if (!shiftWeeks) {
        dates[workouts[index].id] = newDate
    } else {
        val weekStart = index / 3 * 3
        val position = index % 3
        val shiftedStart = newDate.minusDays((position * 2).toLong())
        val currentEnd = minOf(weekStart + 2, workouts.lastIndex)
        val nextStart = weekStart + 3
        val nextEnd = minOf(weekStart + 5, workouts.lastIndex)

        for (i in weekStart..currentEnd) {
            if (!workouts[i].skipped) {
                dates[workouts[i].id] = shiftedStart.plusDays(((i - weekStart) * 2).toLong())
            }
        }

        val activeCurrent = (weekStart..currentEnd).filter { !workouts[it].skipped }
        val activeNext = if (nextStart <= nextEnd) {
            (nextStart..nextEnd).filter { !workouts[it].skipped }
        } else {
            emptyList()
        }
        val lastCurrentDate = activeCurrent.lastOrNull()?.let { dates[workouts[it].id] }
        val firstNextDate = activeNext.firstOrNull()?.let {
            dates[workouts[it].id] ?: workoutDate(workouts, it, cycleStart, dates)
        }
        if (
            lastCurrentDate != null &&
            firstNextDate != null &&
            ChronoUnit.DAYS.between(lastCurrentDate, firstNextDate) < 2
        ) {
            for (i in nextStart..nextEnd) {
                if (!workouts[i].skipped) {
                    dates[workouts[i].id] = shiftedStart.plusDays(
                        (6 + (i - nextStart) * 2).toLong(),
                    )
                }
            }
        }
    }

    val activeDates = workouts.indices
        .filter { !workouts[it].skipped }
        .map { workoutDate(workouts, it, cycleStart, dates) }
        .sorted()
    if (activeDates.zipWithNext().any { (first, second) ->
            ChronoUnit.DAYS.between(first, second) < 2
        }
    ) {
        return RescheduleResult(overrides, "Между активными тренировками должен быть минимум один день отдыха")
    }
    return RescheduleResult(dates)
}

internal fun monthCalendarDates(month: LocalDate): List<LocalDate> {
    val first = month.withDayOfMonth(1)
    val start = first.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val days = (first.lengthOfMonth() + first.dayOfWeek.value - 1)
    val count = ((days + 6) / 7) * 7
    return (0 until count).map { start.plusDays(it.toLong()) }
}
