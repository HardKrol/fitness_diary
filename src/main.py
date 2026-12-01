"""Главный UI-файл фитнес-дневника на KivyMD."""

from collections import defaultdict

from kivy.metrics import dp
from kivy.uix.screenmanager import ScreenManager
from kivy.uix.spinner import Spinner
from kivy.uix.scrollview import ScrollView

from kivymd.app import MDApp
from kivymd.uix.boxlayout import MDBoxLayout
from kivymd.uix.button import MDRaisedButton, MDFlatButton
from kivymd.uix.card import MDCard
from kivymd.uix.dialog import MDDialog
from kivymd.uix.label import MDLabel
from kivymd.uix.list import MDList, TwoLineIconListItem, IconLeftWidget
from kivymd.uix.screen import MDScreen
from kivymd.uix.textfield import MDTextField

from db_init import init_db, populate_sample_data
from models import DatabaseManager


class MainScreen(MDScreen):
    """Главный экран со списком недель и тренировок."""

    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.name = 'main'
        self.db = DatabaseManager()
        self.build_ui()

    def build_ui(self):
        """Строит главный экран."""
        root = MDBoxLayout(orientation='vertical', padding=dp(12), spacing=dp(10))

        title = MDLabel(
            text='Фитнес-дневник (6 недель)',
            halign='center',
            font_style='H5',
            theme_text_color='Primary',
            size_hint_y=None,
            height=dp(40),
        )
        root.add_widget(title)

        scroll = ScrollView(size_hint=(1, 1))
        list_container = MDList()

        for week_number in range(1, 7):
            week_label = MDLabel(
                text=f'Неделя {week_number}',
                font_style='Subtitle1',
                theme_text_color='Secondary',
                size_hint_y=None,
                height=dp(30),
            )
            list_container.add_widget(week_label)

            workouts = self.db.get_all_workouts()
            for workout in workouts:
                if workout.week_number == week_number:
                    self._add_workout_item(list_container, workout)

        scroll.add_widget(list_container)
        root.add_widget(scroll)

        bottom = MDBoxLayout(size_hint_y=None, height=dp(48), spacing=dp(10))
        base_btn = MDRaisedButton(text='База 10ПМ', on_release=self.go_to_ten_rm)
        bottom.add_widget(base_btn)
        root.add_widget(bottom)

        self.add_widget(root)

    def _add_workout_item(self, parent, workout):
        """Добавляет тренировку в список."""
        status = self._get_workout_status(workout)
        icon_name = {
            'completed': 'check-circle',
            'active': 'play-circle',
            'skipped': 'skip-next-circle',
            'blocked': 'lock',
        }[status]
        icon_color = {
            'completed': (0.2, 0.8, 0.4, 1),
            'active': (0.2, 0.6, 1, 1),
            'skipped': (0.8, 0.7, 0.2, 1),
            'blocked': (0.6, 0.6, 0.6, 1),
        }[status]

        item = TwoLineIconListItem(
            text=f'Тренировка {workout.workout_number}',
            secondary_text=self._status_label(status),
            divider=None,
        )
        icon = IconLeftWidget(icon=icon_name)
        icon.color = icon_color
        item.add_widget(icon)

        if status in ('completed', 'active', 'skipped'):
            item.bind(on_release=lambda instance, workout_id=workout.id: self.go_to_workout(workout_id))
        else:
            item.disabled = True
            item.opacity = 0.6

        parent.add_widget(item)

    @staticmethod
    def _status_label(status):
        labels = {
            'completed': 'Завершена',
            'active': 'Активна',
            'skipped': 'Пропущена',
            'blocked': 'Заблокирована',
        }
        return labels.get(status, 'Неизвестно')

    def _get_workout_status(self, workout):
        """Определяет статус тренировки."""
        if workout.is_completed == 1:
            return 'completed'
        if workout.is_completed == 2 or workout.is_skipped:
            return 'skipped'

        all_workouts = self.db.get_all_workouts()
        first_incomplete = None
        for candidate in all_workouts:
            if candidate.is_completed == 0 and not candidate.is_skipped:
                first_incomplete = candidate
                break

        if first_incomplete is None:
            return 'completed'
        if workout.id == first_incomplete.id:
            return 'active'
        if workout.id < first_incomplete.id:
            return 'completed'
        return 'blocked'

    def go_to_workout(self, workout_id):
        """Переходит на экран тренировки."""
        self.manager.get_screen('workout_overview').set_workout(workout_id)
        self.manager.current = 'workout_overview'

    def go_to_ten_rm(self, instance):
        """Переходит на экран 10ПМ."""
        self.manager.current = 'ten_rm'


class WorkoutOverviewScreen(MDScreen):
    """Экран обзора текущей тренировки."""

    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.name = 'workout_overview'
        self.db = DatabaseManager()
        self.current_workout_id = None

    def set_workout(self, workout_id):
        """Устанавливает текущую тренировку."""
        self.current_workout_id = workout_id
        self.clear_widgets()
        self.build_ui()

    def build_ui(self):
        """Строит UI рабочего экрана."""
        workout = self.db.get_workout_by_id(self.current_workout_id)
        if workout is None:
            return

        root = MDBoxLayout(orientation='vertical', padding=dp(12), spacing=dp(12))
        header = MDLabel(
            text=f'Неделя {workout.week_number}, Тренировка {workout.workout_number}',
            halign='center',
            font_style='H6',
            size_hint_y=None,
            height=dp(36),
        )
        root.add_widget(header)

        scroll = ScrollView(size_hint=(1, 1))
        cards = MDBoxLayout(orientation='vertical', spacing=dp(12), size_hint_y=None)
        cards.bind(minimum_height=cards.setter('height'))

        exercises = self.db.get_exercises_for_workout(self.current_workout_id)
        for exercise in exercises:
            latest_weight = self.db.get_latest_10rm_weight(exercise.exercise_id)
            latest_record = self.db.get_latest_10rm_record(exercise.exercise_id)
            weight_text = 'Вес: не задан'
            if latest_weight is None:
                weight_text = 'Вес: не задан'
            else:
                unit = latest_record.unit if latest_record else 'кг'
                weight_text = f'Вес: {latest_weight} {unit}'

            card = MDCard(
                orientation='vertical',
                padding=dp(12),
                radius=[dp(12)],
                size_hint_y=None,
                height=dp(180),
            )
            card_layout = MDBoxLayout(orientation='vertical', spacing=dp(6))
            card_layout.add_widget(MDLabel(text=exercise.exercise_name, font_style='Subtitle1', bold=True))
            card_layout.add_widget(MDLabel(text=f'Подходы: {exercise.target_sets}   Повторы: {exercise.target_reps}'))
            card_layout.add_widget(MDLabel(text=weight_text, theme_text_color='Primary'))
            card.add_widget(card_layout)
            cards.add_widget(card)

        scroll.add_widget(cards)
        root.add_widget(scroll)

        action_row = MDBoxLayout(size_hint_y=None, height=dp(48), spacing=dp(10))
        complete_btn = MDRaisedButton(text='Завершить тренировку', on_release=self.complete_workout)
        skip_btn = MDFlatButton(text='Пропустить тренировку', on_release=self.skip_workout)
        back_btn = MDFlatButton(text='Назад', on_release=self.go_back)
        action_row.add_widget(complete_btn)
        action_row.add_widget(skip_btn)
        action_row.add_widget(back_btn)
        root.add_widget(action_row)

        self.add_widget(root)

    def complete_workout(self, instance):
        """Отмечает тренировку как завершенную."""
        self.db.mark_workout_complete(self.current_workout_id)
        self._show_message('Тренировка завершена.')

    def skip_workout(self, instance):
        """Отмечает тренировку как пропущенную."""
        self.db.mark_workout_skip(self.current_workout_id)
        self._show_message('Тренировка пропущена.')

    def _show_message(self, message):
        """Показывает уведомление и возвращает на главный экран."""
        dialog = MDDialog(
            title='Готово',
            text=message,
            buttons=[MDFlatButton(text='OK', on_release=lambda *args: self._close_dialog(dialog))],
        )
        dialog.open()

    def _close_dialog(self, dialog):
        """Закрывает диалог и возвращает на главный экран."""
        dialog.dismiss()
        self.manager.current = 'main'

    def go_back(self, instance):
        """Возвращается на главный экран."""
        self.manager.current = 'main'


class TenRMScreen(MDScreen):
    """Экран со списком сессий 10ПМ."""

    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.name = 'ten_rm'
        self.db = DatabaseManager()

    def on_enter(self):
        """Обновляет список сессий при каждом входе."""
        self.clear_widgets()
        self.build_ui()

    def build_ui(self):
        """Строит список созданных замеров."""
        root = MDBoxLayout(orientation='vertical', padding=dp(12), spacing=dp(10))
        title = MDLabel(
            text='База 10ПМ',
            font_style='H6',
            halign='center',
            size_hint_y=None,
            height=dp(36),
        )
        root.add_widget(title)

        scroll = ScrollView(size_hint=(1, 1))
        list_container = MDList()
        sessions = self.db.get_all_ten_rm_sessions()

        for session in sessions:
            item = TwoLineIconListItem(
                text=session.created_at,
                secondary_text='Открыть замер',
                divider=None,
                on_release=lambda instance, session_id=session.id: self.open_session(session_id),
            )
            item.add_widget(IconLeftWidget(icon='calendar'))
            list_container.add_widget(item)

        if not sessions:
            list_container.add_widget(MDLabel(text='Пока нет созданных замеров', halign='center'))

        scroll.add_widget(list_container)
        root.add_widget(scroll)

        actions = MDBoxLayout(size_hint_y=None, height=dp(48), spacing=dp(10))
        create_btn = MDRaisedButton(text='Создать новый замер', on_release=self.create_new_session)
        back_btn = MDFlatButton(text='Назад', on_release=self.go_back)
        actions.add_widget(create_btn)
        actions.add_widget(back_btn)
        root.add_widget(actions)

        self.add_widget(root)

    def create_new_session(self, instance):
        """Создает новую сессию и сразу открывает её."""
        session_id = self.db.create_ten_rm_session()
        self.open_session(session_id)

    def open_session(self, session_id):
        """Открывает конкретную сессию замера."""
        target_screen = self.manager.get_screen('ten_rm_session')
        target_screen.open_session(session_id)
        self.manager.current = 'ten_rm_session'

    def go_back(self, instance):
        """Возвращается на главный экран."""
        self.manager.current = 'main'


class TenRMSessionScreen(MDScreen):
    """Экран просмотра и редактирования результатов 10ПМ в едином окне."""

    DAY_EXERCISES = {
        1: [
            'Жим в Смитте на наклонной',
            'Тяга горизонтального блока средним хватом',
            'Разгибание голени в тренажере',
            'Махи гантелей',
            'Сгибание рук с гантелями',
        ],
        2: [
            'Жим ногами',
            'Тяга вертикального блока',
            'Разгибание рук в блоке',
            'Сгибание голени в тренажере',
            'Икры в тренажере',
        ],
    }

    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.name = 'ten_rm_session'
        self.db = DatabaseManager()
        self.session_id = None
        self.is_edit_mode = False
        self.field_map = {}
        self.input_fields = []

    def open_session(self, session_id):
        """Открывает выбранную сессию."""
        self.session_id = session_id
        self.is_edit_mode = False
        self.field_map = {}
        self.input_fields = []
        self.clear_widgets()
        self.build_ui()

    def build_ui(self):
        """Строит интерфейс редактирования/просмотра замера."""
        self.input_fields = []
        session = self.db.get_ten_rm_session_by_id(self.session_id)
        existing_records = self.db.get_session_records(self.session_id)
        self.is_edit_mode = not bool(existing_records)

        root = MDBoxLayout(orientation='vertical', padding=dp(12), spacing=dp(12))
        title = MDLabel(
            text=f'Замер {session.created_at}' if session else 'Замер',
            font_style='H6',
            halign='center',
            size_hint_y=None,
            height=dp(36),
        )
        root.add_widget(title)

        scroll = ScrollView(size_hint=(1, 1))
        content = MDBoxLayout(orientation='vertical', spacing=dp(12), size_hint_y=None)
        content.bind(minimum_height=content.setter('height'))

        values_by_day = {day: {} for day in (1, 2)}
        for record in existing_records:
            values_by_day.setdefault(record.day_number, {})[record.exercise_id] = record

        for day_number in (1, 2):
            day_title = MDLabel(
                text=f'День {day_number}',
                font_style='Subtitle1',
                bold=True,
                size_hint_y=None,
                height=dp(28),
            )
            content.add_widget(day_title)

            day_fields = {}
            for exercise_name in self.DAY_EXERCISES.get(day_number, []):
                exercise = self.db.get_exercise_with_name_by_name(exercise_name)
                if exercise is None:
                    continue

                record = values_by_day.get(day_number, {}).get(exercise.id)
                row = MDBoxLayout(orientation='horizontal', spacing=dp(8), size_hint_y=None, height=dp(62))

                weight_field = MDTextField(
                    hint_text='Вес',
                    text=str(record.weight) if record else '',
                    size_hint_x=0.4,
                    disabled=not self.is_edit_mode,
                )
                self.input_fields.append(weight_field)
                reps_field = MDTextField(
                    hint_text='Повторы',
                    text=str(record.reps) if record else '',
                    size_hint_x=0.3,
                    disabled=not self.is_edit_mode,
                )
                self.input_fields.append(reps_field)
                unit_spinner = Spinner(
                    text=record.unit if record else 'кг',
                    values=['кг', 'lbs'],
                    size_hint_x=0.3,
                    height=dp(40),
                    disabled=not self.is_edit_mode,
                )

                row.add_widget(weight_field)
                row.add_widget(reps_field)
                row.add_widget(unit_spinner)

                label = MDLabel(text=exercise_name, font_style='Body2', bold=True, size_hint_y=None, height=dp(24))
                content.add_widget(label)
                content.add_widget(row)

                day_fields[exercise_name] = {
                    'weight': weight_field,
                    'reps': reps_field,
                    'unit': unit_spinner,
                }

            self.field_map[day_number] = day_fields

        scroll.add_widget(content)
        root.add_widget(scroll)

        actions = MDBoxLayout(size_hint_y=None, height=dp(48), spacing=dp(10))
        if self.is_edit_mode:
            save_btn = MDRaisedButton(text='Сохранить', on_release=self.save_results)
            actions.add_widget(save_btn)
        else:
            edit_btn = MDRaisedButton(text='Изменить результаты', on_release=self.enable_edit_mode)
            actions.add_widget(edit_btn)

        delete_btn = MDFlatButton(
            text='Удалить замер',
            theme_text_color='Custom',
            text_color=[1, 0, 0, 1],
            on_release=self.delete_session,
        )
        actions.add_widget(delete_btn)

        back_btn = MDFlatButton(text='Назад', on_release=self.go_back)
        actions.add_widget(back_btn)
        root.add_widget(actions)

        self.add_widget(root)

    def enable_edit_mode(self, instance):
        """Переводит экран в режим редактирования."""
        for field in self.input_fields:
            field.disabled = False
        self.is_edit_mode = True
        self.clear_widgets()
        self.build_ui()

    def delete_session(self, instance):
        """Удаляет текущую сессию вместе со всеми записями."""
        self.db.delete_10rm_session(self.session_id)
        self.manager.current = 'ten_rm'

    def save_results(self, instance):
        """Сохраняет все значения для текущей сессии."""
        try:
            results_by_day = {}
            for day_number, fields_by_exercise in self.field_map.items():
                results = []
                for exercise_name, fields in fields_by_exercise.items():
                    weight_raw = fields['weight'].text.strip()
                    reps_raw = fields['reps'].text.strip()
                    if not weight_raw or not reps_raw:
                        continue

                    exercise = self.db.get_exercise_with_name_by_name(exercise_name)
                    if exercise is None:
                        continue

                    results.append({
                        'exercise_id': exercise.id,
                        'weight': float(weight_raw),
                        'reps': int(reps_raw),
                        'unit': fields['unit'].text,
                    })
                if results:
                    results_by_day[day_number] = results

            self.db.save_session_results(self.session_id, results_by_day)
            self.is_edit_mode = False
            self.clear_widgets()
            self.build_ui()
        except Exception:
            dialog = MDDialog(
                title='Ошибка',
                text='Проверьте корректность введённых данных.',
                buttons=[MDFlatButton(text='OK', on_release=lambda *args: dialog.dismiss())],
            )
            dialog.open()

    def go_back(self, instance):
        """Возвращается к списку сессий."""
        self.manager.current = 'ten_rm'


class FitnessApp(MDApp):
    """Главное приложение."""

    def build(self):
        """Строит приложение."""
        self.theme_cls.theme_style = 'Dark'
        self.theme_cls.primary_palette = 'Blue'

        init_db()
        populate_sample_data()

        sm = ScreenManager()
        sm.add_widget(MainScreen())
        sm.add_widget(WorkoutOverviewScreen())
        sm.add_widget(TenRMScreen())
        sm.add_widget(TenRMSessionScreen())
        sm.current = 'main'
        return sm


if __name__ == '__main__':
    FitnessApp().run()
