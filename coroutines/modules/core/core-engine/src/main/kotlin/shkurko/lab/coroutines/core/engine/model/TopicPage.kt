package shkurko.lab.coroutines.core.engine.model

/**
 * Страница экрана темы: стартовый экран или опыт [Experiment.index] (с нуля). У pager страницы нумеруются подряд —
 * [pagerIndex] и [at] переводят туда и обратно, а остальной код не считает `page - 1`.
 */
sealed interface TopicPage {
    val pagerIndex: Int

    data object Intro : TopicPage {
        override val pagerIndex = 0
    }

    data class Experiment(val index: Int) : TopicPage {
        override val pagerIndex get() = index + 1
    }

    companion object {
        fun at(pagerIndex: Int): TopicPage = if (pagerIndex == 0) Intro else Experiment(pagerIndex - 1)

        /** Ссылка с карточки ведёт на опыт [experiment]; нет такого — на стартовый экран. */
        fun link(experiment: Int?, count: Int): TopicPage =
            experiment?.takeIf { it in 0 until count }?.let(::Experiment) ?: Intro
    }
}
