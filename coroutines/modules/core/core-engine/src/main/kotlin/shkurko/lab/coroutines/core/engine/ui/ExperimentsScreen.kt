package shkurko.lab.coroutines.core.engine.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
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
import shkurko.lab.coroutines.core.engine.model.TopicPages
import shkurko.lab.coroutines.core.engine.model.codeAsset
import shkurko.lab.coroutines.core.engine.progress.ExperimentKey
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.core.engine.progress.stepIds
import shkurko.lab.coroutines.core.engine.run.ExperimentRunner
import shkurko.lab.coroutines.core.engine.run.ExperimentsViewModel
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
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
 * @param initialStep с какого шага открыть (с нуля: ссылка с карточки теории, «назад» из следующей темы); null —
 *   со стартового экрана.
 * @param onNextTopic к следующей теме — кнопка на последнем опыте; null — «К темам».
 * @param onPreviousTopic жест «назад» со стартового экрана — к последнему шагу прошлой темы; null — [onBack].
 * @param allTopics все темы опытов — для процента в финале (жест «вперёд» на последнем опыте последней темы).
 * @param onOpenTheory «Повторить теорию» в финале опытов; null — кнопки нет.
 * @param feedback кнопка отзыва об опыте в нижней панели (опыт, его номер в теме и текст вкладки «Код»); рисует её приложение.
 * @param onReset после сброса прогресса темы (приложение забывает отзывы на её опыты).
 * @param kind подписи раздела: «Опыты» или «Уроки».
 * @param feed лента урока — карточки теории между опытами; null — только опыты.
 * @param onPageShow открылась страница — урок по нему замеряет время на шагах.
 * @param courseEnd свой финал раздела за последней темой (уроки) — и жестом, и кнопкой; null — финал опытов.
 */
@Composable
fun ExperimentsScreen(
    topic: ExperimentTopic,
    topicCount: Int,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialStep: Int? = null,
    onNextTopic: (() -> Unit)? = null,
    onPreviousTopic: (() -> Unit)? = null,
    allTopics: List<ExperimentTopic> = listOf(topic),
    onOpenTheory: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    feedback: (@Composable (experiment: Experiment, number: Int, code: String) -> Unit)? = null,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    onReset: () -> Unit = {},
    kind: TopicKind = TopicKind.Experiments,
    feed: LessonFeed? = null,
    onPageShow: (TopicPage) -> Unit = {},
    courseEnd: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val runner = rememberExperimentRunner(topic)
    val experiments = runner.experiments
    val control = runner.control
    val codes = rememberExperimentCodes(topic, experiments)
    val snapshot by runner.tracer.snapshot.collectAsStateWithLifecycle()
    val allProgress by progress.progress.collectAsStateWithLifecycle()
    val pages = remember(feed, experiments) { feed?.pages ?: TopicPages.of(experiments.size) }
    val stepIds = remember(pages) { stepIds(pages.steps, experiments.map { it.id }, feed?.cardIds.orEmpty()) }
    val topicProgress = remember(allProgress, stepIds) { TopicProgress(topic.number, stepIds, allProgress, kind.step) }
    val exits = TopicExits.of(onBack, onNextTopic, onPreviousTopic, kind, hasOwnEnd = courseEnd != null)
    val state = rememberExperimentsScreenState(topic, experiments, pages, control, pages.link(initialStep), exits)
    LaunchedEffect(control) { state.resumeWatch() }
    val page = state.page
    val pageShown by rememberUpdatedState(onPageShow)
    LaunchedEffect(page) {
        state.onPageShown()
        pageShown(page)
        // карточка прочитана, как только её открыли — как в теории
        if (page is TopicPage.Card) progress.markRan(ExperimentKey(topic.number, stepIds[pages.stepOf(page)]))
    }
    var confirmReset by remember { mutableStateOf(false) }

    // В альбомной ориентации высоты мало: шапка в одну строку, полоса шагов спрятана (счётчик — в шапке),
    // вкладки и кнопки — одним рядом внизу; таймлайну остаётся почти вся высота
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LabScaffold(
        modifier = modifier,
        overline = if (landscape) {
            null
        } else {
            { TopicPath(topic, kind, page, onBack) { state.toPage(TopicPage.Intro) } }
        },
        titleContent = {
            val step = stepKind(page, experiments, feed)
            StepTitle(pageTitle(page, kind, topic, pages, step), step)
        },
        onBack = onBack,
        actions = {
            when (page) {
                TopicPage.Intro -> IntroTopBarActions(onHome, nightPalette, onNightPalette, topicProgress.anyStarted) {
                    confirmReset = true
                }

                is TopicPage.Experiment, is TopicPage.Card -> ExperimentTopBarActions(onHome) {
                    if (landscape) ProgressCounter(topicProgress)
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // где я в теме; на стартовом экране невидимо, но место держит — экран не скачет
            if (!landscape) StepsRow(pages.stepOf(page), pages.steps.size, topicProgress, state.finishing)
            ExperimentsPager(state.pager, { forward ->
                state.gesture(forward, topicProgress)
            }, Modifier.weight(1f)) { pagerIndex ->
                TopicPageContent(pages.at(pagerIndex), feed, { pages.numberOf(topic.number, it) }, intro = {
                    ExperimentTopicIntro(
                        topic,
                        kind,
                        topicCount,
                        pages.steps.map { stepLabel(it, experiments, feed) },
                        topicProgress,
                    )
                }) { p ->
                    ExperimentWithTabs(
                        experiments[p.index],
                        pages.numberOf(topic.number, p),
                        p,
                        code = codes.code(p),
                        state = state,
                        // таймлайн и лог — только на опыте, который их записал
                        trace = snapshot.takeIf { control.showsTrace(p) },
                        now = runner.tracer::now,
                        landscape = landscape,
                    )
                }
            }
            val nextKind = NextKind.of(state.isLast, hasNextTopic = onNextTopic != null)
            when (page) {
                TopicPage.Intro -> IntroBottomBar(onBack, kind.toList, topicProgress.startLabel, feed?.introFeedback) {
                    state.start(topicProgress)
                }

                is TopicPage.Card -> CardPageBar(state, landscape, { state.next(topicProgress) }, nextKind) {
                    feed?.cardFeedback?.invoke(page.index)
                }

                is TopicPage.Experiment -> {
                    val experiment = experiments[page.index]
                    ExperimentPageBar(
                        page = page,
                        experiment = experiment,
                        state = state,
                        control = control,
                        logSize = if (control.showsTrace(page)) snapshot.log.size else 0,
                        landscape = landscape,
                        onMarkStep = { step ->
                            progress.markRan(ExperimentKey(topic.number, experiment.id), step, experiment.steps.size)
                        },
                        onNext = { state.next(topicProgress) },
                        nextKind = nextKind,
                    ) { feedback?.invoke(experiment, page.index + 1, codes.feedbackCode(page)) }
                }
            }
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = "Сбросить прогресс темы?",
            text = kind.resetText(topic.title),
            onReset = {
                progress.reset(topic.number)
                onReset()
                control.reset()
            },
            onDismiss = { confirmReset = false },
        )
    }
    if (state.courseEnd) {
        val dismiss = { state.courseEnd = false }
        courseEnd?.invoke(dismiss) ?: ExperimentsEndDialog(
            percent = allTopics.map { TopicProgress(it.number, it.experimentIds, allProgress) }.percent(),
            onOpenTheory = onOpenTheory,
            onOpenTopics = onBack,
            onDismiss = dismiss,
        )
    }
}

/** Содержимое страницы pager: стартовый экран ([intro]), карточка урока (рисует [feed]) или опыт ([experiment]). */
@Composable
private fun TopicPageContent(
    page: TopicPage,
    feed: LessonFeed?,
    numberOf: (TopicPage) -> String,
    intro: @Composable () -> Unit,
    experiment: @Composable (TopicPage.Experiment) -> Unit,
) = when (page) {
    TopicPage.Intro -> intro()

    is TopicPage.Card -> if (feed != null) {
        // номер карточки в углу — как у опыта: найти карточку и назвать её в отзыве
        Box(Modifier.fillMaxSize()) {
            feed.card(page.index)
            val number = numberOf(page)
            PageNumber(number, "Номер $number", Modifier.align(Alignment.BottomEnd))
        }
    } else {
        Unit
    }

    is TopicPage.Experiment -> experiment(page)
}

/**
 * Страница опыта с вкладками под ним. Вкладки — часть страницы, а не низа экрана: на стартовом экране и карточке
 * урока их нет, и pager одной высоты на всех страницах — карточка тянется до кнопок. В альбомной ориентации вкладки
 * в ряду кнопок ([ExperimentPageBar]).
 */
@Composable
private fun ExperimentWithTabs(
    experiment: Experiment,
    number: String,
    page: TopicPage.Experiment,
    code: String?,
    state: ExperimentsScreenState,
    trace: TraceSnapshot?,
    now: () -> Long,
    landscape: Boolean,
) {
    Column {
        // название — над всем блоком опыта: в шапке только номер шага, одинаковый у карточек и опытов
        Text(
            experiment.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = LabTheme.spacing.s),
        )
        ExperimentPage(
            experiment,
            number = number,
            code = code,
            tab = state.tabOn(page),
            trace = trace,
            now = now,
            modifier = Modifier.weight(1f),
        )
        if (!landscape) {
            ExperimentTabs(
                experiment.tabs,
                state.tabOn(page),
                logSize = trace?.log?.size ?: 0,
                onTab = { state.selected = it },
                modifier = Modifier.fillMaxWidth().padding(top = LabTheme.spacing.m),
            )
        }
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
    page: @Composable (pagerIndex: Int) -> Unit,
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
    ) { page(it) }
}
