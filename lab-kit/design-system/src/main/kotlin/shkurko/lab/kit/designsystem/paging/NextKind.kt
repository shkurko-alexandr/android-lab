package shkurko.lab.kit.designsystem.paging

/** Куда ведёт стрелка «вперёд»: › — на соседнюю страницу, » — уже из темы. */
enum class NextKind(val description: String) {
    NextPage("Далее"),
    NextTopic("Следующая тема"),
    TopicList("К темам"),
    ;

    companion object {
        fun of(last: Boolean, hasNextTopic: Boolean) = when {
            !last -> NextPage
            hasNextTopic -> NextTopic
            else -> TopicList
        }
    }
}
