package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.runtime.Composable
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.StepLabel
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages

/**
 * Лента урока: карточки теории между опытами темы. [steps] — порядок шагов ([TopicPage.Experiment] и
 * [TopicPage.Card]), [cardIds] — коды карточек (по ним хранится «прочитано»), [cardLabels] — вид и название для списка
 * на стартовом экране и значка в шапке. Карточку, отзывы о ней, о стартовом экране и об опыте (с текстом вкладки «Код»),
 * финал курса за последней темой рисует приложение ([card], [cardFeedback], [introFeedback], [experimentFeedback],
 * [courseEnd]): движок опытов о теории и отзывах не знает.
 */
class LessonFeed(
    val steps: List<TopicPage>,
    val cardIds: List<String>,
    val cardLabels: List<StepLabel>,
    val card: @Composable (index: Int) -> Unit,
    val cardFeedback: @Composable (index: Int) -> Unit,
    val introFeedback: @Composable () -> Unit,
    val experimentFeedback: @Composable (experiment: Experiment, code: String) -> Unit,
    val courseEnd: @Composable (onDismiss: () -> Unit) -> Unit,
) {
    internal val pages: TopicPages get() = TopicPages(steps)
}
