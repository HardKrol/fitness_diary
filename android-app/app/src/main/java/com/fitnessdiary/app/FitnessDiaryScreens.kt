package com.fitnessdiary.app

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitnessdiary.app.data.TenRmRecord
import com.fitnessdiary.app.data.TenRmSession
import com.fitnessdiary.app.data.Workout
import com.fitnessdiary.app.data.WorkoutExercise
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Orange = androidx.compose.ui.graphics.Color(0xFFFF9B4A)
private val Purple = androidx.compose.ui.graphics.Color(0xFFAD8CFF)
private val Green = androidx.compose.ui.graphics.Color(0xFF63D391)
private val Red = androidx.compose.ui.graphics.Color(0xFFFF7373)
private val Muted = androidx.compose.ui.graphics.Color(0xFFA9A5B1)
private val CardColor = androidx.compose.ui.graphics.Color(0xFF1B1A20)
private val LineColor = androidx.compose.ui.graphics.Color(0xFF2B2931)

@Composable
fun CalendarScreen(viewModel: FitnessViewModel) {
    val cycleStart = viewModel.cycleStart.takeIf { viewModel.currentCycleVisible }
    val workouts = viewModel.workouts
    val completed = workouts.count { it.completed }
    val skipped = workouts.count { it.skipped }
    val dates = if (cycleStart == null) emptyMap() else workouts.mapIndexed { index, workout ->
        workout.id to workoutDate(workouts, index, cycleStart, viewModel.workoutDates)
    }.toMap()
    val today = LocalDate.now()
    val titleMonth = viewModel.calendarMonth.format(
        DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru")),
    ).replaceFirstChar { it.uppercase(Locale("ru")) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 18.dp,
            top = 20.dp,
            end = 18.dp,
            bottom = 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text("Календарь", style = MaterialTheme.typography.headlineMedium)
                    Text(titleMonth, color = Muted)
                }
                Row {
                    TextButton(onClick = { viewModel.changeMonth(-1) }) { Text("‹", fontSize = 26.sp) }
                    TextButton(onClick = { viewModel.changeMonth(1) }) { Text("›", fontSize = 26.sp) }
                }
            }
        }
        item {
            ProgressHero(completed, skipped, workouts.size)
        }
        item {
            CalendarGrid(
                month = viewModel.calendarMonth,
                dates = dates,
                workouts = workouts,
                archivedCycles = viewModel.visibleArchivedCycles,
                today = today,
                cycleStart = cycleStart,
                onWorkoutClick = viewModel::openWorkout,
            )
        }
        item {
            Text("■  Текущий цикл    ■  Предыдущие циклы", color = Muted, style = MaterialTheme.typography.bodySmall)
            Text("■  Неделя замеров 10ПМ", color = Purple, style = MaterialTheme.typography.bodySmall)
        }
        item {
            Text("Ближайшая тренировка", style = MaterialTheme.typography.titleLarge)
        }
        val nextWorkout = workouts.firstOrNull { !it.completed && !it.skipped }
        if (nextWorkout != null) {
            item {
                val index = workouts.indexOf(nextWorkout)
                val date = if (cycleStart == null) null else
                    workoutDate(workouts, index, cycleStart, dates)
                UpcomingWorkoutCard(nextWorkout, date, viewModel::openWorkout)
            }
        } else {
            item { EmptyCard("Цикл завершён") }
        }
    }
}

@Composable
private fun ProgressHero(completed: Int, skipped: Int, total: Int) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFF3B285B)),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text("$completed выполнено · $skipped пропущено", style = MaterialTheme.typography.titleMedium)
            Text("из $total тренировок", color = MaterialTheme.colorScheme.onSurface)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .height(7.dp)
                    .background(Muted.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
            ) {
                Box(
                    Modifier.fillMaxWidth(if (total == 0) 0f else completed.toFloat() / total)
                        .height(7.dp)
                        .background(Green, RoundedCornerShape(10.dp)),
                )
                Box(
                    Modifier.align(Alignment.CenterEnd)
                        .fillMaxWidth(if (total == 0) 0f else skipped.toFloat() / total)
                        .height(7.dp)
                        .background(Red, RoundedCornerShape(10.dp)),
                )
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    month: YearMonth,
    dates: Map<Int, LocalDate>,
    workouts: List<Workout>,
    archivedCycles: List<ArchivedCycle>,
    today: LocalDate,
    cycleStart: LocalDate?,
    onWorkoutClick: (Workout) -> Unit,
) {
    val days = monthCalendarDates(month.atDay(1))
    val labels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            labels.forEach { label ->
                Text(
                    label,
                    color = Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        days.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { date ->
                    val onDate = workouts.filter { dates[it.id] == date }
                    val archivedOnDate = archivedCycles.flatMap { it.workouts }
                        .filter { it.date == date }
                    val active = onDate.any { !it.skipped }
                    val background = when {
                        active && onDate.any { it.completed } ->
                            androidx.compose.ui.graphics.Color(0xFF1D382B)
                        active -> androidx.compose.ui.graphics.Color(0xFF4B391D)
                        onDate.isNotEmpty() -> androidx.compose.ui.graphics.Color(0xFF4A2025)
                        archivedOnDate.any { !it.skipped && it.completed } ->
                            androidx.compose.ui.graphics.Color(0xFF1D382B)
                        archivedOnDate.any { !it.skipped } ->
                            androidx.compose.ui.graphics.Color(0xFF4B391D)
                        archivedOnDate.isNotEmpty() ->
                            androidx.compose.ui.graphics.Color(0xFF4A2025)
                        (cycleStart != null && isTenRmWeek(date, cycleStart)) ||
                            archivedCycles.any { isTenRmWeek(date, it.start) } ->
                            androidx.compose.ui.graphics.Color(0xFF332652)
                        else -> CardColor
                    }
                    val border = when {
                        date == today -> Orange
                        active && onDate.any { it.completed } -> Green.copy(alpha = 0.55f)
                        active -> Orange.copy(alpha = 0.45f)
                        onDate.isNotEmpty() -> Red.copy(alpha = 0.45f)
                        (cycleStart != null && isTenRmWeek(date, cycleStart)) ||
                            archivedCycles.any { isTenRmWeek(date, it.start) } -> Purple.copy(alpha = 0.45f)
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .border(1.dp, border, RoundedCornerShape(10.dp))
                            .background(background, RoundedCornerShape(10.dp))
                            .clickable(onDate.isNotEmpty()) { onDate.firstOrNull()?.let(onWorkoutClick) }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            date.dayOfMonth.toString(),
                            color = if (date.month == month.month) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                Muted.copy(alpha = 0.5f)
                            },
                            fontSize = 11.sp,
                        )
                        onDate.forEach { workout ->
                            Text(
                                text = "Т${workout.number}",
                                color = when {
                                    workout.skipped -> Red
                                    workout.completed -> Green
                                    else -> Orange
                                },
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                modifier = Modifier.clickable { onWorkoutClick(workout) },
                            )
                        }
                        archivedOnDate.forEach { workout ->
                            Text(
                                text = "Т${workout.number} · архив",
                                color = when {
                                    workout.skipped -> Red.copy(alpha = 0.7f)
                                    workout.completed -> Green.copy(alpha = 0.7f)
                                    else -> Orange.copy(alpha = 0.7f)
                                },
                                fontSize = 8.sp,
                                lineHeight = 9.sp,
                            )
                        }
                        if (
                            onDate.isEmpty() && archivedOnDate.isEmpty() &&
                            ((cycleStart != null && isTenRmWeek(date, cycleStart)) ||
                                archivedCycles.any { isTenRmWeek(date, it.start) })
                        ) {
                            Text("10ПМ", color = Purple, fontSize = 9.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingWorkoutCard(
    workout: Workout,
    date: LocalDate?,
    onClick: (Workout) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(workout) },
        colors = CardDefaults.cardColors(containerColor = CardColor),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Тренировка ${workout.number}", style = MaterialTheme.typography.titleMedium)
            Text("Неделя ${workout.week} · ${date?.toRussianDate().orEmpty()}", color = Muted)
            Text("Открыть →", color = Orange)
        }
    }
}

@Composable
fun WorkoutScreen(viewModel: FitnessViewModel) {
    val workout = viewModel.selectedWorkout ?: return
    val date = runCatching { LocalDate.parse(viewModel.rescheduleDate) }.getOrNull()
    val context = LocalContext.current
    var showReschedule by remember(workout.id) { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 18.dp,
            top = 18.dp,
            end = 18.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = viewModel::openCalendar) { Text("← Календарь") }
            Text("Тренировка ${workout.number}", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Неделя ${workout.week} · ${date?.toRussianDate().orEmpty()}",
                color = Muted,
            )
        }
        items(viewModel.workoutExercises) { exercise -> ExerciseCard(exercise) }
        item {
            OutlinedButton(
                onClick = { showReschedule = !showReschedule },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (showReschedule) "Отменить перенос" else "Перенести тренировку")
            }
            if (showReschedule) {
                ReschedulePanel(viewModel)
            }
            Button(
                onClick = { viewModel.updateStatus(skipped = false) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Завершить тренировку") }
            OutlinedButton(
                onClick = { viewModel.updateStatus(skipped = true) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Пропустить") }
        }
    }
}

@Composable
private fun ExerciseCard(exercise: WorkoutExercise) {
    Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            Text("${exercise.sets} подхода · ${exercise.reps} повторений", color = Muted)
            Text(
                exercise.latestWeight?.let { "Плановый вес: ${it.formatWeight()} ${exercise.latestUnit ?: "кг"}" }
                    ?: "Плановый вес не задан",
                color = Orange,
            )
        }
    }
}

@Composable
private fun ReschedulePanel(viewModel: FitnessViewModel) {
    val context = LocalContext.current
    val current = runCatching { LocalDate.parse(viewModel.rescheduleDate) }.getOrDefault(LocalDate.now())
    Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Новая дата", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = viewModel.rescheduleDate,
                onValueChange = viewModel::updateRescheduleDate,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ГГГГ-ММ-ДД") },
                singleLine = true,
            )
            OutlinedButton(
                onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            viewModel.updateRescheduleDate(
                                LocalDate.of(year, month + 1, day).toString(),
                            )
                        },
                        current.year,
                        current.monthValue - 1,
                        current.dayOfMonth,
                    ).apply {
                        datePicker.minDate = System.currentTimeMillis() - 24 * 60 * 60 * 1000
                    }.show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Выбрать в календаре") }
            Text("Сместить доступные тренировки этой и следующей недели?", color = Muted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = !viewModel.shiftWorkouts,
                    onClick = { viewModel.updateShiftWorkouts(false) },
                    label = { Text("Только эту") },
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = viewModel.shiftWorkouts,
                    onClick = { viewModel.updateShiftWorkouts(true) },
                    label = { Text("Сместить недели") },
                )
            }
            Button(onClick = viewModel::applyReschedule, modifier = Modifier.fillMaxWidth()) {
                Text("Подтвердить перенос")
            }
        }
    }
}

@Composable
fun TenRmListScreen(viewModel: FitnessViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("10ПМ", style = MaterialTheme.typography.headlineMedium)
                    Text("История замеров", color = Muted)
                }
                Button(onClick = viewModel::beginNewTenRm) { Text("+ Создать") }
            }
        }
        if (viewModel.tenRmSessions.isEmpty()) {
            item { EmptyCard("Замеров пока нет") }
        } else {
            items(viewModel.tenRmSessions) { session ->
                SessionRow(session, onClick = { viewModel.openTenRmSession(session.id) })
            }
        }
    }
}

@Composable
private fun SessionRow(session: TenRmSession, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = CardColor),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(15.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Замер ${session.period}", style = MaterialTheme.typography.titleMedium)
                Text("${session.records.size} записей", color = Muted)
            }
            Text("Открыть →", color = Purple)
        }
    }
}

@Composable
fun TenRmDetailScreen(viewModel: FitnessViewModel) {
    val session = viewModel.tenRmSessions.firstOrNull { it.id == viewModel.selectedSessionId }
    if (session == null) {
        EmptyCard("Замер не найден")
        return
    }
    var confirmDelete by remember(session.id) { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = viewModel::openTenRmList) { Text("← Все замеры") }
            Text("Замер ${session.period}", style = MaterialTheme.typography.headlineMedium)
        }
        item {
            session.records.groupBy { it.day }.toSortedMap().forEach { (day, records) ->
                TenRmDayCard(day, records)
            }
            if (session.records.isEmpty()) EmptyCard("В этом замере нет записей")
        }
        item {
            Button(
                onClick = { viewModel.beginEditTenRm(session.id) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Редактировать") }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Удалить", color = Red) }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить замер?") },
            text = { Text("Запись ${session.period} будет удалена без возможности восстановления.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.deleteTenRm(session.id) }) {
                    Text("Удалить", color = Red)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun TenRmDayCard(day: Int, records: List<TenRmRecord>) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("День $day", color = Orange, style = MaterialTheme.typography.titleMedium)
            records.forEach { record ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(record.name)
                        Text("${record.reps} повторений", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("${record.weight.formatWeight()} ${record.unit}", color = Orange)
                }
            }
        }
    }
}

@Composable
fun TenRmEditorScreen(viewModel: FitnessViewModel) {
    val context = LocalContext.current
    val month = runCatching { YearMonth.parse(viewModel.draftPeriod) }.getOrDefault(YearMonth.now())
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = viewModel::openTenRmList) { Text("← 10ПМ") }
            Text(
                if (viewModel.selectedSessionId == null) "Новый замер" else "Редактирование замера",
                style = MaterialTheme.typography.headlineMedium,
            )
            OutlinedTextField(
                value = viewModel.draftPeriod,
                onValueChange = viewModel::updateDraftPeriod,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Период (ГГГГ-ММ)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                singleLine = true,
            )
            OutlinedButton(
                onClick = {
                    DatePickerDialog(
                        context,
                        { _, year, selectedMonth, _ ->
                            viewModel.updateDraftPeriod(
                                YearMonth.of(year, selectedMonth + 1).toString(),
                            )
                        },
                        month.year,
                        month.monthValue - 1,
                        1,
                    ).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Выбрать месяц") }
        }
        (1..2).forEach { day ->
            item {
                var expanded by remember(viewModel.selectedSessionId, day) {
                    mutableStateOf(true)
                }
                Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
                    Column(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().clickable { expanded = !expanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("День $day", color = Orange, style = MaterialTheme.typography.titleMedium)
                            Text(if (expanded) "⌄" else "›", color = Muted)
                        }
                        if (expanded) {
                            viewModel.tenRmDrafts.forEachIndexed { index, draft ->
                                if (draft.exercise.day == day) {
                                    TenRmDraftRow(
                                        draft = draft,
                                        onChange = { weight, reps, unit ->
                                            viewModel.updateDraft(index, weight, reps, unit)
                                        },
                                    )
                                }
                            }
                            if (viewModel.tenRmDrafts.none { it.exercise.day == day }) {
                                Text("Список упражнений пуст", color = Muted)
                            }
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = viewModel::saveTenRm, modifier = Modifier.fillMaxWidth()) {
                Text(if (viewModel.selectedSessionId == null) "Сохранить замер" else "Сохранить изменения")
            }
            if (viewModel.canStartCycleFromSelectedSession) {
                OutlinedButton(
                    onClick = viewModel::startCycleFromTenRm,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Создать цикл тренировок")
                }
            }
        }
    }
}

@Composable
private fun TenRmDraftRow(
    draft: TenRmDraft,
    onChange: (String, String, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(draft.exercise.name, style = MaterialTheme.typography.bodyMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = draft.weight,
                onValueChange = { onChange(it, draft.reps, draft.unit) },
                modifier = Modifier.weight(1f),
                label = { Text("Вес") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
            OutlinedTextField(
                value = draft.reps,
                onValueChange = { onChange(draft.weight, it, draft.unit) },
                modifier = Modifier.weight(0.8f),
                label = { Text("Повторы") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("кг", "lbs").forEach { unit ->
                FilterChip(
                    selected = draft.unit == unit,
                    onClick = { onChange(draft.weight, draft.reps, unit) },
                    label = { Text(unit) },
                )
            }
        }
    }
}

@Composable
fun CycleSetupScreen(viewModel: FitnessViewModel) {
    val context = LocalContext.current
    val date = runCatching { LocalDate.parse(viewModel.cycleStartInput) }.getOrDefault(LocalDate.now())
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TextButton(onClick = viewModel::openTenRmList) { Text("← 10ПМ") }
            Text("Новый цикл", style = MaterialTheme.typography.headlineMedium)
            Text("После недели замеров выбери первый день цикла и формат тренировок.", color = Muted)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardColor)) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = viewModel.cycleStartInput,
                        onValueChange = viewModel::updateCycleStart,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Первый день цикла (ГГГГ-ММ-ДД)") },
                        singleLine = true,
                    )
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    viewModel.updateCycleStart(LocalDate.of(year, month + 1, day).toString())
                                },
                                date.year,
                                date.monthValue - 1,
                                date.dayOfMonth,
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Выбрать дату") }
                    Text("Формат тренировок", color = Muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = viewModel.cycleFormat == FitnessViewModel.FORMAT_MON,
                            onClick = { viewModel.updateCycleFormat(FitnessViewModel.FORMAT_MON) },
                            label = { Text("Пн · Ср · Пт") },
                        )
                        FilterChip(
                            selected = viewModel.cycleFormat == FitnessViewModel.FORMAT_TUE,
                            onClick = { viewModel.updateCycleFormat(FitnessViewModel.FORMAT_TUE) },
                            label = { Text("Вт · Чт · Сб") },
                        )
                    }
                    Button(onClick = viewModel::saveCycle, modifier = Modifier.fillMaxWidth()) {
                        Text("Создать цикл")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CardColor,
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(message, color = Muted, modifier = Modifier.padding(22.dp))
    }
}

private fun LocalDate.toRussianDate(): String =
    format(DateTimeFormatter.ofPattern("d MMMM", Locale("ru")))
