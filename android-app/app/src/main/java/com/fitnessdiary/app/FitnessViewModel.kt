package com.fitnessdiary.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitnessdiary.app.data.FitnessRepository
import com.fitnessdiary.app.data.TenRmExercise
import com.fitnessdiary.app.data.TenRmRecord
import com.fitnessdiary.app.data.TenRmSession
import com.fitnessdiary.app.data.Workout
import com.fitnessdiary.app.data.WorkoutExercise
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

enum class AppPage {
    CALENDAR,
    WORKOUT,
    TEN_RM_LIST,
    TEN_RM_DETAIL,
    TEN_RM_EDITOR,
    CYCLE_SETUP,
}

data class TenRmDraft(
    val exercise: TenRmExercise,
    val weight: String = "",
    val reps: String = "",
    val unit: String = "кг",
)

class FitnessViewModel(
    context: Context,
    private val repository: FitnessRepository = FitnessRepository(context),
) : ViewModel() {
    private val preferences =
        context.applicationContext.getSharedPreferences("fitness_diary", Context.MODE_PRIVATE)

    var page by mutableStateOf(AppPage.CALENDAR)
        private set
    var workouts by mutableStateOf<List<Workout>>(emptyList())
        private set
    var workoutDates by mutableStateOf<Map<Int, LocalDate>>(emptyMap())
        private set
    var workoutExercises by mutableStateOf<List<WorkoutExercise>>(emptyList())
        private set
    var tenRmExercises by mutableStateOf<List<TenRmExercise>>(emptyList())
        private set
    var tenRmSessions by mutableStateOf<List<TenRmSession>>(emptyList())
        private set
    var archivedCycles by mutableStateOf(readArchivedCycles())
        private set
    var cycleSessionId by mutableStateOf(
        preferences.getInt(KEY_CYCLE_SESSION_ID, -1).takeIf { it > 0 },
    )
        private set
    var selectedWorkout by mutableStateOf<Workout?>(null)
        private set
    var selectedSessionId by mutableStateOf<Int?>(null)
        private set
    var cycleStart by mutableStateOf(
        preferences.getString(KEY_CYCLE_START, null)?.let(LocalDate::parse),
    )
        private set
    var cycleStartInput by mutableStateOf(cycleStart?.toString() ?: LocalDate.now().toString())
        private set
    var cycleFormat by mutableStateOf(preferences.getString(KEY_CYCLE_FORMAT, FORMAT_MON) ?: FORMAT_MON)
        private set
    var calendarMonth by mutableStateOf(
        preferences.getString(KEY_CALENDAR_MONTH, null)?.let(YearMonth::parse)
            ?: cycleStart?.let(YearMonth::from)
            ?: YearMonth.now(),
    )
        private set
    var rescheduleDate by mutableStateOf("")
        private set
    var shiftWorkouts by mutableStateOf(false)
        private set
    var draftPeriod by mutableStateOf(YearMonth.now().toString())
        private set
    var tenRmDrafts by mutableStateOf<List<TenRmDraft>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set

    val visibleArchivedCycles: List<ArchivedCycle>
        get() {
            val sessionIds = tenRmSessions.mapTo(mutableSetOf()) { it.id }
            return visibleCycles(archivedCycles, sessionIds)
        }

    val currentCycleVisible: Boolean
        get() = cycleStart != null && cycleSessionId != null &&
            tenRmSessions.any { it.id == cycleSessionId }

    val canStartCycleFromSelectedSession: Boolean
        get() = selectedSessionId?.let { id ->
            isCompleteSession(id) && id != cycleSessionId &&
                archivedCycles.none { it.sessionId == id }
        } == true

    init {
        page = if (cycleStart == null) AppPage.TEN_RM_LIST else AppPage.CALENDAR
        refreshData()
    }

    fun refreshData() = runTask { reloadData() }

    private suspend fun reloadData() {
        val result = withContext(Dispatchers.IO) {
            Triple(repository.workouts(), repository.tenRmExercises(), repository.tenRmSessions())
        }
        workouts = result.first
        workoutDates = readSchedule()
        val savedExercises = readTenRmExercises()
        tenRmExercises = (savedExercises + result.second)
            .distinctBy { "${it.day}:${it.id}" }
            .sortedWith(compareBy(TenRmExercise::day, TenRmExercise::id))
        if (result.second.isNotEmpty()) {
            preferences.edit().putString(KEY_TEN_RM_EXERCISES, encodeTenRmExercises(tenRmExercises)).apply()
        }
        tenRmSessions = result.third
        if (cycleStart != null && !preferences.contains(KEY_CYCLE_SESSION_ID)) {
            cycleSessionId = tenRmSessions.firstOrNull()?.id
            preferences.edit().putInt(KEY_CYCLE_SESSION_ID, cycleSessionId ?: -1).apply()
        }
        val legacyCycles = archivedCycles.filter { it.sessionId < 0 }
        if (legacyCycles.isNotEmpty()) {
            val olderSessions = tenRmSessions
                .filter { it.id != cycleSessionId }
                .asReversed()
                .takeLast(legacyCycles.size)
            val replacements = legacyCycles.takeLast(olderSessions.size)
                .zip(olderSessions)
                .associate { (cycle, session) ->
                cycle.start to cycle.copy(sessionId = session.id)
            }
            if (replacements.isNotEmpty()) {
                archivedCycles = archivedCycles.map { replacements[it.start] ?: it }
                preferences.edit()
                    .putString(KEY_ARCHIVED_CYCLES, encodeArchivedCycles(archivedCycles))
                    .apply()
            }
        }
        if (page == AppPage.CALENDAR && !currentCycleVisible) page = AppPage.TEN_RM_LIST
    }

    fun openCalendar() {
        page = if (currentCycleVisible) AppPage.CALENDAR else AppPage.TEN_RM_LIST
    }

    fun openTenRmList() {
        page = AppPage.TEN_RM_LIST
    }

    fun updateStatus(skipped: Boolean) {
        val workout = selectedWorkout ?: return
        runTask {
            withContext(Dispatchers.IO) {
                repository.setWorkoutStatus(workout.id, skipped)
            }
            reloadData()
            page = AppPage.CALENDAR
        }
    }

    fun openWorkout(workout: Workout) {
        selectedWorkout = workout
        workoutExercises = emptyList()
        rescheduleDate = workoutDate(
            workouts,
            workouts.indexOfFirst { it.id == workout.id },
            cycleStart ?: LocalDate.now(),
            workoutDates,
        ).toString()
        page = AppPage.WORKOUT
        runTask {
            workoutExercises = withContext(Dispatchers.IO) {
                repository.exercises(workout.id, cycleSessionId)
            }
        }
    }

    fun updateRescheduleDate(value: String) {
        rescheduleDate = value
    }

    fun updateShiftWorkouts(value: Boolean) {
        shiftWorkouts = value
    }

    fun applyReschedule() {
        val workout = selectedWorkout ?: return
        val index = workouts.indexOfFirst { it.id == workout.id }
        runTask {
            val newDate = LocalDate.parse(rescheduleDate)
            if (newDate < LocalDate.now()) {
                error = "Выбери сегодняшнюю или будущую дату"
                return@runTask
            }
            val result = rescheduleWorkout(
                workouts = workouts,
                index = index,
                newDate = newDate,
                cycleStart = cycleStart ?: error("Дата начала цикла не задана"),
                overrides = readSchedule(),
                shiftWeeks = shiftWorkouts,
            )
            if (result.error != null) {
                error = result.error
                return@runTask
            }
            val editor = preferences.edit()
            workouts.forEach { editor.remove(scheduleKey(it.id)) }
            result.dates.forEach { (id, date) -> editor.putString(scheduleKey(id), date.toString()) }
            editor.apply()
            workoutDates = result.dates
            page = AppPage.CALENDAR
        }
    }

    fun updateCycleStart(value: String) {
        cycleStartInput = value
    }

    fun updateCycleFormat(value: String) {
        cycleFormat = value
        cycleStartInput = runCatching { LocalDate.parse(cycleStartInput) }
            .getOrDefault(LocalDate.now())
            .let { nextCycleDate(it, value).toString() }
    }

    fun saveCycle() {
        runTask {
            val start = LocalDate.parse(cycleStartInput)
            val sessionId = selectedSessionId
                ?: error("Сначала сохрани полный замер 10ПМ")
            check(isCompleteSession(sessionId)) { "Заполни и сохрани все упражнения обоих дней 10ПМ" }
            val expectedDay = if (cycleFormat == FORMAT_TUE) {
                java.time.DayOfWeek.TUESDAY
            } else {
                java.time.DayOfWeek.MONDAY
            }
            check(start.dayOfWeek == expectedDay) {
                "Для выбранного графика дата начала должна быть ${if (cycleFormat == FORMAT_TUE) "во вторник" else "в понедельник"}"
            }
            val nextArchives = cycleStart?.takeIf { currentCycleVisible }?.let { previousStart ->
                archivedCycles + ArchivedCycle(
                    start = previousStart,
                    sessionId = cycleSessionId!!,
                    workouts = workouts.mapIndexed { index, workout ->
                        ArchivedWorkout(
                            date = workoutDate(workouts, index, previousStart, workoutDates),
                            number = workout.number,
                            completed = workout.completed,
                            skipped = workout.skipped,
                        )
                    },
                )
            } ?: archivedCycles
            withContext(Dispatchers.IO) {
                repository.resetWorkoutStatuses()
            }
            preferences.edit()
                .putString(KEY_CYCLE_START, start.toString())
                .putString(KEY_CYCLE_FORMAT, cycleFormat)
                .putString(KEY_CALENDAR_MONTH, YearMonth.from(start).toString())
                .putString(KEY_ARCHIVED_CYCLES, encodeArchivedCycles(nextArchives))
                .putInt(KEY_CYCLE_SESSION_ID, sessionId)
                .also { editor -> workouts.forEach { editor.remove(scheduleKey(it.id)) } }
                .apply()
            archivedCycles = nextArchives
            cycleSessionId = sessionId
            cycleStart = start
            calendarMonth = YearMonth.from(start)
            workoutDates = emptyMap()
            reloadData()
            page = AppPage.CALENDAR
        }
    }

    fun changeMonth(amount: Long) {
        calendarMonth = calendarMonth.plusMonths(amount)
        preferences.edit().putString(KEY_CALENDAR_MONTH, calendarMonth.toString()).apply()
    }

    fun openTenRmSession(id: Int) {
        selectedSessionId = id
        page = AppPage.TEN_RM_DETAIL
    }

    fun beginNewTenRm() {
        selectedSessionId = null
        draftPeriod = YearMonth.now().toString()
        tenRmDrafts = tenRmExercises.map(::TenRmDraft)
        error = null
        page = AppPage.TEN_RM_EDITOR
    }

    fun beginEditTenRm(id: Int) {
        val session = tenRmSessions.firstOrNull { it.id == id } ?: return
        selectedSessionId = id
        draftPeriod = session.period.take(7)
        val existing = session.records.associateBy { "${it.day}:${it.exerciseId}" }
        tenRmDrafts = tenRmExercises.map { exercise ->
            val record = existing["${exercise.day}:${exercise.id}"]
            TenRmDraft(
                exercise = exercise,
                weight = record?.weight?.formatWeight().orEmpty(),
                reps = record?.reps?.toString().orEmpty(),
                unit = record?.unit ?: "кг",
            )
        }
        error = null
        page = AppPage.TEN_RM_EDITOR
    }

    fun updateDraftPeriod(value: String) {
        draftPeriod = value
    }

    fun updateDraft(index: Int, weight: String, reps: String, unit: String) {
        tenRmDrafts = tenRmDrafts.mapIndexed { i, draft ->
            if (i == index) draft.copy(weight = weight, reps = reps, unit = unit) else draft
        }
    }

    fun saveTenRm() = runTask {
        val parsed = tenRmDrafts.mapNotNull { draft ->
            val weightText = draft.weight.trim().replace(',', '.')
            val repsText = draft.reps.trim()
            if (weightText.isEmpty() && repsText.isEmpty()) return@mapNotNull null
            val weight = weightText.toDoubleOrNull()
            val reps = repsText.toIntOrNull()
            if (weight == null || weight <= 0 || reps == null || reps <= 0) {
                error = "Проверь вес и количество повторений для заполненных упражнений"
                return@runTask
            }
            TenRmRecord(
                exerciseId = draft.exercise.id,
                day = draft.exercise.day,
                name = draft.exercise.name,
                weight = weight,
                reps = reps,
                unit = draft.unit,
            )
        }
        val period = YearMonth.parse(draftPeriod).toString()
        selectedSessionId = withContext(Dispatchers.IO) {
            repository.saveTenRmSession(selectedSessionId, period, parsed)
        }
        reloadData()
    }

    fun startCycleFromTenRm() {
        val id = selectedSessionId ?: return
        if (!isCompleteSession(id)) {
            error = "Сначала сохрани веса и повторы всех упражнений обоих дней"
            return
        }
        if (id == cycleSessionId || archivedCycles.any { it.sessionId == id }) return
        cycleStartInput = nextCycleDate(LocalDate.now(), cycleFormat).toString()
        page = AppPage.CYCLE_SETUP
    }

    fun deleteTenRm(id: Int) = runTask {
        withContext(Dispatchers.IO) { repository.deleteTenRmSession(id) }
        reloadData()
        page = AppPage.TEN_RM_LIST
    }

    fun clearError() {
        error = null
    }

    private fun readArchivedCycles(): List<ArchivedCycle> {
        val encoded = preferences.getString(KEY_ARCHIVED_CYCLES, "[]") ?: "[]"
        val array = JSONArray(encoded)
        return (0 until array.length()).map { cycleIndex ->
            val cycle = array.getJSONObject(cycleIndex)
            val archivedWorkouts = cycle.getJSONArray("workouts")
            ArchivedCycle(
                start = LocalDate.parse(cycle.getString("start")),
                sessionId = cycle.optInt("sessionId", -1),
                workouts = (0 until archivedWorkouts.length()).map { workoutIndex ->
                    val workout = archivedWorkouts.getJSONObject(workoutIndex)
                    ArchivedWorkout(
                        date = LocalDate.parse(workout.getString("date")),
                        number = workout.getInt("number"),
                        completed = workout.getBoolean("completed"),
                        skipped = workout.getBoolean("skipped"),
                    )
                },
            )
        }
    }

    private fun encodeArchivedCycles(cycles: List<ArchivedCycle>): String =
        JSONArray().apply {
            cycles.forEach { cycle ->
                put(
                    JSONObject()
                        .put("start", cycle.start.toString())
                    .put("sessionId", cycle.sessionId)
                    .put(
                            "workouts",
                            JSONArray().apply {
                                cycle.workouts.forEach { workout ->
                                    put(
                                        JSONObject()
                                            .put("date", workout.date.toString())
                                            .put("number", workout.number)
                                            .put("completed", workout.completed)
                                            .put("skipped", workout.skipped),
                                    )
                                }
                            },
                        ),
                )
            }
        }.toString()

    private fun isCompleteSession(id: Int): Boolean {
        val records = tenRmSessions.firstOrNull { it.id == id }?.records.orEmpty()
        return hasCompleteTenRmRecords(records, tenRmExercises)
    }

    private fun readTenRmExercises(): List<TenRmExercise> {
        val encoded = preferences.getString(KEY_TEN_RM_EXERCISES, "[]") ?: "[]"
        val array = JSONArray(encoded)
        return (0 until array.length()).map { index ->
            val exercise = array.getJSONObject(index)
            TenRmExercise(exercise.getInt("id"), exercise.getInt("day"), exercise.getString("name"))
        }
    }

    private fun encodeTenRmExercises(exercises: List<TenRmExercise>): String =
        JSONArray().apply {
            exercises.forEach { exercise ->
                put(
                    JSONObject()
                        .put("id", exercise.id)
                        .put("day", exercise.day)
                        .put("name", exercise.name),
                )
            }
        }.toString()

    private fun readSchedule(): Map<Int, LocalDate> =
        workouts.mapNotNull { workout ->
            preferences.getString(scheduleKey(workout.id), null)?.let {
                workout.id to LocalDate.parse(it)
            }
        }.toMap()

    private fun runTask(block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            error = null
            try {
                block()
            } catch (exception: Exception) {
                error = exception.message ?: "Не удалось выполнить операцию"
            } finally {
                busy = false
            }
        }
    }

    companion object {
        private const val KEY_CYCLE_START = "cycle_start"
        private const val KEY_CYCLE_FORMAT = "cycle_format"
        private const val KEY_CALENDAR_MONTH = "calendar_month"
        private const val KEY_ARCHIVED_CYCLES = "archived_cycles"
        private const val KEY_CYCLE_SESSION_ID = "cycle_session_id"
        private const val KEY_TEN_RM_EXERCISES = "ten_rm_exercises"
        private const val KEY_SCHEDULE_PREFIX = "workout_date_"
        const val FORMAT_MON = "mon"
        const val FORMAT_TUE = "tue"

        fun factory(context: Context) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FitnessViewModel(context.applicationContext) as T
        }

        private fun scheduleKey(id: Int) = "$KEY_SCHEDULE_PREFIX$id"
    }
}
