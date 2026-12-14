package shkurko.lab.kit.theory

/**
 * Листание темы → прогресс: открытые карточки засчитываются, место и последняя тема запоминаются.
 * Что именно засчитать, решает [TheoryTopicReader]; здесь — запись в [ReadProgress]. Чтение начинается с [startPage].
 */
internal class ReadingTracker(
    private val reader: TheoryTopicReader,
    private val progress: ReadProgress,
    startPage: Int,
) {
    private var previous = startPage

    fun opened(page: Int) {
        val topic = reader.topic
        reader.cardsToMark(previous, page).forEach(progress::markRead)
        progress.setLastTopic(topic)
        if (page > 0) {
            val place = reader.placeAfter(progress.lastCard(topic), page)
            progress.setLastCard(topic, topic.cards.first { it.id == place })
        }
        previous = page
    }
}
