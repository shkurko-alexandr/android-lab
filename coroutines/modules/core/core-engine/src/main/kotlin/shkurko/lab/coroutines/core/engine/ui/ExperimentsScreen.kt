package shkurko.lab.coroutines.core.engine.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.code.ExperimentCode
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader.Tab
import shkurko.lab.coroutines.core.engine.run.ExperimentRunner
import shkurko.lab.coroutines.core.engine.run.ExperimentsViewModel
import shkurko.lab.coroutines.core.engine.run.crashHandler
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.kit.designsystem.component.FINISH_FLASH_MS
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.PageTap
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Тема опытов: страница 0 — стартовый экран (о чём тема, какие опыты), опыт `i` — страница `i + 1`.
 * Все опыты темы — страницы одного экрана с общим scope. Пока опыт идёт, кнопка ждёт его конца; уход со страницы
 * идущего опыта останавливает его, уход с экрана отменяет всё.
 * Правила (что пройдено, куда ведут кнопки, чей таймлайн показывать) — в [ExperimentTopicReader].
 *
 * @param initialExperiment с какого опыта открыть (ссылка с карточки теории); null — со стартового экрана.
 * @param nextTopic следующая тема — кнопка на последнем опыте; null — «К темам».
 * @param feedback кнопка отзыва об опыте в шапке (опыт и текст его вкладки «Код»); рисует её приложение.
 * @param onReset после сброса прогресса темы (приложение забывает отзывы на её опыты).
 */
@Composable
fun ExperimentsScreen(
    topic: ExperimentTopic,
    topicCount: Int,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    initialExperiment: Int? = null,
    nextTopic: ExperimentTopic? = null,
    onOpenTopic: (ExperimentTopic) -> Unit = {},
    onHome: (() -> Unit)? = null,
    feedback: (@Composable (experiment: Experiment, code: String) -> Unit)? = null,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    onReset: () -> Unit = {},
) {
    val runner = rememberExperimentRunner(topic)
    val experiments = runner.experiments
    val codes = rememberExperimentCodes(topic, experiments)
    val snapshot by runner.tracer.snapshot.collectAsStateWithLifecycle()
    val ran by progress.ran.collectAsStateWithLifecycle()
    val reader = runner.reader
    val control = runner.control
    val pager = rememberPagerState(initialPage = reader.initialPage(initialExperiment)) { reader.lastPage + 1 }
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(Tab.Code) }
    // экран пересоздали (поворот) посреди опыта — следить за его концом заново, по кадрам нового экрана
    LaunchedEffect(control) { control.resume(scope) { withFrameMillis { } } }
    var confirmReset by remember { mutableStateOf(false) }

    val page = pager.currentPage
    val intro = page == 0
    val experiment = experiments.getOrNull(page - 1)
    val showsTrace = reader.showsTrace(page, control.lastRun)
    val shownTab = reader.shownTab(tab, page)
    val step = control.step(page)
    // новый опыт открывается на коде: сначала прочитать, потом запустить
    LaunchedEffect(page) {
        if (!showsTrace) tab = Tab.Code
        control.onPage(page)
    }
    val leave by rememberUpdatedState { if (nextTopic != null) onOpenTopic(nextTopic) else onBack() }
    val nav = remember(topic) { ExperimentsNavigation(pager, reader, scope) { leave() } }
    val toPage = nav::toPage
    // жест создаётся один раз на тему — через rememberUpdatedState он видит свежий прогресс
    val onTap by rememberUpdatedState { tap: PageTap -> nav.tap(tap, ran) }

    // В альбомной ориентации высоты мало: шапка в одну строку, полоса шагов спрятана (счётчик — в шапке),
    // вкладки и кнопки — одним рядом внизу; таймлайну остаётся почти вся высота
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LabScaffold(
        overline = if (landscape) null else ({ TopicPath(topic, intro, onBack) { toPage(0) } }),
        titleContent = {
            // на стартовом экране — «Тема 5»: полное название рядом, в карточке, а в шапке оно обрезалось
            Text(experiment?.title ?: "Тема ${topic.number}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        onBack = onBack,
        actions = {
            if (experiment == null) {
                IntroTopBarActions(onHome, nightPalette, onNightPalette, resetEnabled = reader.anyStarted(ran)) {
                    confirmReset = true
                }
            } else {
                ExperimentTopBarActions(onHome, counter = { if (landscape) ProgressCounter(reader, ran) }) {
                    feedback?.invoke(experiment, codes.feedbackCode(page - 1))
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // где я в теме; на стартовом экране невидимо, но место держит — экран не скачет
            if (!landscape) StepsRow(page, reader, ran, nav.finishing, visible = !intro)
            ExperimentsPager(pager, Modifier.weight(1f), onTap = { x ->
                onTap(reader.tapAction(x, pager.currentPage))
            }) { p ->
                // таймлайн и лог — только на опыте, который их записал
                val trace = snapshot.takeIf { p == page && showsTrace }
                PageContent(p, topic, topicCount, reader, ran, codes, reader.shownTab(tab, p), runner, trace)
            }

            val logSize = if (showsTrace) snapshot.log.size else 0
            val tabs: @Composable (Modifier) -> Unit = { modifier ->
                ExperimentTabs(reader.tabs(page), shownTab, logSize, { tab = it }, modifier)
            }
            if (!intro && !landscape) tabs(Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen))
            val last = page == reader.lastPage
            BottomBar(
                intro = intro,
                landscape = landscape,
                onBack = onBack,
                start = { StartButton(reader.startLabel(ran)) { nav.start(ran) } },
                tabs = tabs,
                step = {
                    ExperimentStepButton(experiment, page, control, reader) {
                        tab = control.press(
                            page,
                            experiments[page - 1],
                            scope,
                            markRan = { id, run, steps -> progress.markRan(topic.number, id, run, steps) },
                            beforeRun = { repeat(2) { withFrameMillis { } } },
                            poll = { withFrameMillis { } },
                        )
                    }
                },
                onPrevious = { toPage(page - 1) },
                onNext = { if (last) nav.finish(ran) else toPage(page + 1) },
                nextKind = NextKind.of(last, hasNextTopic = nextTopic != null),
            )
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = "Сбросить прогресс темы?",
            text = "Опыты темы \"${topic.title}\" снова станут непройденными, а прошлые оценки — забытыми.",
            onReset = {
                progress.reset(topic.number)
                onReset()
                control.reset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

/**
 * Окружение темы из ViewModel: поворот пересоздаёт экран, а не тему — опыты и таймлайн живут дальше. Экран даёт
 * опытам свой scope — как lifecycleScope (SupervisorJob + Main.immediate, не кадры Compose: в фоне их нет), он
 * умирает с экраном, в том числе при повороте.
 */
@Composable
private fun rememberExperimentRunner(topic: ExperimentTopic): ExperimentRunner {
    val context = LocalContext.current
    val runners: ExperimentsViewModel = viewModel()
    val runner = remember(topic) { runners.runner(topic, context) }
    val activity = LocalActivity.current
    DisposableEffect(runner) {
        onDispose { if (activity?.isChangingConfigurations != true) runners.release(topic) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(runner, lifecycle) {
        val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + runner.tracer.crashHandler())
        runner.screen.attach(screenScope, lifecycle)
        onDispose {
            runner.screen.detach()
            screenScope.cancel()
        }
    }
    return runner
}

/** Исходники опытов читаем и разбираем не на main: тема открывается сразу, код появляется следом. */
@Composable
private fun rememberExperimentCodes(topic: ExperimentTopic, experiments: List<Experiment>): ExperimentCodes {
    val context = LocalContext.current
    val codes by produceState<List<String?>?>(null, topic) {
        value = withContext(Dispatchers.Default) {
            fun asset(path: String) = runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }
                .getOrDefault("")
            ExperimentCode.forTopic(experiments, asset(topic.experimentsAsset), asset(topic.studiedAsset))
        }
    }
    return ExperimentCodes(codes)
}

/** Код опытов для вкладки «Код»; null — исходники ещё разбираются. */
@JvmInline
private value class ExperimentCodes(private val codes: List<String?>?) {
    /** Пока исходники разбираются — пустой код, а не «Код опыта не найден». */
    fun code(index: Int): String? = if (codes == null) "" else codes.getOrNull(index)

    fun feedbackCode(index: Int): String = codes?.getOrNull(index).orEmpty()
}

/**
 * Листание темы: по страницам, к первому непройденному опыту, к следующей теме. Если пройдены все опыты, полоса
 * шагов перед уходом на миг зеленеет ([finishing]); если нет — уходим сразу ([leave]).
 */
private class ExperimentsNavigation(
    private val pager: PagerState,
    private val reader: ExperimentTopicReader,
    private val scope: CoroutineScope,
    private val leave: () -> Unit,
) {
    var finishing by mutableStateOf(false)
        private set

    fun toPage(target: Int) {
        if (target in 0..reader.lastPage) scope.launch { pager.animateScrollToPage(target) }
    }

    fun start(ran: Set<String>) {
        scope.launch { pager.scrollToPage(reader.startPage(ran)) }
    }

    fun finish(ran: Set<String>) {
        when {
            !reader.allRan(ran) -> leave()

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

    fun tap(tap: PageTap, ran: Set<String>) {
        val page = pager.currentPage
        when (tap) {
            PageTap.Back -> toPage(page - 1)
            PageTap.Next -> toPage(page + 1)
            PageTap.Start -> start(ran)
            PageTap.Finish -> finish(ran)
            PageTap.None -> Unit
        }
    }
}

/**
 * Страницы темы. Листание как в теории: свайп выключен (он спорил бы с прокруткой кода вбок), тап — [onTap] с долей
 * ширины: левая треть — назад, остальное — вперёд. Кнопки и переключатель на таймлайне забирают тап себе.
 */
@Composable
private fun ExperimentsPager(
    pager: PagerState,
    modifier: Modifier,
    onTap: (Float) -> Unit,
    page: @Composable (Int) -> Unit,
) {
    // жест создаётся один раз — через rememberUpdatedState он вызывает свежий обработчик
    val tap by rememberUpdatedState(onTap)
    HorizontalPager(
        state = pager,
        userScrollEnabled = false,
        contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.m),
        // не меньше бокового отступа: иначе край соседнего опыта выглядывает справа
        pageSpacing = LabTheme.spacing.screen,
        modifier = modifier.pointerInput(pager) { detectTapGestures { tap(it.x / size.width) } },
    ) { page(it) }
}

/** Страница темы [page]: стартовый экран или опыт; [trace] — его запись, если опыт запускали на этой странице. */
@Composable
private fun PageContent(
    page: Int,
    topic: ExperimentTopic,
    topicCount: Int,
    reader: ExperimentTopicReader,
    ran: Set<String>,
    codes: ExperimentCodes,
    tab: Tab,
    runner: ExperimentRunner,
    trace: TraceSnapshot?,
) {
    val experiments = runner.experiments
    if (page == 0) {
        ExperimentTopicIntro(topic, topicCount, experiments, { reader.isRan(it, ran) })
        return
    }
    ExperimentPage(
        topic = topic.number,
        number = page,
        experiment = experiments[page - 1],
        code = codes.code(page - 1),
        tab = tab,
        tracer = runner.tracer,
        snapshot = trace ?: TraceSnapshot(),
        started = trace != null,
    )
}
