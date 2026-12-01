#!/usr/bin/env python3
"""
Скрипт для запуска фитнес-дневника
Позволяет выбрать режим работы (GUI или CLI)
"""

import sys
import subprocess
from pathlib import Path


def print_header():
    """Печатает заголовок."""
    print("\n" + "=" * 60)
    print("ФИТНЕС-ДНЕВНИК НА KIVY")
    print("=" * 60)


def check_dependencies():
    """Проверяет установленные зависимости."""
    print("\n📦 Проверка зависимостей...")
    
    try:
        import kivy
        print("  ✓ Kivy установлен")
    except ImportError:
        print("  ✗ Kivy НЕ установлен")
        print("  Установите: pip install -r requirements.txt")
        return False
    
    return True


def run_gui_app():
    """Запускает графический интерфейс."""
    print("\n🚀 Запуск GUI приложения...")
    print("-" * 60)
    
    try:
        import main
        app = main.FitnessApp()
        app.run()
    except Exception as e:
        print(f"❌ Ошибка при запуске GUI: {e}")
        return False
    
    return True


def run_cli_test():
    """Запускает CLI интерфейс для тестирования."""
    print("\n🚀 Запуск CLI интерфейса...")
    print("-" * 60)
    
    try:
        import test_db
        test_db.main()
    except Exception as e:
        print(f"❌ Ошибка при запуске CLI: {e}")
        return False
    
    return True


def show_quick_examples():
    """Показывает примеры использования."""
    print("\n💡 БЫСТРЫЕ ПРИМЕРЫ:")
    print("-" * 60)
    
    examples = [
        ("Инициализация БД", "python3 db_init.py"),
        ("CLI интерфейс", "python3 test_db.py"),
        ("GUI приложение", "python3 main.py"),
        ("Показать прогресс", "python3 -c \"from examples import *; show_progress_statistics()\""),
        ("Экспортировать результаты", "python3 -c \"from examples import *; export_workout_results_to_csv()\""),
    ]
    
    for name, cmd in examples:
        print(f"  {name}:")
        print(f"    $ {cmd}")


def main():
    """Главное меню."""
    print_header()
    
    if not check_dependencies():
        sys.exit(1)
    
    print("\n📋 ВЫБЕРИТЕ РЕЖИМ:")
    print("  1. Запустить GUI приложение")
    print("  2. Запустить CLI интерфейс (тестирование БД)")
    print("  3. Показать примеры использования")
    print("  0. Выход")
    
    choice = input("\nВыбор: ").strip()
    
    if choice == '1':
        run_gui_app()
    elif choice == '2':
        run_cli_test()
    elif choice == '3':
        show_quick_examples()
    elif choice == '0':
        print("\nДо свидания!")
    else:
        print("❌ Некорректный выбор")


if __name__ == "__main__":
    main()
