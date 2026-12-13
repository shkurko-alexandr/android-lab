package shkurko.lab.kit.theory

/** Куда ведёт «Продолжить» на главном: тема и номер карточки в ней; null — тема не начата, открыть её старт. */
data class ResumePlace(val topic: TheoryTopic, val card: Int?)

/**
 * Где продолжить теорию: в теме, которую открывали последней, а если она пройдена — в следующей непройденной.
 * Последняя тема не запомнена (читали на старой версии) — самая дальняя из начатых.
 * null — теория не начата или пройдена вся: продолжать нечего.
 */
fun Theory.resumePlace(
    readIds: Set<String>,
    lastTopicId: String?,
    lastCardId: (TheoryTopic) -> String?,
): ResumePlace? {
    val last = topics.firstOrNull { it.id == lastTopicId }
        ?: topics.lastOrNull { it.readCount(readIds) > 0 }
        ?: return null
    val topic = (if (last.isDone(readIds)) nextUnreadTopic(last, readIds) else last) ?: return null
    val started = topic.readCount(readIds) > 0 || lastCardId(topic) != null
    return ResumePlace(topic, if (started) TheoryTopicReader(topic).startPage(readIds, lastCardId(topic)) - 1 else null)
}
