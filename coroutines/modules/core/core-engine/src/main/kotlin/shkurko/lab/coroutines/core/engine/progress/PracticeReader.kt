package shkurko.lab.coroutines.core.engine.progress

import shkurko.lab.coroutines.core.engine.model.Scenario
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.kit.designsystem.component.PageTap
import shkurko.lab.kit.designsystem.component.pageTap

/**
 * Правила экрана темы опытов: страница 0 — стартовый экран, опыт `i` — страница `i + 1`.
 * Что пройдено, куда ведут кнопки и тапы, что показывать на таймлайне. Экран только рисует.
 *
 * @param ids id опытов темы по порядку ([Scenario.id]).
 * @param withoutTimeline id опытов без вкладки «Таймлайн» ([Scenario.timeline] = null).
 */
class PracticeReader(
    private val lesson: Int,
    private val ids: List<String>,
    private val withoutTimeline: Set<String> = emptySet(),
) {
    private val count: Int get() = ids.size

    val lastPage: Int get() = count

    fun isRan(index: Int, ran: Set<String>): Boolean = ExperimentProgress.key(lesson, ids[index]) in ran

    /** Часть действий опыта сделана, но не все — на полосе шагов наполовину зелёный. */
    fun isStarted(index: Int, ran: Set<String>): Boolean =
        !isRan(index, ran) && ran.any { it.startsWith(ExperimentProgress.key(lesson, ids[index]) + "#") }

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

    /** В теме есть запущенный или начатый опыт — сбрасывать есть что. */
    fun anyStarted(ran: Set<String>): Boolean = ids.indices.any { isRan(it, ran) || isStarted(it, ran) }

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
     * Можно ли нажать кнопку действия: пока опыт идёт — нет (учимся, а не протыкиваем бегом). Кроме второго шага
     * хронологии: «Позвонить» или «Отменить всё» и нужны, пока первый шаг ещё идёт.
     */
    fun actionEnabled(running: Boolean, next: Int, mode: TimelineMode): Boolean =
        !running || (mode == TimelineMode.CHRONOLOGY && next > 0)

    /** Вид кнопки: смена вида — знак, что это другой шаг; отмена — красная. */
    fun actionStyle(action: Int, cancels: Boolean): ActionStyle = when {
        cancels -> ActionStyle.Cancel
        action > 0 -> ActionStyle.Alternative
        else -> ActionStyle.Primary
    }

    /** Кнопка запуска на странице [page] предлагает действие [action] из [actions] — что из этого следует. */
    fun run(page: Int, action: Int, actions: Int): Run =
        Run(id = ids[page - 1], action = action, next = nextAction(action, actions), tab = tabAfterRun(page))

    /**
     * Запуск опыта: [id] — отметить запущенным, [action] — какое действие выполнить,
     * [next] — что кнопка предложит потом, [tab] — где смотреть результат.
     */
    data class Run(val id: String, val action: Int, val next: Int, val tab: Tab)

    /** Тап по странице, как в теории ([pageTap]); на последнем опыте — как кнопка «Следующая тема». */
    fun tapAction(x: Float, page: Int): PageTap = pageTap(x, page, lastPage)

    private fun firstNotRun(ran: Set<String>): Int? = ids.indices.firstOrNull { !isRan(it, ran) }

    /** Вид кнопки действия: первый шаг, второй шаг, отмена. */
    enum class ActionStyle { Primary, Alternative, Cancel }

    /** Вкладки опыта: код, что он сделал на таймлайне, и лог. */
    enum class Tab { Code, Timeline, Log }
}
