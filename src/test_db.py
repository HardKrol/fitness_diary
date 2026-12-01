"""Скрипт для тестирования и управления БД фитнес-дневника."""

from db_init import init_db, populate_sample_data, get_db_connection
from models import DatabaseManager


def print_separator():
    """Печатает разделитель."""
    print("\n" + "=" * 60 + "\n")


def show_exercises():
    """Показывает все упражнения."""
    print("УПРАЖНЕНИЯ")
    print("-" * 60)
    
    db = DatabaseManager()
    exercises = db.get_all_exercises()
    
    for ex in exercises:
        print(f"  ID: {ex.id:2d} | {ex.name}")
    
    print(f"\nВсего упражнений: {len(exercises)}")


def show_workouts():
    """Показывает все тренировки."""
    print("ТРЕНИРОВКИ")
    print("-" * 60)
    
    db = DatabaseManager()
    workouts = db.get_all_workouts()
    
    current_week = None
    for workout in workouts:
        if workout.week_number != current_week:
            current_week = workout.week_number
            print(f"\nНеделя {current_week}:")
        
        status = "✓ Завершена" if workout.is_completed else "  Не завершена"
        print(
            f"  Тренировка {workout.workout_number}: "
            f"ID={workout.id:2d} {status}"
        )


def show_workout_exercises(workout_id):
    """Показывает упражнения для конкретной тренировки."""
    print(f"УПРАЖНЕНИЯ ТРЕНИРОВКИ #{workout_id}")
    print("-" * 60)
    
    db = DatabaseManager()
    exercises = db.get_exercises_for_workout(workout_id)
    
    if not exercises:
        print("  Упражнения не найдены")
        return
    
    for ex in exercises:
        print(f"\nУпражнение: {ex.exercise_name}")
        print(f"  Целевые: {ex.target_sets}x{ex.target_reps}")
        
        if ex.actual_weight:
            print(
                f"  Выполнено: {ex.actual_weight}кг x{ex.actual_sets}x{ex.actual_reps}"
            )
        else:
            print("  Результаты: не заполнены")


def show_ten_rm_tests():
    """Показывает все тесты 10ПМ."""
    print("БАЗА 10ПМ ТЕСТОВ")
    print("-" * 60)
    
    db = DatabaseManager()
    tests = db.get_all_ten_rm_tests()
    
    if not tests:
        print("  Тесты не найдены")
        return
    
    current_exercise = None
    for test in tests:
        exercise = db.get_exercise_with_name(test.exercise_id)
        
        if exercise.name != current_exercise:
            current_exercise = exercise.name
            print(f"\n{current_exercise}:")
        
        print(f"  {test.date}: {test.weight}кг x{test.reps}")


def show_exercise_history(exercise_id):
    """Показывает историю 10ПМ для упражнения."""
    db = DatabaseManager()
    exercise = db.get_exercise_with_name(exercise_id)
    history = db.get_exercise_history(exercise_id)
    
    print(f"ИСТОРИЯ 10ПМ: {exercise.name}")
    print("-" * 60)
    
    if not history:
        print("  История не найдена")
        return
    
    for test in history:
        print(f"  {test.date}: {test.weight}кг x{test.reps}")


def save_test_result():
    """Интерактивно добавляет новый тест 10ПМ."""
    print("\nДОБАВИТЬ НОВЫЙ 10ПМ ТЕСТ")
    print("-" * 60)
    
    db = DatabaseManager()
    exercises = db.get_all_exercises()
    
    print("\nДоступные упражнения:")
    for i, ex in enumerate(exercises):
        print(f"  {i+1}. {ex.name}")
    
    try:
        choice = int(input("\nВыберите номер упражнения: ")) - 1
        if choice < 0 or choice >= len(exercises):
            print("❌ Некорректный выбор")
            return
        
        exercise = exercises[choice]
        weight = float(input(f"Введите вес для {exercise.name} (кг): "))
        reps = int(input("Введите количество повторений: "))
        date = input("Введите дату (YYYY-MM-DD) или Enter для сегодня: ").strip()
        
        if not date:
            from datetime import datetime
            date = datetime.now().strftime("%Y-%m-%d")
        
        db.add_ten_rm_test(exercise.id, weight, reps, date)
        print(f"✓ Тест добавлен: {exercise.name} {weight}кг x{reps} ({date})")
    
    except ValueError:
        print("❌ Некорректные данные")


def save_workout_result():
    """Интерактивно сохраняет результаты упражнения в тренировку."""
    print("\nСОХРАНИТЬ РЕЗУЛЬТАТ УПРАЖНЕНИЯ")
    print("-" * 60)
    
    db = DatabaseManager()
    
    try:
        workout_id = int(input("Введите ID тренировки: "))
        exercises = db.get_exercises_for_workout(workout_id)
        
        if not exercises:
            print("❌ Упражнения не найдены для этой тренировки")
            return
        
        print("\nУпражнения:")
        for i, ex in enumerate(exercises):
            print(f"  {i+1}. {ex.exercise_name} ({ex.target_sets}x{ex.target_reps})")
        
        choice = int(input("\nВыберите номер упражнения: ")) - 1
        if choice < 0 or choice >= len(exercises):
            print("❌ Некорректный выбор")
            return
        
        ex = exercises[choice]
        weight = float(input("Введите фактический вес (кг): "))
        sets = int(input("Введите количество подходов: "))
        reps = int(input("Введите количество повторений: "))
        
        db.save_workout_exercise(ex.id, weight, sets, reps)
        print(f"✓ Результат сохранен: {ex.exercise_name} {weight}кг x{sets}x{reps}")
    
    except ValueError:
        print("❌ Некорректные данные")


def reset_database():
    """Пересоздает БД с примерными данными."""
    print("\n⚠️  ПЕРЕСОЗДАНИЕ БД")
    print("-" * 60)
    
    confirm = input("Вы уверены? Все данные будут потеряны (y/n): ").lower()
    if confirm == 'y':
        import os
        from pathlib import Path
        
        db_path = Path(__file__).parent / "fitness.db"
        if db_path.exists():
            os.remove(db_path)
            print("✓ Старая БД удалена")
        
        init_db()
        populate_sample_data()
        print("✓ БД пересоздана с примерными данными")
    else:
        print("Отменено")


def main():
    """Главное меню."""
    print("\n" + "=" * 60)
    print("ФИТНЕС-ДНЕВНИК - Управление БД")
    print("=" * 60)
    
    # Инициализируем БД при первом запуске
    init_db()
    populate_sample_data()
    
    while True:
        print_separator()
        print("МЕНЮ:")
        print("  1. Показать все упражнения")
        print("  2. Показать все тренировки")
        print("  3. Показать упражнения тренировки")
        print("  4. Показать базу 10ПМ тестов")
        print("  5. Показать историю упражнения")
        print("  6. Добавить тест 10ПМ")
        print("  7. Сохранить результат упражнения")
        print("  8. Пересоздать БД")
        print("  0. Выход")
        
        choice = input("\nВыберите опцию: ").strip()
        
        if choice == '1':
            print_separator()
            show_exercises()
        
        elif choice == '2':
            print_separator()
            show_workouts()
        
        elif choice == '3':
            print_separator()
            try:
                workout_id = int(input("Введите ID тренировки: "))
                print_separator()
                show_workout_exercises(workout_id)
            except ValueError:
                print("❌ Некорректный ID")
        
        elif choice == '4':
            print_separator()
            show_ten_rm_tests()
        
        elif choice == '5':
            print_separator()
            try:
                ex_id = int(input("Введите ID упражнения: "))
                print_separator()
                show_exercise_history(ex_id)
            except ValueError:
                print("❌ Некорректный ID")
        
        elif choice == '6':
            save_test_result()
        
        elif choice == '7':
            save_workout_result()
        
        elif choice == '8':
            reset_database()
        
        elif choice == '0':
            print("\nДо свидания!")
            break
        
        else:
            print("❌ Некорректный выбор")


if __name__ == "__main__":
    main()
