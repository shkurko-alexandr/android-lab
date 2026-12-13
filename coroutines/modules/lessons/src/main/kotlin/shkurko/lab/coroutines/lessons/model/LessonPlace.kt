package shkurko.lab.coroutines.lessons.model

import shkurko.lab.coroutines.core.engine.progress.ExperimentKey
import shkurko.lab.coroutines.core.engine.progress.INTRO_STEP
import shkurko.lab.coroutines.core.engine.progress.Progress

/** Куда ведёт «Продолжить» на главном: урок и номер шага в нём; null — стартовый экран урока. */
data class LessonPlace(val lesson: Lesson, val step: Int?)

/**
 * Где продолжить уроки: в уроке, который открывали последним, а если он пройден — в следующем непройденном, по кругу.
 * Последний не запомнен (проходили на старой версии) — самый дальний из начатых. Шаг урока — [resumeStep].
 * null — уроки не начаты или пройдены все: продолжать нечего.
 */
fun List<Lesson>.resumePlace(all: Progress): LessonPlace? {
    val last = firstOrNull { it.number == all.last?.topic } ?: lastOrNull { it.progress(all).anyStarted } ?: return null
    val index = indexOf(last)
    val fromLast = drop(index) + take(index)
    val lesson = fromLast.firstOrNull { !it.progress(all).allRan } ?: return null
    return LessonPlace(lesson, lesson.resumeStep(all))
}

/**
 * Первый непройденный шаг: пропущенный опыт важнее места, а на готовый опыт возвращаться незачем. Исключение —
 * остановился раньше него на карточке или стартовом экране (null): карточка пройдена, как только её открыли,
 * но дочитана ли — неизвестно.
 */
private fun Lesson.resumeStep(all: Progress): Int? {
    val progress = progress(all)
    val unfinished = progress.startStep
    val last: ExperimentKey? = all.last?.takeIf { it.topic == number }
    val stopped = stepIds.indexOf(last?.id)
    return when {
        last?.id == INTRO_STEP || (last == null && !progress.anyStarted) -> null
        stopped in 0 until unfinished && steps[stopped] is LessonStep.Card -> stopped
        else -> unfinished
    }
}
