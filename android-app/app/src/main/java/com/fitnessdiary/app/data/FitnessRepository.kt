package com.fitnessdiary.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Workout(
    val id: Int,
    val week: Int,
    val number: Int,
    val completed: Boolean,
    val skipped: Boolean,
)

data class WorkoutExercise(
    val name: String,
    val sets: Int,
    val reps: Int,
    val latestWeight: Double?,
    val latestUnit: String?,
)

data class TenRmRecord(
    val exerciseId: Int,
    val day: Int,
    val name: String,
    val weight: Double,
    val reps: Int,
    val unit: String,
)

data class TenRmSession(
    val id: Int,
    val period: String,
    val records: List<TenRmRecord>,
)

data class TenRmExercise(val id: Int, val day: Int, val name: String)

class FitnessRepository(context: Context) {
    private val helper = FitnessDatabase(context.applicationContext)

    fun workouts(): List<Workout> = helper.readableDatabase.use { db ->
        db.rawQuery(
            "SELECT id, week_number, workout_number, is_completed, COALESCE(is_skipped, 0) " +
                "FROM workouts ORDER BY week_number, workout_number",
            null,
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Workout(
                            id = cursor.getInt(0),
                            week = cursor.getInt(1),
                            number = cursor.getInt(2),
                            completed = cursor.getInt(3) == 1,
                            skipped = cursor.getInt(4) == 1 || cursor.getInt(3) == 2,
                        ),
                    )
                }
            }
        }
    }

    fun exercises(workoutId: Int, tenRmSessionId: Int? = null): List<WorkoutExercise> =
        helper.readableDatabase.use { db ->
            db.rawQuery(
                """
                SELECT e.name, wl.target_sets, wl.target_reps, latest.weight, latest.unit
                FROM workout_log wl
                JOIN exercises e ON e.id = wl.exercise_id
                LEFT JOIN (
                    SELECT r.exercise_id, r.weight, r.unit, r.session_id
                    FROM ten_rm_records r
                    JOIN ten_rm_sessions s ON s.id = r.session_id
                    WHERE s.id = COALESCE(
                        ?,
                        (SELECT id FROM ten_rm_sessions ORDER BY created_at DESC, id DESC LIMIT 1)
                    )
                      AND r.id = (
                          SELECT MAX(r2.id)
                          FROM ten_rm_records r2
                          WHERE r2.exercise_id = r.exercise_id
                            AND r2.session_id = r.session_id
                      )
                ) latest ON latest.exercise_id = wl.exercise_id
                WHERE wl.workout_id = ?
                ORDER BY wl.id
                """.trimIndent(),
                arrayOf(tenRmSessionId?.toString(), workoutId.toString()),
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            WorkoutExercise(
                                name = cursor.getString(0),
                                sets = cursor.getInt(1),
                                reps = cursor.getInt(2),
                                latestWeight = cursor.getDoubleOrNull(3),
                                latestUnit = cursor.getStringOrNull(4),
                            ),
                        )
                    }
                }
            }
        }

    fun tenRmExercises(): List<TenRmExercise> =
        helper.readableDatabase.use { db ->
            db.rawQuery(
                """
                SELECT p.day_number, e.id, e.name
                FROM ten_rm_plan p
                JOIN exercises e ON e.id = p.exercise_id
                ORDER BY p.day_number, e.id
                """.trimIndent(),
                null,
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            TenRmExercise(
                                id = cursor.getInt(1),
                                day = cursor.getInt(0),
                                name = cursor.getString(2),
                            ),
                        )
                    }
                }
            }
        }

    fun tenRmSessions(): List<TenRmSession> =
        helper.readableDatabase.use { db ->
            db.rawQuery(
                """
                SELECT s.id, s.created_at, r.day_number, r.exercise_id, e.name,
                       r.weight, r.reps, r.unit
                FROM ten_rm_sessions s
                LEFT JOIN ten_rm_records r ON r.session_id = s.id
                LEFT JOIN exercises e ON e.id = r.exercise_id
                ORDER BY s.created_at DESC, s.id DESC, r.day_number, r.id
                """.trimIndent(),
                null,
            ).use { cursor ->
                val sessions = linkedMapOf<Int, Pair<String, MutableList<TenRmRecord>>>()
                while (cursor.moveToNext()) {
                    val id = cursor.getInt(0)
                    val entry = sessions.getOrPut(id) {
                        cursor.getString(1) to mutableListOf()
                    }
                    if (!cursor.isNull(3)) {
                        entry.second += TenRmRecord(
                            exerciseId = cursor.getInt(3),
                            day = cursor.getInt(2),
                            name = cursor.getString(4),
                            weight = cursor.getDouble(5),
                            reps = cursor.getInt(6),
                            unit = cursor.getString(7),
                        )
                    }
                }
                sessions.map { (id, value) ->
                    TenRmSession(id, value.first, value.second)
                }
            }
        }

    fun setWorkoutStatus(workoutId: Int, skipped: Boolean) {
        helper.writableDatabase.use { db ->
            db.beginTransaction()
            try {
                val updated = db.update(
                    "workouts",
                    ContentValues().apply {
                        put("is_completed", if (skipped) 2 else 1)
                        put("is_skipped", if (skipped) 1 else 0)
                    },
                    "id = ?",
                    arrayOf(workoutId.toString()),
                )
                check(updated == 1) { "Workout not found: $workoutId" }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }

    fun resetWorkoutStatuses() {
        helper.writableDatabase.use { db ->
            db.execSQL("UPDATE workouts SET is_completed = 0, is_skipped = 0")
        }
    }

    fun saveTenRmSession(id: Int?, period: String, records: List<TenRmRecord>): Int {
        helper.writableDatabase.use { db ->
            db.beginTransaction()
            try {
                val sessionId = if (id == null) {
                    db.insertOrThrow(
                        "ten_rm_sessions",
                        null,
                        ContentValues().apply { put("created_at", period) },
                    ).toInt()
                } else {
                    check(
                        db.update(
                            "ten_rm_sessions",
                            ContentValues().apply { put("created_at", period) },
                            "id = ?",
                            arrayOf(id.toString()),
                        ) == 1,
                    ) { "10ПМ session not found: $id" }
                    db.delete("ten_rm_records", "session_id = ?", arrayOf(id.toString()))
                    id
                }
                records.forEach { record ->
                    db.insertOrThrow(
                        "ten_rm_records",
                        null,
                        ContentValues().apply {
                            put("session_id", sessionId)
                            put("day_number", record.day)
                            put("exercise_id", record.exerciseId)
                            put("weight", record.weight)
                            put("reps", record.reps)
                            put("unit", record.unit)
                        },
                    )
                }
                db.setTransactionSuccessful()
                return sessionId
            } finally {
                db.endTransaction()
            }
        }
    }

    fun deleteTenRmSession(id: Int) {
        helper.writableDatabase.use { db ->
            db.beginTransaction()
            try {
                db.delete("ten_rm_records", "session_id = ?", arrayOf(id.toString()))
                check(
                    db.delete("ten_rm_sessions", "id = ?", arrayOf(id.toString())) == 1,
                ) { "10ПМ session not found: $id" }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}

private class FitnessDatabase(private val appContext: Context) :
    SQLiteOpenHelper(appContext, "fitness.db", null, 4) {
    init {
        if (!appContext.getDatabasePath("fitness.db").exists()) {
            copyAssetDatabase()
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        ensureTenRmPlan(db)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        ensureTenRmPlan(db)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_workout_log_workout_id " +
                    "ON workout_log(workout_id)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_ten_rm_records_exercise_session " +
                    "ON ten_rm_records(exercise_id, session_id)",
            )
        }
        ensureTenRmPlan(db)
    }

    private fun ensureTenRmPlan(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ten_rm_plan (
                day_number INTEGER NOT NULL CHECK(day_number IN (1, 2)),
                exercise_id INTEGER NOT NULL,
                PRIMARY KEY(day_number, exercise_id),
                FOREIGN KEY (exercise_id) REFERENCES exercises(id)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            INSERT OR IGNORE INTO ten_rm_plan (day_number, exercise_id)
            SELECT DISTINCT day_number, exercise_id FROM ten_rm_records
            """.trimIndent(),
        )
        val count = db.rawQuery("SELECT COUNT(*) FROM ten_rm_plan", null).use {
            it.moveToFirst()
            it.getInt(0)
        }
        if (count == 0) {
            listOf(
                1 to "Жим в Смитте на наклонной",
                1 to "Тяга горизонтального блока средним хватом",
                1 to "Разгибание голени в тренажере",
                1 to "Махи гантелей",
                1 to "Сгибание рук с гантелями",
                2 to "Разгибание рук в блоке",
                2 to "Икры в тренажере",
                2 to "Тяга вертикального блока",
                2 to "Сгибание голени в тренажере",
                2 to "Жим ногами",
            ).forEach { (day, name) ->
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO ten_rm_plan (day_number, exercise_id)
                    SELECT ?, id FROM exercises WHERE name = ?
                    """.trimIndent(),
                    arrayOf(day, name),
                )
            }
        }
    }

    private fun copyAssetDatabase() {
        appContext.getDatabasePath("fitness.db").parentFile?.mkdirs()
        appContext.assets.open("fitness.db").use { input ->
            appContext.getDatabasePath("fitness.db").outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }
}

private fun Cursor.getDoubleOrNull(index: Int): Double? =
    if (isNull(index)) null else getDouble(index)

private fun Cursor.getStringOrNull(index: Int): String? =
    if (isNull(index)) null else getString(index)
