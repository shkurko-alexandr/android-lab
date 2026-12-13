package shkurko.lab.coroutines.lessons.model

import shkurko.lab.coroutines.core.engine.progress.Progress

/** Куда ведёт «Продолжить» на главном: урок и номер шага в нём; null — урок не начат, открыть его старт. */
data class LessonPlace(val lesson: Lesson, val step: Int?)

/**
 * Где продолжить уроки: на шаге, который открывали последним, а если его урок пройден — в следующем непройденном.
 * Последний шаг не запомнен (проходили на старой версии) — самый дальний из начатых уроков.
 * null — уроки не начаты или пройдены все: продолжать нечего.
 */
fun List<Lesson>.resumePlace(all: Progress): LessonPlace? {
    val last = firstOrNull { it.number == all.last?.topic } ?: lastOrNull { it.progress(all).anyStarted } ?: return null
    val index = indexOf(last)
    val fromLast = drop(index) + take(index)
    val lesson = fromLast.firstOrNull { !it.progress(all).allRan } ?: return null
    val opened = all.last?.takeIf { it.topic == lesson.number }?.let { lesson.stepIds.indexOf(it.id) }
    val progress = lesson.progress(all)
    val step = when {
        opened != null && opened >= 0 -> opened
        progress.anyStarted -> progress.startStep
        else -> null
    }
    return LessonPlace(lesson, step)
}
