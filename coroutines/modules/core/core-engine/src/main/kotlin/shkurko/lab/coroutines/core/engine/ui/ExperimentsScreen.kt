package shkurko.lab.coroutines.core.engine.ui

import android.content.res.Configuration
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader.StepStyle
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader.Tab
import shkurko.lab.coroutines.core.engine.run.ExperimentControl
import shkurko.lab.coroutines.core.engine.run.ExperimentRunner
import shkurko.lab.coroutines.core.engine.run.ExperimentsViewModel
import shkurko.lab.coroutines.core.engine.run.crashHandler
import shkurko.lab.coroutines.core.engine.trace.TraceSnapshot
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.FINISH_FLASH_MS
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PageTap
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.component.StepsBar
import shkurko.lab.kit.designsystem.component.highlightKotlin
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/** Номер темы у номера опыта — на 30 % мельче: опознать опыт, не споря с его номером. */
private const val TOPIC_SCALE = 0.7f

private val Tab.label: String
    get() = when (this) {
        Tab.Code -> "Код"
        Tab.Timeline -> "Таймлайн"
        Tab.Log -> "Лог"
    }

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
                TopicPage(p, topic, topicCount, reader, ran, codes, reader.shownTab(tab, p), runner, trace)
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

/** Код опытов для вкладки «Код»; null — исходники ещё разбираются. */
@JvmInline
private value class ExperimentCodes(private val codes: List<String?>?) {
    /** Пока исходники разбираются — пустой код, а не «Код опыта не найден». */
    fun code(index: Int): String? = if (codes == null) "" else codes.getOrNull(index)

    fun feedbackCode(index: Int): String = codes?.getOrNull(index).orEmpty()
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

/** Страница темы [page]: стартовый экран или опыт; [trace] — его запись, если опыт запускали на этой странице. */
@Composable
private fun TopicPage(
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

/** Шапка стартового экрана: на главный и редкие действия — как в теме теории. */
@Composable
private fun IntroTopBarActions(
    onHome: (() -> Unit)?,
    nightPalette: NightPalette?,
    onNightPalette: (NightPalette) -> Unit,
    resetEnabled: Boolean,
    onReset: () -> Unit,
) {
    HomeButton(onHome)
    OverflowMenu(nightPalette, onNightPalette, "Сбросить прогресс темы", onReset = onReset, resetEnabled = resetEnabled)
}

/** Шапка опыта: [counter] (в альбомной ориентации полосы шагов нет), звезда отзыва ([feedback]) и на главный. */
@Composable
private fun ExperimentTopBarActions(
    onHome: (() -> Unit)?,
    counter: @Composable () -> Unit,
    feedback: @Composable () -> Unit,
) {
    counter()
    feedback()
    HomeButton(onHome)
}

/** Сколько опытов темы запущено: «4 / 10 · 40 %», держит ширину самого длинного значения. */
@Composable
private fun ProgressCounter(reader: ExperimentTopicReader, ran: Set<String>, modifier: Modifier = Modifier) {
    CounterText(
        reader.progressLabel(ran),
        widest = reader.widestProgressLabel,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun HomeButton(onHome: (() -> Unit)?) {
    if (onHome == null) return
    IconButton(onClick = onHome) {
        Icon(LabIcons.Home, contentDescription = "На главный", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Где я в теме: шаги и счётчик. На стартовом экране невидимы, но место держат — экран не скачет. */
@Composable
private fun StepsRow(page: Int, reader: ExperimentTopicReader, ran: Set<String>, finishing: Boolean, visible: Boolean) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "steps")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(alpha),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepsBar(
            page - 1,
            reader.lastPage,
            { reader.isRan(it, ran) },
            finishing,
            Modifier.weight(1f),
            isStarted = { reader.isStarted(it, ran) },
        )
        // номер опыта — крупно на странице, здесь — сколько запущено
        ProgressCounter(reader, ran, Modifier.padding(start = LabTheme.spacing.s))
    }
}

/** Куда ведёт » на последнем опыте или › на остальных. */
private enum class NextKind(val description: String) {
    NextExperiment("Далее"),
    NextTopic("Следующая тема"),
    TopicList("К темам"),
    ;

    companion object {
        /** На последнем опыте » — дальше уже следующая тема или список тем. */
        fun of(last: Boolean, hasNextTopic: Boolean) = when {
            !last -> NextExperiment
            hasNextTopic -> NextTopic
            else -> TopicList
        }
    }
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

/** Путь в шапке: на стартовом экране тема — в названии, на опыте путь ведёт и к стартовому экрану темы. */
@Composable
private fun TopicPath(topic: ExperimentTopic, intro: Boolean, onBack: () -> Unit, toTopic: () -> Unit) {
    PathLine(listOf(Crumb("Опыты", onBack)) + if (intro) emptyList() else listOf(Crumb(topic.title, toTopic)))
}

/**
 * Нижний ряд: на стартовом экране — «К темам» и [start]; на опыте — ‹ кнопка опыта ›, в альбомной ориентации
 * в том же ряду и вкладки ([tabs]): высоты мало.
 */
@Composable
private fun BottomBar(
    intro: Boolean,
    landscape: Boolean,
    onBack: () -> Unit,
    start: @Composable () -> Unit,
    tabs: @Composable (Modifier) -> Unit,
    step: @Composable () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    nextKind: NextKind,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (intro) {
            TextButton(onClick = onBack) { Text("К темам") }
            Spacer(Modifier.weight(1f))
            start()
            return@Row
        }
        IconButton(onClick = onPrevious) { Icon(LabIcons.ChevronLeft, contentDescription = "Назад") }
        if (landscape) tabs(Modifier.weight(1f).padding(end = LabTheme.spacing.s))
        Box(if (landscape) Modifier else Modifier.weight(1f), contentAlignment = Alignment.Center) { step() }
        IconButton(onClick = onNext) {
            Icon(
                if (nextKind == NextKind.NextExperiment) LabIcons.ChevronRight else LabIcons.DoubleChevronRight,
                contentDescription = nextKind.description,
            )
        }
    }
}

@Composable
private fun StartButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
        IconLabel(label, LabIcons.ChevronRight, iconFirst = false)
    }
}

/**
 * Кнопка опыта: шаг, который она предлагает, и «Идёт…», пока опыт идёт ([ExperimentControl]); второй шаг —
 * своим цветом, отмена — красная с ✕.
 */
@Composable
private fun ExperimentStepButton(
    experiment: Experiment?,
    page: Int,
    control: ExperimentControl,
    reader: ExperimentTopicReader,
    onPress: () -> Unit,
) {
    val step = control.step(page)
    val current = experiment?.steps?.getOrNull(step)
    val enabled = experiment != null && control.enabled(page, experiment)
    val style = reader.stepStyle(step, current?.cancels == true)
    Button(
        enabled = enabled,
        onClick = onPress,
        colors = style.colors(),
        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
    ) {
        val icon = if (style == StepStyle.Cancel) LabIcons.Close else LabIcons.Play
        if (enabled) {
            IconLabel(current?.label.orEmpty(), icon, iconFirst = true)
        } else {
            IconLabel("Идёт…", LabIcons.Schedule, iconFirst = true)
        }
    }
}

@Composable
private fun StepStyle.colors(): ButtonColors = when (this) {
    StepStyle.Primary -> ButtonDefaults.buttonColors()

    StepStyle.Alternative -> ButtonDefaults.buttonColors(LabTheme.colors.secondAction, LabTheme.colors.onSecondAction)

    StepStyle.Cancel -> ButtonDefaults.buttonColors(
        MaterialTheme.colorScheme.error,
        MaterialTheme.colorScheme.onError,
    )
}

/** Стартовый экран темы — как у теории: номер темы, о чём она и список опытов с ✓ у пройденных. */
@Composable
private fun ExperimentTopicIntro(
    topic: ExperimentTopic,
    topicCount: Int,
    experiments: List<Experiment>,
    isRan: (Int) -> Boolean,
) {
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val muted = content.copy(alpha = 0.72f)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = content,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(LabTheme.spacing.l + LabTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
            Column {
                Text(
                    "Тема ${topic.number} из $topicCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(topic.title, style = MaterialTheme.typography.headlineSmall)
            }
            Text(topic.summary, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider(color = content.copy(alpha = 0.2f))
            Column {
                Text(
                    experimentsCount(experiments.size).replaceFirstChar { it.uppercase() } +
                        " · пройдено ${experiments.indices.count(isRan)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                )
                experiments.forEachIndexed { i, experiment ->
                    Row(
                        Modifier.padding(vertical = LabTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // номер и галочка — в одной ячейке по центру: названия опытов стоят ровно, «10» влезает
                        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                            if (isRan(i)) {
                                Icon(
                                    LabIcons.CheckCircle,
                                    contentDescription = "Пройден",
                                    tint = LabTheme.colors.running,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = muted)
                            }
                        }
                        Text(
                            experiment.title,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = LabTheme.spacing.s),
                        )
                    }
                }
            }
        }
    }
}

/** Вкладки опыта внизу экрана: у большого телефона их проще достать большим пальцем. Выбранная — залита цветом. */
@Composable
private fun ExperimentTabs(
    tabs: List<Tab>,
    tab: Tab,
    logSize: Int,
    onTab: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        tabs.forEachIndexed { i, item ->
            SegmentedButton(
                selected = item == tab,
                onClick = { onTab(item) },
                shape = SegmentedButtonDefaults.itemShape(i, tabs.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                icon = {},
            ) {
                Text(if (item == Tab.Log && logSize > 0) "Лог · $logSize" else item.label)
            }
        }
    }
}

/**
 * Опыт: содержимое вкладки на всю высоту, в правом нижнем углу — крупный номер опыта,
 * перед ним номер темы помельче: «3.7» — опыт 7 темы 3.
 */
@Composable
private fun ExperimentPage(
    topic: Int,
    number: Int,
    experiment: Experiment,
    code: String?,
    tab: Tab,
    tracer: Tracer,
    snapshot: TraceSnapshot,
    started: Boolean,
) {
    val timeline = experiment.timeline
    val numberStyle = MaterialTheme.typography.displayLarge
    val numberHeight = with(LocalDensity.current) { numberStyle.lineHeight.toDp() }
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            Tab.Code -> CodeView(experiment.description, code, bottomSpace = numberHeight)

            Tab.Timeline -> Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                if (timeline?.mainPulse == true) MainThreadHeartbeat()
                TimelineView(
                    tracer,
                    snapshot,
                    started,
                    Modifier.weight(1f).fillMaxWidth(),
                    startWindow = timeline?.startWindow ?: Timeline().startWindow,
                    view = timeline?.lanes ?: TimelineLanes.COROUTINES,
                    mode = timeline?.mode ?: TimelineMode.SEPARATE,
                )
            }

            Tab.Log -> LogConsole(snapshot.log, Modifier.fillMaxSize(), showThreads = experiment.logThreads)
        }
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontSize = numberStyle.fontSize * TOPIC_SCALE)) { append("$topic.") }
                append("$number")
            },
            style = numberStyle,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = LabTheme.spacing.m)
                .semantics { contentDescription = "Тема $topic, опыт $number" },
        )
    }
}

/**
 * Вкладка «Код»: описание опыта цитатой (обычным шрифтом с чертой слева — компактнее, чем комментарий моноширинным)
 * и код с подсветкой. Строки кода не длиннее [ExperimentCode.WIDTH] — влезают в экран; прокрутка вбок — страховка.
 * [bottomSpace] под кодом — чтобы долистать последние строки выше крупного номера опыта.
 */
@Composable
private fun CodeView(description: String, code: String?, bottomSpace: Dp) {
    val colors = LabTheme.colors.code
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
            .verticalScroll(rememberScrollState())
            .padding(LabTheme.spacing.m)
            .padding(bottom = bottomSpace),
        verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(MaterialTheme.colorScheme.outline, CircleShape),
            )
            // переносы слов, но не по ширине: длинные имена API оставляли бы дыры между словами
            // ✕, 💥 в описании — те же значки, что на таймлайне
            Text(
                withLaneMarks(description),
                inlineContent = rememberLaneMarkInlines(MaterialTheme.colorScheme.surfaceContainerHighest),
                style = MaterialTheme.typography.bodySmall.copy(
                    hyphens = Hyphens.Auto,
                    localeList = LocaleList("ru"),
                    lineBreak = LineBreak.Paragraph,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
        Text(
            text = remember(code, colors) { highlightKotlin(code ?: "Код опыта не найден", colors) },
            style = LabTheme.codeTypography.code,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        )
    }
}

/** Иконка и текст в кнопке (размеры и отступ — по Material). */
@Composable
private fun IconLabel(text: String, icon: Painter, iconFirst: Boolean) {
    if (iconFirst) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
    }
    Text(text)
    if (!iconFirst) {
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    }
}

private fun experimentsCount(n: Int): String {
    val word = when {
        n % 100 in 11..14 -> "опытов"
        n % 10 == 1 -> "опыт"
        n % 10 in 2..4 -> "опыта"
        else -> "опытов"
    }
    return "$n $word"
}
