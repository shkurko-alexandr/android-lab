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
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.run.ExperimentControl
import shkurko.lab.kit.designsystem.component.FINISH_FLASH_MS
import shkurko.lab.kit.designsystem.component.PageTap
import shkurko.lab.kit.designsystem.component.pageTap

/** Состояние экрана темы — страница, вкладка, переход дальше; экран создаёт его через [rememberExperimentsScreenState]. */
@Composable
internal fun rememberExperimentsScreenState(
    topic: ExperimentTopic,
    experiments: List<Experiment>,
    control: ExperimentControl,
    initial: TopicPage,
    leave: () -> Unit,
): ExperimentsScreenState {
    val pager = rememberPagerState(initialPage = initial.pagerIndex) { experiments.size + 1 }
    val scope = rememberCoroutineScope()
    val tab = rememberSaveable { mutableStateOf(Tab.Code) }
    val currentLeave by rememberUpdatedState(leave)
    return remember(topic, pager) { ExperimentsScreenState(pager, experiments, control, scope, tab) { currentLeave() } }
}

/**
 * Листание темы и выбранная вкладка: по страницам, к первому непройденному опыту, к следующей теме. Вкладку пишет
 * только он: выбор пользователя, «новый опыт — на коде», «запустили — на таймлайн». Если пройдены все опыты, полоса
 * шагов перед уходом на миг зеленеет ([finishing]); если нет — уходим сразу ([leave]).
 */
@Stable
internal class ExperimentsScreenState(
    val pager: PagerState,
    private val experiments: List<Experiment>,
    private val control: ExperimentControl,
    private val scope: CoroutineScope,
    selectedTab: MutableState<Tab>,
    private val leave: () -> Unit,
) {
    var finishing by mutableStateOf(false)
        private set

    /** Вкладка, которую выбрали; на опыте без неё показывается [tabOn]. */
    var selected: Tab by selectedTab

    val page: TopicPage get() = TopicPage.at(pager.currentPage)

    val experiment: Experiment? get() = (page as? TopicPage.Experiment)?.let { experiments[it.index] }

    val isLast: Boolean get() = pager.currentPage == experiments.size

    /** Вкладка на странице опыта: выбранная, а если её у опыта нет (таймлайн) — лог. */
    fun tabOn(page: TopicPage.Experiment): Tab = experiments[page.index].shown(selected)

    /** Открылась страница: новый опыт — на коде (сначала прочитать, потом запустить); чужой опыт останавливается. */
    fun onPageShown() {
        if (!control.showsTrace(page)) selected = Tab.Code
        control.onPage(page)
    }

    /** Экран пересоздали (поворот) посреди опыта — следить за его концом заново, по кадрам нового экрана. */
    fun resumeWatch() = control.resume(scope) { withFrameMillis { } }

    /** Нажали кнопку опыта на [page]: шаг запускается, экран переключается туда, где виден результат. */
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
        selected = experiment.tabAfterRun
    }

    fun toPage(target: TopicPage) = move(target.pagerIndex)

    fun previous() = move(pager.currentPage - 1)

    fun next(progress: TopicProgress) = if (isLast) finish(progress) else move(pager.currentPage + 1)

    fun start(progress: TopicProgress) {
        scope.launch { pager.scrollToPage(progress.startPage.pagerIndex) }
    }

    /** Тап по странице — как в теории ([pageTap]); на последнем опыте — как кнопка «Следующая тема». */
    fun tap(x: Float, progress: TopicProgress) = when (pageTap(x, pager.currentPage, experiments.size)) {
        PageTap.Back -> previous()
        PageTap.Next -> move(pager.currentPage + 1)
        PageTap.Start -> start(progress)
        PageTap.Finish -> finish(progress)
        PageTap.None -> Unit
    }

    private fun finish(progress: TopicProgress) {
        when {
            !progress.allRan -> leave()

            finishing -> Unit

            else -> {
                finishing = true
                scope.launch {
                    delay(FINISH_FLASH_MS)
                    leave()
                }
            }
        }
    }

    private fun move(pagerIndex: Int) {
        if (pagerIndex in 0..experiments.size) scope.launch { pager.animateScrollToPage(pagerIndex) }
    }
}
