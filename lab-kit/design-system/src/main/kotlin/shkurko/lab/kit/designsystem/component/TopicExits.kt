package shkurko.lab.kit.designsystem.component

import androidx.compose.runtime.Immutable

/**
 * Куда уходят из темы теории или урока: [back] — назад, [nextTopic] и [previousTopic] — в соседние (null — их нет).
 * [list] — к списку тем раздела, не всегда «назад»: тему могли открыть из поиска.
 */
@Immutable
class TopicExits(
    val back: () -> Unit,
    val list: () -> Unit,
    val nextTopic: (() -> Unit)?,
    val previousTopic: (() -> Unit)?,
) {
    /** Дальше из темы: в следующую, за последней — [atEnd]. */
    fun toNext(atEnd: () -> Unit): Unit = nextTopic?.invoke() ?: atEnd()

    /** Назад со стартового экрана: в прошлую тему, у первой — [atStart]. */
    fun toPrevious(atStart: () -> Unit): Unit = previousTopic?.invoke() ?: atStart()
}
