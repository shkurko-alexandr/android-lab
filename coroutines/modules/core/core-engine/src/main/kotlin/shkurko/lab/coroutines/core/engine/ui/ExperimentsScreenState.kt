package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.TopicPages
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.run.ExperimentControl
import shkurko.lab.kit.designsystem.component.FINISH_FLASH_MS
import shkurko.lab.kit.designsystem.component.PageMove
import shkurko.lab.kit.designsystem.component.TopicExits
import shkurko.lab.kit.designsystem.component.pageMove

/** Состояние экрана темы — страница, вкладка, переход дальше; экран создаёт его через [rememberExperimentsScreenState]. */
@Composable
internal fun rememberExperimentsScreenState(
    topic: ExperimentTopic,
    experiments: List<Experiment>,
    pages: TopicPages,
    control: ExperimentControl,
    initial: TopicPage,
    exits: TopicExits,
): ExperimentsScreenState {
    val pager = rememberPagerState(initialPage = pages.indexOf(initial)) { pages.size }
    val scope = rememberCoroutineScope()
    val tab = rememberSaveable { mutableStateOf(Tab.Code) }
    val currentExits by rememberUpdatedState(exits)
    return remember(topic, pager) {
        ExperimentsScreenState(pager, experiments, pages, control, scope, tab) { currentExits }
    }
}

/**
 * Листание темы и выбранная вкладка: жесты — на соседнюю страницу и через край в соседнюю тему ([gesture]), кнопки —
 * с оглядкой на прогресс (к первому непройденному опыту). Вкладку пишет только он: выбор пользователя, «новый опыт —
 * на коде», «запустили — на таймлайн». Если пройдены все опыты, полоса шагов перед уходом на миг зеленеет
 * ([finishing]); если нет — уходим сразу ([TopicExits.toNext]).
 */
@Stable
internal class ExperimentsScreenState(
    val pager: PagerState,
    private val experiments: List<Experiment>,
    private val pages: TopicPages,
    private val control: ExperimentControl,
    private val scope: CoroutineScope,
    selectedTab: MutableState<Tab>,
    private val exits: () -> TopicExits,
) {
    var finishing by mutableStateOf(false)
        private set

    /** Дошли до конца последней темы — открыт финал курса. */
    var courseEnd by mutableStateOf(false)

    /** Вкладка, которую выбрали; на опыте без неё показывается другая ([controls]). */
    var selected: Tab by selectedTab

    val page: TopicPage get() = pages.at(pager.currentPage)

    val isLast: Boolean get() = pager.currentPage == pages.lastIndex

    /** Вкладки и кнопка на странице опыта [page]. */
    fun controls(page: TopicPage.Experiment): ExperimentControls {
        val experiment = experiments[page.index]
        return ExperimentControls(
            tabs = experiment.tabs,
            tab = experiment.shown(selected),
            step = StepButtonState.of(control, page.index, experiment),
        )
    }

    /** Открылась страница: новый опыт — на коде (сначала прочитать, потом запустить); чужой опыт останавливается. */
    fun onPageShown() {
        if (!control.showsTrace(page)) selected = Tab.Code
        control.onPage(page)
    }

    /** Экран пересоздали (поворот) посреди опыта — следить за его концом заново, по кадрам нового экрана. */
    fun resumeWatch() = control.resume(scope) { withFrameMillis { } }

    /** Нажали кнопку опыта на [page]: шаг запускается; с кода экран переключается туда, где виден результат. */
    fun press(page: TopicPage.Experiment, markRan: (step: Int) -> Unit) {
        val experiment = experiments[page.index]
        control.press(
            page.index,
            experiment,
            scope,
            markRan,
            beforeRun = { repeat(2) { withFrameMillis { } } },
            poll = { withFrameMillis { } },
        )
        selected = experiment.tabAfterRun(from = selected)
    }

    fun toPage(target: TopicPage) = move(pages.indexOf(target))

    fun previous() = move(pager.currentPage - 1)

    fun next(progress: TopicProgress) = if (isLast) finish(progress) else move(pager.currentPage + 1)

    fun start(progress: TopicProgress) {
        scope.launch { pager.scrollToPage(pages.indexOf(pages.steps[progress.startStep])) }
    }

    /** Тап или свайп — как в теории ([pageMove]): на соседнюю страницу без оглядки на прогресс, с краёв — в соседнюю тему. */
    fun gesture(
        forward: Boolean,
        progress: TopicProgress,
    ) = when (pageMove(forward, pager.currentPage, pages.lastIndex)) {
        PageMove.PreviousPage -> previous()
        PageMove.NextPage -> move(pager.currentPage + 1)
        PageMove.PreviousTopic -> exits().toPrevious(atStart = exits().back)
        PageMove.NextTopic -> finish(progress)
    }

    private fun finish(progress: TopicProgress) {
        when {
            !progress.allRan -> exits().toNext { courseEnd = true }

            finishing -> Unit

            else -> {
                finishing = true
                scope.launch {
                    delay(FINISH_FLASH_MS)
                    exits().toNext { courseEnd = true }
                    // за последней темой экран остаётся (финал курса) — полоса снова показывает прогресс
                    finishing = false
                }
            }
        }
    }

    private fun move(pagerIndex: Int) {
        if (pagerIndex in 0..pages.lastIndex) scope.launch { pager.animateScrollToPage(pagerIndex) }
    }
}

/**
 * Чем управляют опытом на его странице: вкладки [tabs] (без таймлайна — только код и лог), открытая [tab] — выбранная,
 * а если её у опыта нет, то лог, — и кнопка шага [step].
 */
internal class ExperimentControls(val tabs: List<Tab>, val tab: Tab, val step: StepButtonState)
