package shkurko.lab.kit.theory

import androidx.compose.runtime.Immutable

/**
 * Оценки карточек глазами экранов теории: сами отзывы хранит каркас, а сброс прогресса их забывает.
 * [keys] — что оценено или лежит в черновиках (ключи — [feedbackKeys]), [forget] — забыть оценки с этими ключами.
 */
@Immutable
class RatedFeedback(private val keys: Set<String>, val forget: (Set<String>) -> Unit) {

    /** Есть ли что сбрасывать: прочитано [read] карточек или есть оценки среди [feedbackKeys]. */
    fun canReset(read: Int, feedbackKeys: Set<String>): Boolean = read > 0 || feedbackKeys.any { it in keys }
}
