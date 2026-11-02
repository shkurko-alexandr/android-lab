package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.core.engine.progress.Progress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress

/**
 * Модуль — уроки на одну большую тему (как раздел теории): [number] с нуля, [subtitle] — о чём он, коротко.
 * Уроки нумеруются сквозь модули.
 */
class LessonModule(
    val number: Int,
    val title: String,
    val subtitle: String,
    val lessons: List<Lesson>,
) {
    /** Прогресс уроков модуля — из него и полоска модуля, и проценты, и галочка. */
    fun progress(all: Progress): List<TopicProgress> = lessons.map { it.progress(all) }
}

/** Прогресс урока: шаги — его карточки и опыты. */
fun Lesson.progress(all: Progress): TopicProgress = TopicProgress(number, stepIds, all)
