package shkurko.lab.kit.shell

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene

/** Ключ metadata записи стека: её маршрут — по нему переход решает, сдвигать ли экран вбок. */
internal const val ROUTE_METADATA = "route"

/**
 * Смена экрана: из темы в соседнюю тему того же вида — сдвиг вбок по направлению (как листание карточек внутри темы),
 * остальное — без анимации.
 */
internal fun screenTransition(from: Scene<*>, to: Scene<*>): ContentTransform {
    val direction = topicSlide(from.metadata[ROUTE_METADATA] as? Route, to.metadata[ROUTE_METADATA] as? Route)
    return when (direction) {
        null -> EnterTransition.None togetherWith ExitTransition.None

        else -> slideInHorizontally { width -> width * direction } togetherWith
            slideOutHorizontally { width -> -width * direction }
    }
}

/**
 * Куда сдвигать при переходе [from] → [to]: 1 — вперёд (новая тема въезжает справа), -1 — назад, null — это не переход
 * между темами одного вида (теория ↔ теория, опыты ↔ опыты).
 */
internal fun topicSlide(from: Route?, to: Route?): Int? {
    val a = from?.topicOrder() ?: return null
    val b = to?.topicOrder() ?: return null
    return when {
        a.first != b.first || a.second == b.second -> null
        b.second > a.second -> 1
        else -> -1
    }
}

/** Вид темы и её место по порядку; не тема — null. */
private fun Route.topicOrder(): Pair<String, Int>? = when (this) {
    is Route.TheoryTopic -> "theory" to index

    is Route.ExperimentTopic -> "experiments" to number

    is Route.Lesson -> "lessons" to number

    Route.Home, Route.Theory, Route.Search, is Route.TheoryPart, Route.ExperimentTopics, Route.Lessons,
    is Route.LessonModule, is Route.CourseScreen,
    -> null
}
