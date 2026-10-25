package shkurko.lab.coroutines.core.ui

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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.lesson.ExperimentCode
import shkurko.lab.coroutines.core.lesson.ExperimentProgress
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.LessonRunner
import shkurko.lab.coroutines.core.lesson.PracticeReader
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.TraceSnapshot
import shkurko.lab.coroutines.core.trace.Tracer
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.component.highlightKotlin
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/** Сколько длится зелёная вспышка полосы шагов перед следующей темой — как в теории. */
private const val FINISH_FLASH_MS = 600L

/** Вкладки опыта: код, что он сделал на таймлайне, и лог. */
private enum class ExperimentTab(val label: String) { Code("Код"), Timeline("Таймлайн"), Log("Лог") }

/**
 * Тема опытов: страница 0 — стартовый экран (о чём тема, какие опыты), опыт `i` — страница `i + 1`.
 * Все опыты темы — страницы одного экрана с общими корутинами: «ждём звонка» на одной странице
 * и «позвонить» на следующей работают с одной и той же корутиной. Уход с экрана отменяет их все.
 * Правила (что пройдено, куда ведут кнопки, чей таймлайн показывать) — в [PracticeReader].
 *
 * @param initialExperiment с какого опыта открыть (ссылка с карточки теории); null — со стартового экрана.
 * @param nextLesson следующая тема — кнопка на последнем опыте; null — «К темам».
 * @param feedback кнопка отзыва об опыте в шапке (опыт и текст его вкладки «Код»); рисует её приложение.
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
) {
    val runner = remember(lesson) { LessonRunner() }
    DisposableEffect(runner) {
        onDispose { runner.close() }
    }
    val scenarios = remember(runner) { lesson.scenarios(runner.scope, runner.tracer) }
    val context = LocalContext.current
    val codes = remember(lesson) {
        fun asset(path: String) = runCatching { context.assets.open(path).bufferedReader().use { it.readText() } }
            .getOrDefault("")
        ExperimentCode.forLesson(scenarios, asset(lesson.experimentsAsset), asset(lesson.studiedAsset))
    }
    val snapshot by runner.tracer.snapshot.collectAsStateWithLifecycle()
    val ran by progress.ran.collectAsStateWithLifecycle()
    val reader = remember(lesson) { PracticeReader(lesson.number, scenarios.map { it.id }) }
    val pager = rememberPagerState(initialPage = reader.initialPage(initialExperiment), pageCount = {
        reader.lastPage +
            1
    })
    val scope = rememberCoroutineScope()
    var lastRun by rememberSaveable(lesson) { mutableStateOf<Int?>(null) }
    var tab by rememberSaveable { mutableStateOf(ExperimentTab.Code) }
    var colorByThread by rememberSaveable { mutableStateOf(lesson.colorByThread) }
    // какое действие опыта предложит кнопка: у «звонка» — «Ждать звонка», потом «Позвонить»
    val nextActions = remember(lesson) { mutableStateMapOf<Int, Int>() }
    var confirmReset by remember { mutableStateOf(false) }

    val page = pager.currentPage
    val intro = page == 0
    val scenario = scenarios.getOrNull(page - 1)
    val showsTrace = reader.showsTrace(page, lastRun)
    val action = nextActions[page] ?: 0
    // новый опыт открывается на коде: сначала прочитать, потом запустить
    LaunchedEffect(page) {
        if (!showsTrace) tab = ExperimentTab.Code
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
    val act: (PracticeReader.TapAction) -> Unit = { tap ->
        when (tap) {
            PracticeReader.TapAction.Back -> toPage(page - 1)
            PracticeReader.TapAction.Next -> toPage(page + 1)
            PracticeReader.TapAction.Start -> scope.launch { pager.scrollToPage(reader.startPage(ran)) }
            PracticeReader.TapAction.Finish -> finish()
            PracticeReader.TapAction.None -> Unit
        }
    }
    // жест создаётся один раз на тему — через rememberUpdatedState он видит свежую страницу и прогресс
    val onTap by rememberUpdatedState(act)

    LabScaffold(
        overline = {
            // на стартовом экране тема — в названии; на опыте путь ведёт и к стартовому экрану темы
            val path =
                listOf(Crumb("Опыты", onBack)) + if (intro) emptyList() else listOf(Crumb(lesson.title) { toPage(0) })
            PathLine(path)
        },
        titleContent = {
            Text(scenario?.title ?: lesson.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        onBack = onBack,
        actions = {
            if (feedback != null && scenario != null) feedback(scenario, codes.getOrNull(page - 1).orEmpty())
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
                    resetEnabled = reader.ranCount(ran) > 0,
                )
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            // где я в теме; на стартовом экране невидимо, но место держит — экран не скачет
            val stepsAlpha by animateFloatAsState(if (intro) 0f else 1f, label = "steps")
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(stepsAlpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExperimentSteps(page - 1, scenarios.size, { reader.isRan(it, ran) }, finishing, Modifier.weight(1f))
                // номер опыта — крупно на странице, здесь — сколько запущено
                CounterText(
                    reader.progressLabel(ran),
                    widest = reader.widestProgressLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = LabTheme.spacing.s),
                )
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
                        number = p,
                        description = scenarios[p - 1].description,
                        code = codes.getOrNull(p - 1),
                        tab = tab,
                        tracer = runner.tracer,
                        snapshot = if (p == page && showsTrace) snapshot else TraceSnapshot(),
                        started = p == page && showsTrace,
                        colorByThread = colorByThread,
                        onColorByThread = { colorByThread = it },
                        onCancelAll = runner::cancelAll,
                    )
                }
            }

            if (!intro) {
                val logSize = if (showsTrace) snapshot.log.size else 0
                ExperimentTabs(
                    tab,
                    logSize,
                    { tab = it },
                    Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen),
                )
            }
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
                    val last = page == reader.lastPage
                    TextButton(onClick = { toPage(page - 1) }) { Text("Назад") }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = {
                                val current = scenarios[page - 1]
                                progress.markRan(lesson.number, current.id)
                                nextActions[page] = reader.nextAction(action, current.actions.size)
                                runner.prepare(action)
                                lastRun = page
                                tab = ExperimentTab.Timeline
                                // сначала показать таймлайн и пульс main, потом запускать: опыт, блокирующий main
                                // (runBlocking), иначе успел бы закончиться до того, как пульс появился на экране
                                scope.launch {
                                    repeat(2) { withFrameMillis { } }
                                    runner.run(current, action)
                                }
                            },
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            IconLabel(scenario?.actions?.get(action)?.label.orEmpty(), LabIcons.Play, iconFirst = true)
                        }
                    }
                    TextButton(onClick = { if (last) finish() else toPage(page + 1) }) {
                        Text(
                            when {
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
            text = "Опыты темы \"${lesson.title}\" снова станут незапущенными.",
            onReset = {
                progress.reset(lesson.number)
                nextActions.clear()
                lastRun = null
            },
            onDismiss = { confirmReset = false },
        )
    }
}

/** Стартовый экран темы — как у теории: номер темы, о чём она и список опытов с ✓ у запущенных. */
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
                        " · запущено ${scenarios.indices.count(isRan)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = muted,
                )
                scenarios.forEachIndexed { i, scenario ->
                    Row(
                        Modifier.padding(vertical = LabTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isRan(i)) {
                            Icon(
                                LabIcons.CheckCircle,
                                contentDescription = "Запущен",
                                tint = LabTheme.colors.running,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Text(
                                "${i + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = muted,
                                modifier = Modifier.size(18.dp),
                            )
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
    tab: ExperimentTab,
    logSize: Int,
    onTab: (ExperimentTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        ExperimentTab.entries.forEachIndexed { i, item ->
            SegmentedButton(
                selected = item == tab,
                onClick = { onTab(item) },
                shape = SegmentedButtonDefaults.itemShape(i, ExperimentTab.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                icon = {},
            ) {
                Text(if (item == ExperimentTab.Log && logSize > 0) "Лог · $logSize" else item.label)
            }
        }
    }
}

/** Опыт: содержимое вкладки на всю высоту, в правом нижнем углу — крупный номер опыта. */
@Composable
private fun ExperimentPage(
    number: Int,
    description: String,
    code: String?,
    tab: ExperimentTab,
    tracer: Tracer,
    snapshot: TraceSnapshot,
    started: Boolean,
    colorByThread: Boolean,
    onColorByThread: (Boolean) -> Unit,
    onCancelAll: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        when (tab) {
            ExperimentTab.Code -> CodeView(description, code)

            ExperimentTab.Timeline -> Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MainThreadHeartbeat()
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onCancelAll) { IconLabel("Отменить всё", LabIcons.Stop, iconFirst = true) }
                }
                // что значит цвет полосы — состояние корутины или поток, на котором она идёт
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Цвет полосы",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    SingleChoiceSegmentedButtonRow {
                        listOf(false to "статус", true to "поток").forEachIndexed { i, (byThread, label) ->
                            SegmentedButton(
                                selected = colorByThread == byThread,
                                onClick = { onColorByThread(byThread) },
                                shape = SegmentedButtonDefaults.itemShape(i, 2),
                                icon = {},
                            ) { Text(label) }
                        }
                    }
                }
                TimelineView(tracer, snapshot, colorByThread, started, Modifier.weight(1f).fillMaxWidth())
            }

            ExperimentTab.Log -> LogConsole(snapshot.log, Modifier.fillMaxSize())
        }
        Text(
            "$number",
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = LabTheme.spacing.m)
                .semantics { contentDescription = "Опыт $number" },
        )
    }
}

/**
 * Вкладка «Код»: описание опыта цитатой (обычным шрифтом с чертой слева — компактнее, чем комментарий моноширинным)
 * и код с подсветкой. Строки кода не длиннее [ExperimentCode.WIDTH] — влезают в экран; прокрутка вбок — страховка.
 */
@Composable
private fun CodeView(description: String, code: String?) {
    val colors = LabTheme.colors.code
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
            .verticalScroll(rememberScrollState())
            .padding(LabTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(MaterialTheme.colorScheme.outline, CircleShape),
            )
            // по ширине с переносами — как текст карточек теории
            Text(
                description,
                style = MaterialTheme.typography.bodySmall.copy(
                    hyphens = Hyphens.Auto,
                    localeList = LocaleList("ru"),
                    lineBreak = LineBreak.Paragraph,
                ),
                textAlign = TextAlign.Justify,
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

/** Шаги темы: опыт на шаг; текущий — основным цветом, запущенные — зелёным; [done] — вся полоса зелёная. */
@Composable
private fun ExperimentSteps(
    current: Int,
    total: Int,
    isRan: (Int) -> Boolean,
    done: Boolean,
    modifier: Modifier = Modifier,
) {
    val doneColor = LabTheme.colors.running
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            done -> doneColor
                            i == current -> MaterialTheme.colorScheme.primary
                            isRan(i) -> doneColor
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ),
            )
        }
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
