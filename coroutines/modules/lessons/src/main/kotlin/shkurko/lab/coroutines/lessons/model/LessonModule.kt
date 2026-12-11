package shkurko.lab.coroutines.lessons.model

import shkurko.lab.coroutines.core.engine.progress.Progress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.kit.designsystem.text.plural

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
    /** «Модуль 1» — в шапке урока и списка его уроков: видно, где ты в курсе. */
    val label: String
        get() = "Модуль $number"

    /** «3 урока: 1–3» — уроки нумеруются сквозь модули, по номерам видно, в каком модуле искать урок. */
    val lessonsLabel: String
        get() = "${plural(lessons.size, "урок", "урока", "уроков")}: " +
            if (lessons.size == 1) "${lessons.first().number}" else "${lessons.first().number}–${lessons.last().number}"

    /** Прогресс уроков модуля — из него и полоска модуля, и проценты, и галочка. */
    fun progress(all: Progress): List<TopicProgress> = lessons.map { it.progress(all) }
}

/** Прогресс урока: шаги — его карточки и опыты. */
fun Lesson.progress(all: Progress): TopicProgress = TopicProgress(number, stepIds, all)
