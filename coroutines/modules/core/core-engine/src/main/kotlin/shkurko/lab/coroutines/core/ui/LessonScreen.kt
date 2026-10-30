package shkurko.lab.coroutines.core.ui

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
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.ExperimentCode
import shkurko.lab.coroutines.core.lesson.ExperimentProgress
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.LessonRunners
import shkurko.lab.coroutines.core.lesson.PracticeReader
import shkurko.lab.coroutines.core.lesson.PracticeReader.ActionStyle
import shkurko.lab.coroutines.core.lesson.PracticeReader.Tab
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.lesson.Timeline
import shkurko.lab.coroutines.core.lesson.TimelineLanes
import shkurko.lab.coroutines.core.lesson.TimelineMode
import shkurko.lab.coroutines.core.lesson.crashHandler
import shkurko.lab.coroutines.core.trace.TraceSnapshot
import shkurko.lab.coroutines.core.trace.Tracer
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
 * Правила (что пройдено, куда ведут кнопки, чей таймлайн показывать) — в [PracticeReader].
 *
 * @param initialExperiment с какого опыта открыть (ссылка с карточки теории); null — со стартового экрана.
 * @param nextLesson следующая тема — кнопка на последнем опыте; null — «К темам».
 * @param feedback кнопка отзыва об опыте в шапке (опыт и текст его вкладки «Код»); рисует её приложение.
 * @param onReset после сброса прогресса темы (приложение забывает отзывы на её опыты).
 */
@Composable
fun LessonScreen(
    lesson: Lesson,
    lessonCount: Int,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    initialExperiment: Int? = null,
    nextLesson: Lesson? = null,
    onOpenLesson: (Lesson) -> Unit = {},
    onHome: (() -> Unit)? = null,
    feedback: (@Composable (scenario: Scenario, code: String) -> Unit)? = null,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    onReset: () -> Unit = {},
) {
    val context = LocalContext.current
    val runners: LessonRunners = viewModel()
    val runner = remember(lesson) { runners.runner(lesson, context) }
    val activity = LocalActivity.current
    DisposableEffect(runner) {
        // поворот пересоздаёт экран, а не тему: опыты и таймлайн живут дальше
        onDispose { if (activity?.isChangingConfigurations != true) runners.release(lesson) }
    }
    // scope экрана — как lifecycleScope (SupervisorJob + Main.immediate, не кадры Compose: в фоне их нет):
    // умирает с экраном, в том числе при повороте
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(runner, lifecycle) {
        val screenScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + runner.tracer.crashHandler())
        runner.screen.attach(screenScope, lifecycle)
        onDispose {
            runner.screen.detach()
            screenScope.cancel()
        }
    }
    val scenarios = runner.scenarios
    // исходники опытов читаем и разбираем не на main: тема открывается сразу, код появляется следом
    val codes by produceState<List<String?>?>(null, lesson) {
        value = withContext(Dispatchers.Default) {
            fun asset(path: String) = runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }
                .getOrDefault("")
            ExperimentCode.forLesson(scenarios, asset(lesson.experimentsAsset), asset(lesson.studiedAsset))
        }
    }
    val snapshot by runner.tracer.snapshot.collectAsStateWithLifecycle()
    val ran by progress.ran.collectAsStateWithLifecycle()
    val reader = remember(lesson) {
        PracticeReader(
            lesson = lesson.number,
            ids = scenarios.map { it.id },
            withoutTimeline = scenarios.filter { it.timeline == null }.map { it.id }.toSet(),
        )
    }
    val pager = rememberPagerState(initialPage = reader.initialPage(initialExperiment)) { reader.lastPage + 1 }
    val scope = rememberCoroutineScope()
    var lastRun by rememberSaveable(lesson) { mutableStateOf<Int?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.Code) }
    val nextActions = runner.nextActions
    // опыт ещё идёт — кнопка ждёт его конца; runWatch следит за этим по кадрам
    val runWatch = remember(lesson) { arrayOfNulls<Job>(1) }
    // экран пересоздали (поворот) посреди опыта — следить заново
    LaunchedEffect(runner) {
        if (runner.running) {
            while (runner.isBusy()) withFrameMillis { }
            runner.running = false
        }
    }
    var confirmReset by remember { mutableStateOf(false) }

    val page = pager.currentPage
    val intro = page == 0
    val scenario = scenarios.getOrNull(page - 1)
    val showsTrace = reader.showsTrace(page, lastRun)
    val shownTab = reader.shownTab(tab, page)
    val action = nextActions[page] ?: 0
    // новый опыт открывается на коде: сначала прочитать, потом запустить
    LaunchedEffect(page) {
        if (!showsTrace) tab = Tab.Code
        // ушли со страницы идущего опыта — он останавливается: запуски разных опытов не смешиваются
        if (runner.running && page != lastRun) {
            runWatch[0]?.cancel()
            runner.stop()
            runner.running = false
        }
    }
    val toPage: (Int) -> Unit = { target ->
        if (target in 0..reader.lastPage) scope.launch { pager.animateScrollToPage(target) }
    }
    // все опыты запущены — полоса на миг зеленеет перед следующей темой; нет — переходим сразу
    var finishing by remember(lesson) { mutableStateOf(false) }
    val finish: () -> Unit = {
        val leave = { if (nextLesson != null) onOpenLesson(nextLesson) else onBack() }
        if (!reader.allRan(ran)) {
            leave()
        } else if (!finishing) {
            finishing = true
            scope.launch {
                delay(FINISH_FLASH_MS)
                leave()
            }
        }
    }
    val act: (PageTap) -> Unit = { tap ->
        when (tap) {
            PageTap.Back -> toPage(page - 1)
            PageTap.Next -> toPage(page + 1)
            PageTap.Start -> scope.launch { pager.scrollToPage(reader.startPage(ran)) }
            PageTap.Finish -> finish()
            PageTap.None -> Unit
        }
    }
    // жест создаётся один раз на тему — через rememberUpdatedState он видит свежую страницу и прогресс
    val onTap by rememberUpdatedState(act)

    // В альбомной ориентации высоты мало: шапка в одну строку, полоса шагов спрятана (счётчик — в шапке),
    // вкладки и кнопки — одним рядом внизу; таймлайну остаётся почти вся высота
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LabScaffold(
        overline = if (landscape) {
            null
        } else {
            {
                // на стартовом экране тема — в названии; на опыте путь ведёт и к стартовому экрану темы
                val path =
                    listOf(Crumb("Опыты", onBack)) +
                        if (intro) emptyList() else listOf(Crumb(lesson.title) { toPage(0) })
                PathLine(path)
            }
        },
        titleContent = {
            // на стартовом экране — «Тема 5»: полное название рядом, в карточке, а в шапке оно обрезалось
            Text(scenario?.title ?: "Тема ${lesson.number}", maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        onBack = onBack,
        actions = {
            if (landscape && !intro) {
                CounterText(
                    reader.progressLabel(ran),
                    widest = reader.widestProgressLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (feedback != null && scenario != null) feedback(scenario, codes?.getOrNull(page - 1).orEmpty())
            if (onHome != null) {
                IconButton(onClick = onHome) {
                    Icon(
                        LabIcons.Home,
                        contentDescription = "На главный",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // редкие действия — как в теме теории; на опыте место занимает звезда отзыва
            if (intro) {
                OverflowMenu(
                    nightPalette,
                    onNightPalette,
                    "Сбросить прогресс темы",
                    onReset = { confirmReset = true },
                    resetEnabled = scenarios.indices.any { reader.isRan(it, ran) || reader.isStarted(it, ran) },
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // где я в теме; на стартовом экране невидимо, но место держит — экран не скачет
            val stepsAlpha by animateFloatAsState(if (intro) 0f else 1f, label = "steps")
            if (!landscape) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(stepsAlpha),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StepsBar(
                        page - 1,
                        scenarios.size,
                        { reader.isRan(it, ran) },
                        finishing,
                        Modifier.weight(1f),
                        isStarted = { reader.isStarted(it, ran) },
                    )
                    // номер опыта — крупно на странице, здесь — сколько запущено
                    CounterText(
                        reader.progressLabel(ran),
                        widest = reader.widestProgressLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = LabTheme.spacing.s),
                    )
                }
            }
            // Листание как в теории: свайп выключен (он спорил бы с прокруткой кода вбок), тап по левой трети — назад,
            // по остальному — вперёд. Кнопки и переключатель на таймлайне забирают тап себе.
            HorizontalPager(
                state = pager,
                userScrollEnabled = false,
                contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.m),
                // не меньше бокового отступа: иначе край соседнего опыта выглядывает справа
                pageSpacing = LabTheme.spacing.screen,
                modifier = Modifier.weight(1f).pointerInput(lesson) {
                    detectTapGestures { tap -> onTap(reader.tapAction(tap.x / size.width, pager.currentPage)) }
                },
            ) { p ->
                if (p == 0) {
                    LessonIntro(lesson, lessonCount, scenarios, { reader.isRan(it, ran) })
                } else {
                    ExperimentPage(
                        topic = lesson.number,
                        number = p,
                        description = scenarios[p - 1].description,
                        // пока исходники разбираются — пустой код, а не «Код опыта не найден»
                        code = codes.let { if (it == null) "" else it.getOrNull(p - 1) },
                        tab = if (p == page) shownTab else reader.shownTab(tab, p),
                        tracer = runner.tracer,
                        snapshot = if (p == page && showsTrace) snapshot else TraceSnapshot(),
                        started = p == page && showsTrace,
                        timeline = scenarios[p - 1].timeline,
                        logThreads = scenarios[p - 1].logThreads,
                    )
                }
            }

            val logSize = if (showsTrace) snapshot.log.size else 0
            val tabs: @Composable (Modifier) -> Unit = { modifier ->
                ExperimentTabs(reader.tabs(page), shownTab, logSize, { tab = it }, modifier)
            }
            if (!intro && !landscape) tabs(Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (intro) {
                    TextButton(onClick = onBack) { Text("К темам") }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { scope.launch { pager.scrollToPage(reader.startPage(ran)) } },
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                    ) { IconLabel(reader.startLabel(ran), LabIcons.ChevronRight, iconFirst = false) }
                } else {
                    IconButton(onClick = { toPage(page - 1) }) {
                        Icon(LabIcons.ChevronLeft, contentDescription = "Назад")
                    }
                    if (landscape) {
                        tabs(Modifier.weight(1f).padding(end = LabTheme.spacing.s))
                    }
                    Box(if (landscape) Modifier else Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        val busy = runner.running && page == lastRun
                        val enabled =
                            scenario != null &&
                                reader.actionEnabled(busy, action, scenario.timeline?.mode ?: TimelineMode.SEPARATE)
                        val step = scenario?.actions?.getOrNull(action)
                        val style = reader.actionStyle(action, step?.cancels == true)
                        val colors = MaterialTheme.colorScheme
                        Button(
                            enabled = enabled,
                            onClick = {
                                val current = scenarios[page - 1]
                                val run = reader.run(page, action, current.actions.size)
                                progress.markRan(lesson.number, run.id, run.action, current.actions.size)
                                nextActions[page] = run.next
                                runner.prepare(current, run.action)
                                lastRun = page
                                tab = run.tab
                                runner.running = true
                                runWatch[0]?.cancel()
                                // сначала показать таймлайн и пульс main, потом запускать: опыт, блокирующий main
                                // (runBlocking), иначе успел бы закончиться до того, как пульс появился на экране
                                runWatch[0] = scope.launch {
                                    repeat(2) { withFrameMillis { } }
                                    runner.run(current, run.action)
                                    while (runner.isBusy()) withFrameMillis { }
                                    runner.running = false
                                }
                            },
                            colors = when (style) {
                                ActionStyle.Primary -> ButtonDefaults.buttonColors()

                                ActionStyle.Alternative -> ButtonDefaults.buttonColors(
                                    LabTheme.colors.secondAction,
                                    LabTheme.colors.onSecondAction,
                                )

                                ActionStyle.Cancel -> ButtonDefaults.buttonColors(colors.error, colors.onError)
                            },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            when {
                                !enabled -> IconLabel("Идёт…", LabIcons.Schedule, iconFirst = true)

                                style == ActionStyle.Cancel -> IconLabel(
                                    step?.label.orEmpty(),
                                    LabIcons.Close,
                                    iconFirst = true,
                                )

                                else -> IconLabel(step?.label.orEmpty(), LabIcons.Play, iconFirst = true)
                            }
                        }
                    }
                    // на последнем опыте » — дальше уже следующая тема или список тем
                    val last = page == reader.lastPage
                    IconButton(onClick = { if (last) finish() else toPage(page + 1) }) {
                        Icon(
                            if (last) LabIcons.DoubleChevronRight else LabIcons.ChevronRight,
                            contentDescription = when {
                                !last -> "Далее"
                                nextLesson != null -> "Следующая тема"
                                else -> "К темам"
                            },
                        )
                    }
                }
            }
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = "Сбросить прогресс темы?",
            text = "Опыты темы \"${lesson.title}\" снова станут непройденными, а прошлые оценки — забытыми.",
            onReset = {
                progress.reset(lesson.number)
                onReset()
                nextActions.clear()
                lastRun = null
            },
            onDismiss = { confirmReset = false },
        )
    }
}

/** Стартовый экран темы — как у теории: номер темы, о чём она и список опытов с ✓ у пройденных. */
@Composable
private fun LessonIntro(lesson: Lesson, lessonCount: Int, scenarios: List<Scenario>, isRan: (Int) -> Boolean) {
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
                    "Тема ${lesson.number} из $lessonCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
            }
            Text(lesson.summary, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider(color = content.copy(alpha = 0.2f))
            Column {
                Text(
                    experimentsCount(scenarios.size).replaceFirstChar { it.uppercase() } +
                        " · пройдено ${scenarios.indices.count(isRan)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                )
                scenarios.forEachIndexed { i, scenario ->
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
                            scenario.title,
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
    description: String,
    code: String?,
    tab: Tab,
    tracer: Tracer,
    snapshot: TraceSnapshot,
    started: Boolean,
    timeline: Timeline?,
    logThreads: Boolean,
) {
    val numberStyle = MaterialTheme.typography.displayLarge
    val numberHeight = with(LocalDensity.current) { numberStyle.lineHeight.toDp() }
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            Tab.Code -> CodeView(description, code, bottomSpace = numberHeight)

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

            Tab.Log -> LogConsole(snapshot.log, Modifier.fillMaxSize(), showThreads = logThreads)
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
