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
    ;

    /** Пройден, как только открыли. Опыт надо запустить, в «проверь себя» — посмотреть ответ. */
    val doneOnOpen: Boolean get() = this == Situation || this == Theory
}

/** Шаг в списке стартового экрана: вид и название. */
data class StepLabel(val kind: StepKind, val title: String)

/**
 * Страницы урока по порядку: стартовый экран, потом шаги — опыты вперемешку с карточками.
 * Шаг — всё, кроме стартового экрана: полоса шагов, прогресс и «Продолжить» считают шаги, pager — страницы.
 */
internal class TopicPages(val steps: List<TopicPage>) {
    private val all: List<TopicPage> = listOf(TopicPage.Intro) + steps

    val size: Int get() = all.size

    val lastIndex: Int get() = all.lastIndex

    fun at(pagerIndex: Int): TopicPage = all[pagerIndex]

    /** Место страницы в pager; нет такой — стартовый экран. */
    fun indexOf(page: TopicPage): Int = all.indexOf(page).coerceAtLeast(0)

    /** Номер шага (с нуля) — место на полосе шагов; у стартового экрана — -1. */
    fun stepOf(page: TopicPage): Int = steps.indexOf(page)

    /**
     * Номер страницы в углу: «тема.шаг» — сквозной по шагам, карточки и опыты считаются вместе («7.4»).
     */
    fun numberOf(topic: Int, page: TopicPage): String = "$topic.${stepOf(page) + 1}"

    /**
     * Открыть урок сразу на шаге [step] (с нуля): ссылка на шаг урока, «назад» со старта — на последний шаг
     * прошлого урока. Нет такого шага — стартовый экран.
     */
    fun link(step: Int?): TopicPage = step?.let(steps::getOrNull) ?: TopicPage.Intro
}
