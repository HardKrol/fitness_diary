"""Инициализация БД для фитнес-дневника."""

import sqlite3
from pathlib import Path


DB_PATH = Path(__file__).parent / "fitness.db"

WORKOUT_PLAN = {
    1: {
        1: [('Жим в Смитте на наклонной', 4, 5), ('Разгибание рук в блоке', 4, 6), ('Тяга горизонтального блока средним хватом', 3, 7), ('Разгибание голени в тренажере', 4, 7), ('Махи гантелей', 4, 7), ('Икры в тренажере', 4, 8)],
        2: [('Тяга вертикального блока', 3, 6), ('Сгибание рук с гантелями', 4, 8), ('Жим в Смитте на наклонной', 4, 3), ('Тяга горизонтального блока средним хватом', 3, 5), ('Сгибание голени в тренажере', 4, 5), ('Махи гантелей', 4, 5)],
        3: [('Жим ногами', 4, 7), ('Разгибание рук в блоке', 4, 4), ('Тяга вертикального блока', 3, 4), ('Сгибание голени в тренажере', 4, 3), ('Сгибание рук с гантелями', 4, 5), ('Икры в тренажере', 4, 6)],
    },
    2: {
        1: [('Жим в Смитте на наклонной', 6, 5), ('Разгибание рук в блоке', 6, 6), ('Тяга горизонтального блока средним хватом', 4, 7), ('Разгибание голени в тренажере', 6, 7), ('Махи гантелей', 6, 7), ('Икры в тренажере', 6, 8)],
        2: [('Тяга вертикального блока', 4, 6), ('Сгибание рук с гантелями', 6, 8), ('Жим в Смитте на наклонной', 6, 3), ('Тяга горизонтального блока средним хватом', 4, 5), ('Сгибание голени в тренажере', 6, 5), ('Махи гантелей', 6, 5)],
        3: [('Жим ногами', 6, 7), ('Разгибание рук в блоке', 6, 4), ('Тяга вертикального блока', 4, 4), ('Сгибание голени в тренажере', 6, 3), ('Сгибание рук с гантелями', 6, 5), ('Икры в тренажере', 6, 6)],
    },
    3: {
        1: [('Жим в Смитте на наклонной', 3, 7), ('Разгибание рук в блоке', 3, 8), ('Тяга горизонтального блока средним хватом', 3, 9), ('Разгибание голени в тренажере', 3, 9), ('Махи гантелей', 3, 9), ('Икры в тренажере', 3, 10)],
        2: [('Тяга вертикального блока', 3, 8), ('Сгибание рук с гантелями', 3, 10), ('Жим в Смитте на наклонной', 3, 3), ('Тяга горизонтального блока средним хватом', 3, 5), ('Сгибание голени в тренажере', 3, 7), ('Махи гантелей', 3, 5)],
        3: [('Жим ногами', 3, 7), ('Разгибание рук в блоке', 3, 4), ('Тяга вертикального блока', 3, 4), ('Сгибание голени в тренажере', 3, 3), ('Сгибание рук с гантелями', 3, 5), ('Икры в тренажере', 3, 6)],
    },
    4: {
        1: [('Жим в Смитте на наклонной', 5, 7), ('Разгибание рук в блоке', 5, 8), ('Тяга горизонтального блока средним хватом', 4, 9), ('Разгибание голени в тренажере', 5, 9), ('Махи гантелей', 5, 9), ('Икры в тренажере', 5, 10)],
        2: [('Тяга вертикального блока', 4, 8), ('Сгибание рук с гантелями', 5, 10), ('Жим в Смитте на наклонной', 5, 3), ('Тяга горизонтального блока средним хватом', 4, 5), ('Сгибание голени в тренажере', 5, 7), ('Махи гантелей', 5, 5)],
        3: [('Жим ногами', 5, 7), ('Разгибание рук в блоке', 5, 4), ('Тяга вертикального блока', 4, 4), ('Сгибание голени в тренажере', 5, 3), ('Сгибание рук с гантелями', 5, 5), ('Икры в тренажере', 5, 6)],
    },
    5: {
        1: [('Жим в Смитте на наклонной', 4, 9), ('Разгибание рук в блоке', 4, 10), ('Тяга горизонтального блока средним хватом', 3, 11), ('Разгибание голени в тренажере', 4, 11), ('Махи гантелей', 4, 11), ('Икры в тренажере', 4, 12)],
        2: [('Тяга вертикального блока', 3, 10), ('Сгибание рук с гантелями', 4, 12), ('Жим в Смитте на наклонной', 4, 3), ('Тяга горизонтального блока средним хватом', 3, 5), ('Сгибание голени в тренажере', 4, 9), ('Махи гантелей', 4, 5)],
        3: [('Жим ногами', 4, 7), ('Разгибание рук в блоке', 4, 4), ('Тяга вертикального блока', 3, 4), ('Сгибание голени в тренажере', 4, 3), ('Сгибание рук с гантелями', 4, 5), ('Икры в тренажере', 4, 6)],
    },
    6: {
        1: [('Жим в Смитте на наклонной', 3, 9), ('Разгибание рук в блоке', 3, 10), ('Тяга горизонтального блока средним хватом', 3, 11), ('Разгибание голени в тренажере', 3, 11), ('Махи гантелей', 3, 11), ('Икры в тренажере', 3, 12)],
        2: [('Тяга вертикального блока', 3, 10), ('Сгибание рук с гантелями', 3, 12), ('Жим в Смитте на наклонной', 3, 3), ('Тяга горизонтального блока средним хватом', 3, 5), ('Сгибание голени в тренажере', 3, 9), ('Махи гантелей', 3, 5)],
        3: [('Жим ногами', 3, 7), ('Разгибание рук в блоке', 3, 4), ('Тяга вертикального блока', 3, 4), ('Сгибание голени в тренажере', 3, 3), ('Сгибание рук с гантелями', 3, 5), ('Икры в тренажере', 3, 6)],
    }
}


def init_db():
    """Создает БД и таблицы, если они не существуют."""
    conn = sqlite3.connect(str(DB_PATH))
    cursor = conn.cursor()

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS exercises (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS ten_rm_sessions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            created_at TEXT NOT NULL DEFAULT CURRENT_DATE
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS ten_rm_records (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            session_id INTEGER NOT NULL,
            day_number INTEGER NOT NULL CHECK(day_number IN (1, 2)),
            exercise_id INTEGER NOT NULL,
            weight REAL NOT NULL,
            reps INTEGER NOT NULL,
            unit TEXT NOT NULL DEFAULT 'кг',
            FOREIGN KEY (session_id) REFERENCES ten_rm_sessions(id),
            FOREIGN KEY (exercise_id) REFERENCES exercises(id)
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS workouts (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            week_number INTEGER NOT NULL,
            workout_number INTEGER NOT NULL,
            is_completed INTEGER DEFAULT 0,
            is_skipped INTEGER DEFAULT 0,
            UNIQUE(week_number, workout_number)
        )
    """)

    cursor.execute("""
        CREATE TABLE IF NOT EXISTS workout_log (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            workout_id INTEGER NOT NULL,
            exercise_id INTEGER NOT NULL,
            target_sets INTEGER NOT NULL,
            target_reps INTEGER NOT NULL,
            FOREIGN KEY (workout_id) REFERENCES workouts(id),
            FOREIGN KEY (exercise_id) REFERENCES exercises(id)
        )
    """)

    conn.commit()
    conn.close()
    print(f"✓ БД инициализирована: {DB_PATH}")


def get_db_connection():
    """Возвращает соединение с БД."""
    conn = sqlite3.connect(str(DB_PATH))
    conn.row_factory = sqlite3.Row
    return conn


REAL_TEN_RM_SAMPLES = {
    "2026-07": {
        1: [
            ("Жим в Смитте на наклонной", 70.0, "lbs", 11),
            ("Тяга горизонтального блока средним хватом", 45.0, "кг", 14),
            ("Разгибание голени в тренажере", 130.0, "lbs", 15),
            ("Махи гантелей", 7.0, "кг", 14),
            ("Сгибание рук с гантелями", 8.0, "кг", 15),
        ],
        2: [
            ("Жим ногами", 205.0, "lbs", 19),
            ("Тяга вертикального блока", 110.0, "lbs", 12),
            ("Разгибание рук в блоке", 50.0, "lbs", 12),
            ("Сгибание голени в тренажере", 65.0, "lbs", 11),
            ("Икры в тренажере", 50.0, "lbs", 17),
        ],
    },
    "2026-08": {
        1: [
            ("Жим в Смитте на наклонной", 85.0, "lbs", 9),
            ("Тяга горизонтального блока средним хватом", 57.0, "кг", 11),
            ("Разгибание голени в тренажере", 160.0, "lbs", 12),
            ("Махи гантелей", 10.0, "кг", 11),
            ("Сгибание рук с гантелями", 12.5, "кг", 10),
        ],
        2: [
            ("Жим ногами", 250.0, "lbs", 12),
            ("Тяга вертикального блока", 125.0, "lbs", 11),
            ("Разгибание рук в блоке", 60.0, "lbs", 12),
            ("Сгибание голени в тренажере", 80.0, "lbs", 10),
            ("Икры в тренажере", 90.0, "lbs", 9),
        ],
    },
}


def populate_sample_data():
    """Очищает и заполняет БД реальным 6-недельным планом и стартовой историей 10ПМ."""
    conn = get_db_connection()
    cursor = conn.cursor()

    for table_name in ('ten_rm_records', 'ten_rm_sessions', 'workout_log', 'ten_rm_tests', 'workouts', 'exercises'):
        cursor.execute(f'DROP TABLE IF EXISTS {table_name}')
    conn.commit()
    conn.close()

    init_db()

    conn = get_db_connection()
    cursor = conn.cursor()

    unique_exercise_names = []
    seen = set()
    for week in range(1, 7):
        for workout_number in range(1, 4):
            for exercise_name, _, _ in WORKOUT_PLAN[week][workout_number]:
                if exercise_name not in seen:
                    seen.add(exercise_name)
                    unique_exercise_names.append(exercise_name)

    for exercise_name in unique_exercise_names:
        cursor.execute("INSERT INTO exercises (name) VALUES (?)", (exercise_name,))
    conn.commit()

    cursor.execute("SELECT id, name FROM exercises")
    exercise_map = {name: exercise_id for exercise_id, name in cursor.fetchall()}

    workout_rows = []
    for week in range(1, 7):
        for workout_number in range(1, 4):
            workout_rows.append((week, workout_number, 0, 0))

    cursor.executemany(
        "INSERT INTO workouts (week_number, workout_number, is_completed, is_skipped) VALUES (?, ?, ?, ?)",
        workout_rows,
    )
    conn.commit()

    cursor.execute("SELECT id, week_number, workout_number FROM workouts")
    workout_map = {
        (week_number, workout_number): workout_id
        for workout_id, week_number, workout_number in cursor.fetchall()
    }

    workout_log_rows = []
    for week in range(1, 7):
        for workout_number in range(1, 4):
            workout_id = workout_map[(week, workout_number)]
            for exercise_name, target_sets, target_reps in WORKOUT_PLAN[week][workout_number]:
                exercise_id = exercise_map[exercise_name]
                workout_log_rows.append((
                    workout_id,
                    exercise_id,
                    target_sets,
                    target_reps,
                ))

    cursor.executemany(
        "INSERT INTO workout_log (workout_id, exercise_id, target_sets, target_reps) VALUES (?, ?, ?, ?)",
        workout_log_rows,
    )
    conn.commit()

    record_rows = []
    for period, day_map in REAL_TEN_RM_SAMPLES.items():
        cursor.execute("INSERT INTO ten_rm_sessions (created_at) VALUES (?)", (period,))
        session_id = cursor.lastrowid
        for test_day, entries in day_map.items():
            for exercise_name, weight, unit, reps in entries:
                record_rows.append((
                    session_id,
                    test_day,
                    exercise_map[exercise_name],
                    weight,
                    reps,
                    unit,
                ))

    if record_rows:
        cursor.executemany(
            "INSERT INTO ten_rm_records (session_id, day_number, exercise_id, weight, reps, unit) VALUES (?, ?, ?, ?, ?, ?)",
            record_rows,
        )

    conn.commit()
    conn.close()
    print("✓ Реальная 6-недельная программа и стартовый 10ПМ-план загружены в БД")
