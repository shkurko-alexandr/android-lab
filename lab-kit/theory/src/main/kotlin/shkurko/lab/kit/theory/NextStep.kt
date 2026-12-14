package shkurko.lab.kit.theory

/** Куда ведёт кнопка под списком тем раздела. */
internal sealed interface NextStep {
    data class OpenTopic(val topic: TheoryTopic) : NextStep

    data class OpenPart(val part: TheoryPart) : NextStep
}

/** Первая непройденная тема раздела; раздел пройден — следующий непройденный раздел; пройдено всё — null. */
internal fun Theory.continueFrom(part: TheoryPart, readIds: Set<String>): NextStep? =
    part.firstUnreadTopic(readIds)?.let(NextStep::OpenTopic)
        ?: nextUnreadPart(part, readIds)?.let(NextStep::OpenPart)

/** Что после последней карточки темы. */
internal sealed interface AfterTopic {
    data class OpenNext(val topic: TheoryTopic) : AfterTopic

    /** Диалог «Вся теория пройдена» или «Это конец теории». */
    data object Finale : AfterTopic

    data object TopicList : AfterTopic
}

/** За последней темой жест открывает финал курса, а кнопка «К темам» — список тем. */
internal fun Theory.afterTopic(topic: TheoryTopic, byGesture: Boolean): AfterTopic {
    val next = nextTopic(topic)
    return when {
        next != null -> AfterTopic.OpenNext(next)
        byGesture -> AfterTopic.Finale
        else -> AfterTopic.TopicList
    }
}
