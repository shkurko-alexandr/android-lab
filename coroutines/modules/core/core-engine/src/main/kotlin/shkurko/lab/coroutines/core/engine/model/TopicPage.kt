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
 * Вид шага: по нему значок в списке шагов и в шапке. [action] — что на шаге сделать, подпись в шапке урока.
 * Ситуация — карточка с вопросом урока, «проверь себя» — карточка с вопросом и ответом.
 */
enum class StepKind(val label: String, val action: String) {
    Situation("Ситуация", "Подумай"),
    Theory("Теория", "Изучи"),
    Experiment("Опыт", "Запусти"),
    Check("Проверь себя", "Ответь"),
}

/** Шаг в списке стартового экрана: вид и название. */
data class StepLabel(val kind: StepKind, val title: String)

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

    /**
     * Номер страницы в углу: «тема.шаг» — сквозной по шагам, в уроке карточки и опыты считаются вместе («7.4»),
     * в теме опытов шаг — это опыт.
     */
    fun numberOf(topic: Int, page: TopicPage): String = "$topic.${stepOf(page) + 1}"

    /**
     * Открыть тему сразу на шаге [step] (с нуля; в теме опытов это номер опыта): ссылка с карточки теории, «назад»
     * со старта — на последний шаг прошлой темы или урока. Нет такого шага — стартовый экран.
     */
    fun link(step: Int?): TopicPage = step?.let(steps::getOrNull) ?: TopicPage.Intro

    companion object {
        /** Тема опытов: стартовый экран и [count] опытов подряд. */
        fun of(count: Int): TopicPages = TopicPages(List(count) { TopicPage.Experiment(it) })
    }
}
