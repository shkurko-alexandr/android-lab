package shkurko.lab.coroutines.core.lesson

/**
 * Правила экрана темы опытов: страница 0 — стартовый экран, опыт `i` — страница `i + 1`.
 * Что пройдено, куда ведёт кнопка стартового экрана, что показывать на таймлайне. Экран только рисует.
 */
class PracticeReader(private val lesson: Int, private val count: Int) {
    val lastPage: Int get() = count

    fun isRan(index: Int, ran: Set<String>): Boolean = ExperimentProgress.key(lesson, index) in ran

    fun ranCount(ran: Set<String>): Int = (0 until count).count { isRan(it, ran) }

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

    /**
     * Показывать ли на странице [page] записанный таймлайн. Он от последнего запуска [lastRun]:
     * на чужой странице он сбивал бы с толку. Исключение — опыт-продолжение ([continues]),
     * например «Позвонить (resume)»: он дописывает таймлайн предыдущего опыта.
     */
    fun showsTrace(page: Int, lastRun: Int?, continues: Boolean): Boolean = page > 0 && (page == lastRun || continues)

    private fun firstNotRun(ran: Set<String>): Int? = (0 until count).firstOrNull { !isRan(it, ran) }
}
