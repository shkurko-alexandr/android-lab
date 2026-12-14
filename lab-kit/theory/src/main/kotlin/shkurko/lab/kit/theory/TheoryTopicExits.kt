package shkurko.lab.kit.theory

import androidx.compose.runtime.Immutable

/**
 * Куда уходят из темы; у уроков то же — `TopicExits`.
 * [list] — к темам раздела, не всегда «назад» ([back]): тему могли открыть из поиска.
 * [nextTopic] и [previousTopic] — в соседние темы: вперёд с последней карточки и назад со стартового экрана.
 * [lesson] — по ссылке с карточки, параметр — номер урока.
 */
@Immutable
class TheoryTopicExits(
    val back: () -> Unit,
    val list: () -> Unit,
    val nextTopic: (TheoryTopic) -> Unit,
    val previousTopic: (TheoryTopic) -> Unit,
    val lesson: (number: Int) -> Unit,
)
