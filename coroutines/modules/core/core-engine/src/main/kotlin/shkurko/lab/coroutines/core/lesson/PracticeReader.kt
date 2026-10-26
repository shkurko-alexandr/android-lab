package shkurko.lab.coroutines.core.lesson

/**
 * Правила экрана темы опытов: страница 0 — стартовый экран, опыт `i` — страница `i + 1`.
 * Что пройдено, куда ведут кнопки и тапы, что показывать на таймлайне. Экран только рисует.
 *
 * @param ids id опытов темы по порядку ([Scenario.id]).
 * @param withoutTimeline id опытов без вкладки «Таймлайн» ([Scenario.timeline]).
 */
class PracticeReader(
    private val lesson: Int,
    private val ids: List<String>,
    private val withoutTimeline: Set<String> = emptySet(),
) {
    private val count: Int get() = ids.size

    val lastPage: Int get() = count

    fun isRan(index: Int, ran: Set<String>): Boolean = ExperimentProgress.key(lesson, ids[index]) in ran

    /** Сколько опытов темы запускали — одно число для шапки темы, списка тем и главного экрана. */
    fun ranCount(ran: Set<String>): Int = ids.indices.count { isRan(it, ran) }

    /** «2 / 3 · 66 %» — в шапке темы и в списке тем, как в теории. */
    fun progressLabel(ran: Set<String>): String = label(ranCount(ran))

    /** Самое длинное значение [progressLabel] — счётчик держит под него место (`CounterText`). */
    val widestProgressLabel: String get() = label(count)

    private fun label(n: Int) = "$n / $count · ${if (count == 0) 0 else n * 100 / count} %"

    /** Запущены все — переход к следующей теме мигает зелёным; иначе переходим молча. */
    fun allRan(ran: Set<String>): Boolean = ranCount(ran) == count

    /** С какой страницы открыть тему: со стартового экрана или сразу с опыта [experiment] (ссылка с карточки). */
    fun initialPage(experiment: Int?): Int = experiment?.takeIf { it in 0 until count }?.let { it + 1 } ?: 0

    /** Кнопка стартового экрана: «Начать», «Продолжить: опыт N» или «Повторить» (всё запущено). */
    fun startLabel(ran: Set<String>): String = when (val next = firstNotRun(ran)) {
        null -> "Повторить"
        0 -> "Начать"
        else -> "Продолжить: опыт ${next + 1}"
    }

    /** Куда ведёт эта кнопка: первый незапущенный опыт, а если запущены все — первый. */
    fun startPage(ran: Set<String>): Int = (firstNotRun(ran) ?: 0) + 1

    /** Показывать ли на странице [page] записанный таймлайн: он от последнего запуска [lastRun], на чужой странице сбивал бы с толку. */
    fun showsTrace(page: Int, lastRun: Int?): Boolean = page > 0 && page == lastRun

    /** Вкладки опыта на странице [page]: у опыта без таймлайна — только код и лог. */
    fun tabs(page: Int): List<Tab> = if (hasTimeline(page)) Tab.entries else listOf(Tab.Code, Tab.Log)

    /** Куда переключиться после запуска: на таймлайн, а у опыта без него — на лог. */
    fun tabAfterRun(page: Int): Tab = if (hasTimeline(page)) Tab.Timeline else Tab.Log

    /** Выбранная вкладка [tab] на странице [page]; таймлайна у опыта нет — лог. */
    fun shownTab(tab: Tab, page: Int): Tab = if (tab in tabs(page)) tab else Tab.Log

    private fun hasTimeline(page: Int): Boolean = ids.getOrNull(page - 1) !in withoutTimeline

    /** Какое действие опыта кнопка предложит после действия [done]: следующее, после последнего — снова первое. */
    fun nextAction(done: Int, actions: Int): Int = (done + 1) % actions

    /**
     * Тап по странице, как в теории: левая треть ([x] — доля ширины) — назад, остальное — вперёд.
     * На стартовом экране левая треть ничего не делает, остальное — начать; на последнем опыте — как кнопка «Следующая тема».
     */
    fun tapAction(x: Float, page: Int): TapAction = when {
        x < BACK_ZONE -> if (page > 0) TapAction.Back else TapAction.None
        page == 0 -> TapAction.Start
        page == lastPage -> TapAction.Finish
        else -> TapAction.Next
    }

    private fun firstNotRun(ran: Set<String>): Int? = ids.indices.firstOrNull { !isRan(it, ran) }

    enum class TapAction { Back, Next, Start, Finish, None }

    /** Вкладки опыта: код, что он сделал на таймлайне, и лог. */
    enum class Tab { Code, Timeline, Log }

    private companion object {
        const val BACK_ZONE = 1f / 3
    }
}
