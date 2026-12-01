"""Модели данных для фитнес-дневника."""

from dataclasses import dataclass
from datetime import date
from typing import List, Optional

from db_init import get_db_connection


@dataclass
class Exercise:
    """Модель упражнения."""
    id: int
    name: str


@dataclass
class TenRMTest:
    """Модель замера 10ПМ."""
    id: int
    exercise_id: int
    weight: float
    reps: int
    period: str
    test_day: int
    unit: str = 'кг'


@dataclass
class TenRMSession:
    """Сессия замера 10ПМ."""
    id: int
    created_at: str


@dataclass
class TenRMRecord:
    """Запись замера 10ПМ внутри сессии."""
    id: int
    session_id: int
    day_number: int
    exercise_id: int
    weight: float
    reps: int
    unit: str = 'кг'


@dataclass
class Workout:
    """Модель тренировки."""
    id: int
    week_number: int
    workout_number: int
    is_completed: int = 0
    is_skipped: bool = False


@dataclass
class WorkoutExercise:
    """Модель упражнения в тренировке."""
    id: int
    workout_id: int
    exercise_id: int
    exercise_name: str
    target_sets: int
    target_reps: int


class DatabaseManager:
    """Менеджер для работы с БД."""

    @staticmethod
    def get_all_workouts() -> List[Workout]:
        """Получает все тренировки."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            "SELECT id, week_number, workout_number, is_completed, COALESCE(is_skipped, 0) FROM workouts ORDER BY week_number, workout_number"
        )
        workouts = [
            Workout(row[0], row[1], row[2], int(row[3]), bool(row[4]))
            for row in cursor.fetchall()
        ]
        conn.close()
        return workouts

    @staticmethod
    def get_workout_by_id(workout_id: int) -> Optional[Workout]:
        """Получает тренировку по ID."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            "SELECT id, week_number, workout_number, is_completed, COALESCE(is_skipped, 0) FROM workouts WHERE id = ?",
            (workout_id,),
        )
        row = cursor.fetchone()
        conn.close()
        if row:
            return Workout(row[0], row[1], row[2], int(row[3]), bool(row[4]))
        return None

    @staticmethod
    def get_exercises_for_workout(workout_id: int) -> List[WorkoutExercise]:
        """Получает упражнения для конкретной тренировки."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            """
            SELECT wl.id, wl.workout_id, wl.exercise_id, e.name, wl.target_sets, wl.target_reps
            FROM workout_log wl
            JOIN exercises e ON wl.exercise_id = e.id
            WHERE wl.workout_id = ?
            ORDER BY wl.id
            """,
            (workout_id,),
        )
        exercises = [
            WorkoutExercise(row[0], row[1], row[2], row[3], row[4], row[5])
            for row in cursor.fetchall()
        ]
        conn.close()
        return exercises

    @staticmethod
    def get_all_exercises() -> List[Exercise]:
        """Получает все упражнения."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT id, name FROM exercises ORDER BY name")
        exercises = [Exercise(row[0], row[1]) for row in cursor.fetchall()]
        conn.close()
        return exercises

    @staticmethod
    def get_all_ten_rm_sessions() -> List[TenRMSession]:
        """Получает список всех сессий 10ПМ в порядке убывания даты."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            "SELECT id, created_at FROM ten_rm_sessions ORDER BY created_at DESC, id DESC"
        )
        sessions = [TenRMSession(row[0], row[1]) for row in cursor.fetchall()]
        conn.close()
        return sessions

    @staticmethod
    def get_ten_rm_session_by_id(session_id: int) -> Optional[TenRMSession]:
        """Получает сессию 10ПМ по ID."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT id, created_at FROM ten_rm_sessions WHERE id = ?", (session_id,))
        row = cursor.fetchone()
        conn.close()
        if row:
            return TenRMSession(row[0], row[1])
        return None

    @staticmethod
    def create_ten_rm_session() -> int:
        """Создает новую сессию 10ПМ и возвращает её ID."""
        conn = get_db_connection()
        cursor = conn.cursor()
        created_at = date.today().strftime("%Y-%m")
        cursor.execute("INSERT INTO ten_rm_sessions (created_at) VALUES (?)", (created_at,))
        session_id = cursor.lastrowid
        conn.commit()
        conn.close()
        return session_id

    @staticmethod
    def get_session_records(session_id: int, day_number: Optional[int] = None) -> List[TenRMRecord]:
        """Получает записи 10ПМ для сессии, опционально фильтруя по дню."""
        conn = get_db_connection()
        cursor = conn.cursor()
        if day_number is None:
            cursor.execute(
                """
                SELECT id, session_id, day_number, exercise_id, weight, reps, COALESCE(unit, 'кг')
                FROM ten_rm_records
                WHERE session_id = ?
                ORDER BY day_number, id
                """,
                (session_id,),
            )
        else:
            cursor.execute(
                """
                SELECT id, session_id, day_number, exercise_id, weight, reps, COALESCE(unit, 'кг')
                FROM ten_rm_records
                WHERE session_id = ? AND day_number = ?
                ORDER BY id
                """,
                (session_id, day_number),
            )
        records = [TenRMRecord(row[0], row[1], row[2], row[3], row[4], row[5], row[6]) for row in cursor.fetchall()]
        conn.close()
        return records

    @staticmethod
    def add_ten_rm_record(session_id: int, day_number: int, exercise_id: int, weight: float, reps: int, unit: str = 'кг'):
        """Добавляет запись 10ПМ в сессию."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            "INSERT INTO ten_rm_records (session_id, day_number, exercise_id, weight, reps, unit) VALUES (?, ?, ?, ?, ?, ?)",
            (session_id, int(day_number), exercise_id, float(weight), int(reps), unit),
        )
        conn.commit()
        conn.close()

    @staticmethod
    def add_ten_rm_day_results(session_id: int, day_number: int, results: list):
        """Добавляет пакет результатов 10ПМ за конкретный день в сессию."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.executemany(
            "INSERT INTO ten_rm_records (session_id, day_number, exercise_id, weight, reps, unit) VALUES (?, ?, ?, ?, ?, ?)",
            [
                (
                    int(session_id),
                    int(day_number),
                    int(result['exercise_id']),
                    float(result['weight']),
                    int(result['reps']),
                    result.get('unit', 'кг'),
                )
                for result in results
            ],
        )
        conn.commit()
        conn.close()

    @staticmethod
    def save_session_results(session_id: int, results_by_day: dict):
        """Сохраняет/обновляет все результаты 10ПМ для сессии."""
        conn = get_db_connection()
        cursor = conn.cursor()

        for day_number, results in results_by_day.items():
            for result in results:
                exercise_id = int(result['exercise_id'])
                weight = float(result['weight'])
                reps = int(result['reps'])
                unit = result.get('unit', 'кг')

                existing = cursor.execute(
                    "SELECT id FROM ten_rm_records WHERE session_id = ? AND day_number = ? AND exercise_id = ?",
                    (int(session_id), int(day_number), exercise_id),
                ).fetchone()

                if existing:
                    cursor.execute(
                        "UPDATE ten_rm_records SET weight = ?, reps = ?, unit = ? WHERE id = ?",
                        (weight, reps, unit, existing[0]),
                    )
                else:
                    cursor.execute(
                        "INSERT INTO ten_rm_records (session_id, day_number, exercise_id, weight, reps, unit) VALUES (?, ?, ?, ?, ?, ?)",
                        (int(session_id), int(day_number), exercise_id, weight, reps, unit),
                    )

        conn.commit()
        conn.close()

    @staticmethod
    def get_latest_10rm_record(exercise_id: int) -> Optional[TenRMRecord]:
        """Получает последнюю запись 10ПМ по упражнению из самой новой сессии."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            """
            SELECT r.id, r.session_id, r.day_number, r.exercise_id, r.weight, r.reps, COALESCE(r.unit, 'кг')
            FROM ten_rm_records r
            JOIN ten_rm_sessions s ON s.id = r.session_id
            WHERE r.exercise_id = ?
            ORDER BY s.created_at DESC, r.day_number DESC, r.id DESC
            LIMIT 1
            """,
            (exercise_id,),
        )
        row = cursor.fetchone()
        conn.close()
        if row:
            return TenRMRecord(row[0], row[1], row[2], row[3], row[4], row[5], row[6])
        return None

    @staticmethod
    def get_latest_10rm_weight(exercise_id: int) -> Optional[float]:
        """Получает актуальный вес по упражнению только из самой новой сессии."""
        conn = get_db_connection()
        cursor = conn.cursor()

        latest_session = cursor.execute(
            "SELECT id, created_at FROM ten_rm_sessions ORDER BY created_at DESC, id DESC LIMIT 1"
        ).fetchone()
        if latest_session is None:
            conn.close()
            return None

        latest_session_id = latest_session[0]
        row = cursor.execute(
            "SELECT weight FROM ten_rm_records WHERE session_id = ? AND exercise_id = ? LIMIT 1",
            (latest_session_id, exercise_id),
        ).fetchone()
        conn.close()

        if row is None:
            return None
        return float(row[0])

    @staticmethod
    def get_last_ten_rm_for_exercise(exercise_id: int) -> Optional[TenRMTest]:
        """Совместимость со старой логикой: возвращает последний замер по упражнению."""
        record = DatabaseManager.get_latest_10rm_record(exercise_id)
        if record is None:
            return None
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT created_at FROM ten_rm_sessions WHERE id = ?", (record.session_id,))
        session_row = cursor.fetchone()
        conn.close()
        period = session_row[0][:7] if session_row else 'unknown'
        return TenRMTest(record.id, record.exercise_id, record.weight, record.reps, period, record.day_number, record.unit)

    @staticmethod
    def get_exercise_history(exercise_id: int, limit: int = 5) -> List[TenRMTest]:
        """История замеров 10ПМ по упражнению."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            """
            SELECT r.id, r.exercise_id, r.weight, r.reps, s.created_at, r.day_number, COALESCE(r.unit, 'кг')
            FROM ten_rm_records r
            JOIN ten_rm_sessions s ON s.id = r.session_id
            WHERE r.exercise_id = ?
            ORDER BY s.created_at DESC, r.day_number DESC, r.id DESC
            LIMIT ?
            """,
            (exercise_id, limit),
        )
        tests = [
            TenRMTest(row[0], row[1], row[2], row[3], row[4][:7], row[5], row[6])
            for row in cursor.fetchall()
        ]
        conn.close()
        return tests

    @staticmethod
    def get_all_ten_rm_tests() -> List[TenRMTest]:
        """Получает все записи 10ПМ для совместимости со старым кодом."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            """
            SELECT r.id, r.exercise_id, r.weight, r.reps, s.created_at, r.day_number, COALESCE(r.unit, 'кг')
            FROM ten_rm_records r
            JOIN ten_rm_sessions s ON s.id = r.session_id
            ORDER BY s.created_at DESC, r.day_number DESC, r.id DESC
            """
        )
        tests = [
            TenRMTest(row[0], row[1], row[2], row[3], row[4][:7], row[5], row[6])
            for row in cursor.fetchall()
        ]
        conn.close()
        return tests

    @staticmethod
    def get_exercise_with_name(exercise_id: int) -> Optional[Exercise]:
        """Получает упражнение по id."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT id, name FROM exercises WHERE id = ?", (exercise_id,))
        row = cursor.fetchone()
        conn.close()
        if row:
            return Exercise(row[0], row[1])
        return None

    @staticmethod
    def get_exercise_with_name_by_name(name: str) -> Optional[Exercise]:
        """Получает упражнение по имени."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("SELECT id, name FROM exercises WHERE name = ?", (name,))
        row = cursor.fetchone()
        conn.close()
        if row:
            return Exercise(row[0], row[1])
        return None

    @staticmethod
    def delete_10rm_session(session_id: int):
        """Удаляет все записи и саму сессию 10ПМ."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute("DELETE FROM ten_rm_records WHERE session_id = ?", (session_id,))
        cursor.execute("DELETE FROM ten_rm_sessions WHERE id = ?", (session_id,))
        conn.commit()
        conn.close()

    @staticmethod
    def mark_workout_complete(workout_id: int):
        """Отмечает тренировку как завершенную."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            "UPDATE workouts SET is_completed = 1, is_skipped = 0 WHERE id = ?",
            (workout_id,),
        )
        conn.commit()
        conn.close()

    @staticmethod
    def mark_workout_skip(workout_id: int):
        """Отмечает тренировку как пропущенную."""
        conn = get_db_connection()
        cursor = conn.cursor()
        cursor.execute(
            "UPDATE workouts SET is_completed = 2, is_skipped = 1 WHERE id = ?",
            (workout_id,),
        )
        conn.commit()
        conn.close()
