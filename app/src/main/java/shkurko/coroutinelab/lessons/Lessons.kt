package shkurko.coroutinelab.lessons

import shkurko.coroutinelab.core.lesson.Lesson
import shkurko.coroutinelab.lessons.l01_suspend.SuspendLesson
import shkurko.coroutinelab.lessons.l02_builders.BuildersLesson
import shkurko.coroutinelab.lessons.l03_context.ContextLesson
import shkurko.coroutinelab.lessons.l04_dispatchers.DispatchersLesson
import shkurko.coroutinelab.lessons.l05_structured.StructuredLesson

/** Готовые уроки — в порядке изучения. */
val allLessons: List<Lesson> = listOf(
    SuspendLesson,
    BuildersLesson,
    ContextLesson,
    DispatchersLesson,
    StructuredLesson,
)

/** Что будет дальше (см. docs/ROADMAP.md). */
val plannedLessons: List<String> = listOf(
    "6. Отмена: все нюансы",
    "7. Исключения и supervisor",
    "8. Параллельные задачи и лимиты",
    "9. Общее состояние: Mutex, atomic",
    "10. Channels и select",
    "11. Flow: холодные потоки",
    "12. Flow: backpressure",
    "13. Flow: комбинирование",
    "14. Flow: ошибки и retry",
    "15. StateFlow и SharedFlow",
    "16. callbackFlow и channelFlow",
    "17. ViewModel и жизненный цикл",
    "18. Мини-фича «поиск»",
    "19. WorkManager: CoroutineWorker",
    "20. Тестирование корутин и Flow",
    "21. Корутины без многопоточности",
)
