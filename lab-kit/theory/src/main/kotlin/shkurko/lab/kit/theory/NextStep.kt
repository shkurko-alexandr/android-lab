package shkurko.lab.kit.theory

import shkurko.lab.kit.designsystem.component.TopicExits

/** Куда ведёт кнопка под списком тем раздела. */
internal sealed interface NextStep {
    data class OpenTopic(val topic: TheoryTopic) : NextStep

    data class OpenPart(val part: TheoryPart) : NextStep
}

/** Первая непройденная тема раздела; раздел пройден — следующий непройденный раздел; пройдено всё — null. */
internal fun Theory.continueFrom(part: TheoryPart, readIds: Set<String>): NextStep? =
    part.firstUnreadTopic(readIds)?.let(NextStep::OpenTopic)
        ?: nextUnreadPart(part, readIds)?.let(NextStep::OpenPart)

/** Дальше с последней карточки. За последней темой жест открывает финал курса, а кнопка «К темам» — список тем. */
internal fun TopicExits.afterLastCard(
    byGesture: Boolean,
    finale: () -> Unit,
) = toNext(atEnd = if (byGesture) finale else back)
