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
 * между темами одного вида (теория ↔ теория, урок ↔ урок).
 */
internal fun topicSlide(from: Route?, to: Route?): Int? {
    val a = from?.topicOrder() ?: return null
    val b = to?.topicOrder() ?: return null
    return when {
        from::class != to::class || a == b -> null
        b > a -> 1
        else -> -1
    }
}

/** Место темы по порядку среди тем своего вида; не тема — null. */
private fun Route.topicOrder(): Int? = when (this) {
    is Route.TheoryTopic -> index

    is Route.Lesson -> number

    Route.Home, Route.Theory, Route.Search, Route.Guide, is Route.TheoryPart, Route.Lessons,
    is Route.LessonModule, is Route.CourseScreen,
    -> null
}
