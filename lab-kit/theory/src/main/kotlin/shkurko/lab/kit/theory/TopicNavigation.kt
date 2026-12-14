package shkurko.lab.kit.theory

import androidx.compose.runtime.Immutable

/**
 * Куда уходят с экрана темы.
 * [onOpenPart] — к темам раздела: обычно то же, что [onBack], но из поиска «назад» ведёт к выдаче.
 * [onOpenNext] и [onOpenPrevious] — в соседние темы: вперёд с последней карточки и назад со стартового экрана.
 * [onOpenLesson] — по ссылке с карточки, параметр — номер урока.
 */
@Immutable
class TopicNavigation(
    val onBack: () -> Unit,
    val onOpenPart: () -> Unit,
    val onOpenNext: (TheoryTopic) -> Unit,
    val onOpenPrevious: (TheoryTopic) -> Unit,
    val onOpenLesson: (number: Int) -> Unit,
)
