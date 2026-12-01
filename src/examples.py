"""
Примеры расширения функционала фитнес-дневника
"""

# ============================================================================
# ПРИМЕР 1: Добавление новых упражнений в БД
# ============================================================================

from db_init import get_db_connection

def add_custom_exercises():
    """Добавляет новые упражнения в БД."""
    conn = get_db_connection()
    cursor = conn.cursor()
    
    new_exercises = [
        ("Подтягивания",),
        ("Отжимания",),
        ("Жим гантелей",),
        ("Тяга гантели в наклоне",),
    ]
    
    try:
        cursor.executemany(
            "INSERT INTO exercises (name) VALUES (?)",
            new_exercises
        )
        conn.commit()
        print("✓ Новые упражнения добавлены")
    except Exception as e:
        print(f"❌ Ошибка: {e}")
    finally:
        conn.close()


# ============================================================================
# ПРИМЕР 2: Создание пользовательского плана тренировок
# ============================================================================

def create_custom_workout_plan():
    """
    Создает пользовательский план с разными упражнениями
    на каждую тренировку.
    """
    from models import DatabaseManager
    
    conn = get_db_connection()
    cursor = conn.cursor()
    
    db = DatabaseManager()
    exercises = db.get_all_exercises()
    
    # Для каждой тренировки назначаем разные упражнения
    workout_exercises = {
        # Тренировка 1 (День жима): жим лежа, жим стоя, тяга в наклоне
        1: [
            (exercises[0].id, 4, 6),  # Жим лежа: 4x6
            (exercises[3].id, 4, 6),  # Жим стоя: 4x6
            (exercises[4].id, 4, 8),  # Тяга в наклоне: 4x8
        ],
        # Тренировка 2 (День ног): приседания, румынская тяга
        2: [
            (exercises[1].id, 4, 6),  # Приседания: 4x6
            (exercises[2].id, 3, 5),  # Становая тяга: 3x5
        ],
        # Тренировка 3 (День жима): альтернативная версия
        3: [
            (exercises[0].id, 3, 8),  # Жим лежа: 3x8
            (exercises[3].id, 3, 8),  # Жим стоя: 3x8
        ],
    }
    
    try:
        cursor.execute("DELETE FROM workout_log")  # Очищаем старый план
        
        for week in range(1, 7):
            for workout_num, exercise_list in workout_exercises.items():
                # Находим ID тренировки
                cursor.execute(
                    "SELECT id FROM workouts WHERE week_number = ? AND workout_number = ?",
                    (week, workout_num)
                )
                workout_id = cursor.fetchone()[0]
                
                # Добавляем упражнения
                for exercise_id, sets, reps in exercise_list:
                    cursor.execute("""
                        INSERT INTO workout_log
                        (workout_id, exercise_id, target_sets, target_reps)
                        VALUES (?, ?, ?, ?)
                    """, (workout_id, exercise_id, sets, reps))
        
        conn.commit()
        print("✓ Пользовательский план создан")
    except Exception as e:
        print(f"❌ Ошибка: {e}")
    finally:
        conn.close()


# ============================================================================
# ПРИМЕР 3: Экспорт результатов в CSV
# ============================================================================

import csv
from datetime import datetime

def export_workout_results_to_csv():
    """Экспортирует все результаты тренировок в CSV."""
    from models import DatabaseManager
    
    db = DatabaseManager()
    workouts = db.get_all_workouts()
    
    filename = f"workout_results_{datetime.now().strftime('%Y%m%d_%H%M%S')}.csv"
    
    with open(filename, 'w', newline='', encoding='utf-8') as f:
        writer = csv.writer(f)
        writer.writerow([
            'Неделя', 'Тренировка', 'Упражнение',
            'Целевые подходы', 'Целевые репы',
            'Фактический вес', 'Фактические подходы', 'Фактические репы',
            'Статус'
        ])
        
        for workout in workouts:
            exercises = db.get_exercises_for_workout(workout.id)
            
            for ex in exercises:
                status = 'Завершено' if ex.actual_weight else 'Не завершено'
                writer.writerow([
                    workout.week_number,
                    workout.workout_number,
                    ex.exercise_name,
                    ex.target_sets,
                    ex.target_reps,
                    ex.actual_weight or '',
                    ex.actual_sets or '',
                    ex.actual_reps or '',
                    status
                ])
    
    print(f"✓ Результаты экспортированы в {filename}")


# ============================================================================
# ПРИМЕР 4: Расчет估计 1RM на основе теста 10ПМ
# ============================================================================

def calculate_1rm_from_10rm(weight, reps=10):
    """
    Рассчитывает предполагаемый 1RM на основе тестового веса.
    Используется формула Брзицки: 1RM = weight × (36 / (37 - reps))
    """
    if reps >= 37:
        return None
    
    one_rm = weight * (36 / (37 - reps))
    return round(one_rm, 1)


def show_estimated_1rm():
    """Показывает предполагаемые 1RM для всех упражнений."""
    from models import DatabaseManager
    
    db = DatabaseManager()
    
    print("\nПРЕДПОЛАГАЕМЫЙ 1RM (на основе 10ПМ)")
    print("=" * 60)
    
    exercises = db.get_all_exercises()
    for ex in exercises:
        history = db.get_exercise_history(ex.id, limit=1)
        if history:
            test = history[0]
            one_rm = calculate_1rm_from_10rm(test.weight, test.reps)
            if one_rm:
                print(f"  {ex.name}: {test.weight}кг x{test.reps} → ~{one_rm}кг (1RM)")


# ============================================================================
# ПРИМЕР 5: Статистика по прогрессу
# ============================================================================

def show_progress_statistics():
    """Показывает статистику прогресса."""
    from models import DatabaseManager
    
    db = DatabaseManager()
    workouts = db.get_all_workouts()
    
    completed = sum(1 for w in workouts if w.is_completed)
    total = len(workouts)
    
    print("\nСТАТИСТИКА ПРОГРЕССА")
    print("=" * 60)
    print(f"  Завершено тренировок: {completed} из {total}")
    print(f"  Прогресс: {completed}/{total} ({100*completed//total if total > 0 else 0}%)")
    
    exercises_completed = 0
    exercises_total = 0
    
    for workout in workouts:
        exercises = db.get_exercises_for_workout(workout.id)
        exercises_total += len(exercises)
        exercises_completed += sum(1 for ex in exercises if ex.actual_weight)
    
    print(f"  Выполнено упражнений: {exercises_completed} из {exercises_total}")
    if exercises_total > 0:
        print(f"  Прогресс упражнений: {100*exercises_completed//exercises_total}%")


# ============================================================================
# ПРИМЕР 6: Поиск лучшего результата по упражнению
# ============================================================================

def find_best_result_for_exercise(exercise_name):
    """Находит лучший результат для упражнения."""
    from models import DatabaseManager
    
    db = DatabaseManager()
    exercises = db.get_all_exercises()
    
    exercise = None
    for ex in exercises:
        if ex.name.lower() == exercise_name.lower():
            exercise = ex
            break
    
    if not exercise:
        print(f"❌ Упражнение '{exercise_name}' не найдено")
        return
    
    history = db.get_exercise_history(exercise.id, limit=100)
    
    if not history:
        print(f"❌ История результатов не найдена")
        return
    
    best = max(history, key=lambda t: t.weight)
    
    print(f"\nЛУЧШИЙ РЕЗУЛЬТАТ: {exercise.name}")
    print(f"  Вес: {best.weight}кг x{best.reps}")
    print(f"  Дата: {best.date}")


# ============================================================================
# ГЛАВНОЕ МЕНЮ ПРИМЕРОВ
# ============================================================================

if __name__ == "__main__":
    print("\nПРИМЕРЫ РАСШИРЕНИЯ ФУНКЦИОНАЛА")
    print("=" * 60)
    print("\nДоступные примеры:")
    print("  1. add_custom_exercises() - Добавить новые упражнения")
    print("  2. create_custom_workout_plan() - Создать пользовательский план")
    print("  3. export_workout_results_to_csv() - Экспортировать результаты")
    print("  4. calculate_1rm_from_10rm(weight, reps) - Расчет 1RM")
    print("  5. show_estimated_1rm() - Показать предполагаемые 1RM")
    print("  6. show_progress_statistics() - Статистика прогресса")
    print("  7. find_best_result_for_exercise(name) - Лучший результат")
    
    print("\nПримеры использования:")
    print("  from examples import *")
    print("  add_custom_exercises()")
    print("  show_progress_statistics()")
    print("  find_best_result_for_exercise('Жим лежа')")
