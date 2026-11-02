package shkurko.lab.coroutines.core.engine.model

/**
 * Страница экрана темы: стартовый экран, опыт [Experiment.index] (с нуля) или, в уроке, карточка теории
 * [Card.index] (с нуля). Где страница стоит в pager — знает [TopicPages].
 */
sealed interface TopicPage {
    data object Intro : TopicPage

    data class Experiment(val index: Int) : TopicPage

    data class Card(val index: Int) : TopicPage
}

/**
 * Страницы темы по порядку: стартовый экран, потом шаги — опыты, а в уроке опыты вперемешку с карточками.
 * Шаг — всё, кроме стартового экрана: полоса шагов, прогресс и «Продолжить» считают шаги, pager — страницы.
 */
class TopicPages(val steps: List<TopicPage>) {
    private val all: List<TopicPage> = listOf(TopicPage.Intro) + steps

    val size: Int get() = all.size

    val lastIndex: Int get() = all.lastIndex

    fun at(pagerIndex: Int): TopicPage = all[pagerIndex]

    /** Место страницы в pager; нет такой — стартовый экран. */
    fun indexOf(page: TopicPage): Int = all.indexOf(page).coerceAtLeast(0)

    /** Номер шага (с нуля) — место на полосе шагов; у стартового экрана — -1. */
    fun stepOf(page: TopicPage): Int = steps.indexOf(page)

    /** Ссылка с карточки ведёт на опыт [experiment]; нет такого — на стартовый экран. */
    fun link(experiment: Int?): TopicPage =
        experiment?.let { TopicPage.Experiment(it) }?.takeIf { it in steps } ?: TopicPage.Intro

    companion object {
        /** Тема опытов: стартовый экран и [count] опытов подряд. */
        fun of(count: Int): TopicPages = TopicPages(List(count) { TopicPage.Experiment(it) })
    }
}
