package shkurko.lab.coroutines.core.engine.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.model.codeAsset
import shkurko.lab.coroutines.core.engine.progress.ExperimentKey
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.core.engine.run.ExperimentRunner
import shkurko.lab.coroutines.core.engine.run.ExperimentsViewModel
import shkurko.lab.coroutines.core.engine.trace.uiScope
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.isForwardTap
import shkurko.lab.kit.designsystem.component.rememberEdgeSwipe
import shkurko.lab.kit.designsystem.component.rememberTapHaptic
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Тема опытов: стартовый экран (о чём тема, какие опыты) и по странице на опыт ([TopicPage]).
 * Все опыты темы — страницы одного экрана с общим scope. Пока опыт идёт, кнопка ждёт его конца; уход со страницы
 * идущего опыта останавливает его, уход с экрана отменяет всё. Решения — в [ExperimentsScreenState], [TopicProgress]
 * и [shkurko.lab.coroutines.core.engine.run.ExperimentControl]; здесь — раскладка.
 *
 * @param initialExperiment с какого опыта открыть (ссылка с карточки теории); null — со стартового экрана.
 * @param onNextTopic к следующей теме — кнопка на последнем опыте; null — «К темам».
 * @param onPreviousTopic жест «назад» со стартового экрана — к последнему опыту прошлой темы; null — [onBack].
 * @param allTopics все темы опытов — для процента в финале (жест «вперёд» на последнем опыте последней темы).
 * @param onOpenTheory «Повторить теорию» в финале опытов; null — кнопки нет.
 * @param feedback кнопка отзыва об опыте в шапке (опыт, его номер в теме и текст вкладки «Код»); рисует её приложение.
 * @param onReset после сброса прогресса темы (приложение забывает отзывы на её опыты).
 */
@Composable
fun ExperimentsScreen(
    topic: ExperimentTopic,
    topicCount: Int,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialExperiment: Int? = null,
    onNextTopic: (() -> Unit)? = null,
    onPreviousTopic: (() -> Unit)? = null,
    allTopics: List<ExperimentTopic> = listOf(topic),
    onOpenTheory: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    feedback: (@Composable (experiment: Experiment, number: Int, code: String) -> Unit)? = null,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    onReset: () -> Unit = {},
) {
    val runner = rememberExperimentRunner(topic)
    val experiments = runner.experiments
    val control = runner.control
    val codes = rememberExperimentCodes(topic, experiments)
    val snapshot by runner.tracer.snapshot.collectAsStateWithLifecycle()
    val allProgress by progress.progress.collectAsStateWithLifecycle()
    val topicProgress = remember(allProgress) { TopicProgress(topic.number, experiments.map { it.id }, allProgress) }
    val initial = TopicPage.link(initialExperiment, experiments.size)
    val exits = TopicExits(onBack, onNextTopic, onPreviousTopic)
    val state = rememberExperimentsScreenState(topic, experiments, control, initial, exits)
    LaunchedEffect(control) { state.resumeWatch() }
    val page = state.page
    LaunchedEffect(page) { state.onPageShown() }
    var confirmReset by remember { mutableStateOf(false) }

    // В альбомной ориентации высоты мало: шапка в одну строку, полоса шагов спрятана (счётчик — в шапке),
    // вкладки и кнопки — одним рядом внизу; таймлайну остаётся почти вся высота
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LabScaffold(
        modifier = modifier,
        overline = if (landscape) null else ({ TopicPath(topic, page, onBack) { state.toPage(TopicPage.Intro) } }),
        titleContent = {
            // на стартовом экране — «Тема 5»: полное название рядом, в карточке, а в шапке оно обрезалось
            Text(state.experiment?.title ?: "Тема ${topic.number}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        onBack = onBack,
        actions = {
            when (page) {
                TopicPage.Intro -> IntroTopBarActions(onHome, nightPalette, onNightPalette, topicProgress.anyStarted) {
                    confirmReset = true
                }

                is TopicPage.Experiment -> ExperimentTopBarActions(
                    onHome,
                    counter = { if (landscape) ProgressCounter(topicProgress) },
                ) { feedback?.invoke(experiments[page.index], page.index + 1, codes.feedbackCode(page)) }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // где я в теме; на стартовом экране невидимо, но место держит — экран не скачет
            if (!landscape) StepsRow(page, experiments.size, topicProgress, state.finishing)
            ExperimentsPager(state.pager, { forward ->
                state.gesture(forward, topicProgress)
            }, Modifier.weight(1f)) { p ->
                when (p) {
                    TopicPage.Intro -> ExperimentTopicIntro(topic, topicCount, experiments, topicProgress)

                    is TopicPage.Experiment -> ExperimentPage(
                        experiments[p.index],
                        topic = topic.number,
                        number = p.index + 1,
                        code = codes.code(p),
                        tab = state.tabOn(p),
                        // таймлайн и лог — только на опыте, который их записал
                        trace = snapshot.takeIf { control.showsTrace(p) },
                        now = runner.tracer::now,
                    )
                }
            }
            when (page) {
                TopicPage.Intro -> IntroBottomBar(onBack, topicProgress.startLabel) { state.start(topicProgress) }

                is TopicPage.Experiment -> {
                    val experiment = experiments[page.index]
                    val logSize = if (control.showsTrace(page)) snapshot.log.size else 0
                    val tabs: @Composable (Modifier) -> Unit = { tabsModifier ->
                        ExperimentTabs(experiment.tabs, state.tabOn(page), logSize, {
                            state.selected = it
                        }, tabsModifier)
                    }
                    if (!landscape) tabs(Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen))
                    ExperimentBottomBar(
                        landscape = landscape,
                        tabs = tabs,
                        step = {
                            ExperimentStepButton(StepButtonState.of(control, page.index, experiment)) {
                                state.press(page) { step ->
                                    progress.markRan(
                                        ExperimentKey(topic.number, experiment.id),
                                        step,
                                        experiment.steps.size,
                                    )
                                }
                            }
                        },
                        onPrevious = state::previous,
                        onNext = { state.next(topicProgress) },
                        nextKind = NextKind.of(state.isLast, hasNextTopic = onNextTopic != null),
                    )
                }
            }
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
    if (state.courseEnd) {
        ExperimentsEndDialog(
            percent = allTopics.map { TopicProgress(it.number, it.experimentIds, allProgress) }.percent(),
            onOpenTheory = onOpenTheory,
            onOpenTopics = onBack,
            onDismiss = { state.courseEnd = false },
        )
    }
}

/**
 * Окружение темы из ViewModel: поворот пересоздаёт экран, а не тему — опыты и таймлайн живут дальше. Экран даёт
 * опытам свой scope — как lifecycleScope (SupervisorJob + Main.immediate, не кадры Compose: в фоне их нет), он
 * умирает с экраном, в том числе при повороте.
 */
@Composable
private fun rememberExperimentRunner(
    topic: ExperimentTopic,
    runners: ExperimentsViewModel = viewModel(),
): ExperimentRunner {
    val context = LocalContext.current
    val runner = remember(topic) { runners.runner(topic, context) }
    val activity = LocalActivity.current
    DisposableEffect(runner) {
        onDispose { if (activity?.isChangingConfigurations != true) runners.release(topic) }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(runner, lifecycle) {
        val screenScope = runner.tracer.uiScope()
        runner.screen.attach(screenScope, lifecycle)
        onDispose {
            runner.screen.detach()
            screenScope.cancel()
        }
    }
    return runner
}

/**
 * Код опытов для вкладки «Код» — готовые файлы `code/<тема>/<id>.kt` в assets: их вырезает из исходников урока
 * `:code-extractor` при сборке. Читаем не на main: тема открывается сразу, код появляется следом.
 */
@Composable
private fun rememberExperimentCodes(topic: ExperimentTopic, experiments: List<Experiment>): ExperimentCodes {
    val assets = LocalContext.current.assets
    val codes by produceState<List<String?>?>(null, topic) {
        @Suppress("InjectDispatcher") // чтение файлов из Composable: подменять диспетчер здесь некому
        value = withContext(Dispatchers.IO) {
            experiments.map { experiment ->
                runCatching { assets.open(topic.codeAsset(experiment)).reader().use { it.readText() } }
                    .getOrNull()
            }
        }
    }
    return ExperimentCodes(codes)
}

/** Код опытов для вкладки «Код»; null — файлы ещё читаются. */
@JvmInline
private value class ExperimentCodes(private val codes: List<String?>?) {
    /** Пока файлы читаются — пустой код, а не «Код опыта не найден». */
    fun code(page: TopicPage.Experiment): String? = if (codes == null) "" else codes.getOrNull(page.index)

    fun feedbackCode(page: TopicPage.Experiment): String = codes?.getOrNull(page.index).orEmpty()
}

/**
 * Страницы темы. Листание как в теории — [onGesture] (`forward` — вперёд): тап по левой трети — назад, по остальному —
 * вперёд; свайп — так же, за край темы — в соседнюю ([rememberEdgeSwipe]). Код вбок не прокручивается — свайпу не мешает.
 * Кнопки и переключатель на таймлайне забирают тап себе.
 */
@Composable
private fun ExperimentsPager(
    pager: PagerState,
    onGesture: (forward: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    page: @Composable (TopicPage) -> Unit,
) {
    // жест создаётся один раз — через rememberUpdatedState он вызывает свежий обработчик
    val gesture by rememberUpdatedState(onGesture)
    val haptic = rememberTapHaptic()
    val edgeSwipe = rememberEdgeSwipe { forward -> gesture(forward) }
    HorizontalPager(
        state = pager,
        contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.m),
        // не меньше бокового отступа: иначе край соседнего опыта выглядывает справа
        pageSpacing = LabTheme.spacing.screen,
        modifier = modifier.nestedScroll(edgeSwipe).pointerInput(pager) {
            detectTapGestures { offset ->
                haptic()
                gesture(isForwardTap(offset.x / size.width))
            }
        },
    ) { page(TopicPage.at(it)) }
}
