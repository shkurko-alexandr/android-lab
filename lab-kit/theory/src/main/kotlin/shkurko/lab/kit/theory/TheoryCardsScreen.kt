package shkurko.lab.kit.theory

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.component.CardPageBar
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NextKind
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PageNumber
import shkurko.lab.kit.designsystem.component.StartPageBar
import shkurko.lab.kit.designsystem.component.StepsBar
import shkurko.lab.kit.designsystem.component.isForwardTap
import shkurko.lab.kit.designsystem.component.pagePadding
import shkurko.lab.kit.designsystem.component.pageSpacing
import shkurko.lab.kit.designsystem.component.rememberEdgeSwipe
import shkurko.lab.kit.designsystem.component.rememberTapHaptic
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Карточки одной темы: по одной на экран, листаются тапом (левая треть — назад), свайпом или кнопками. Жест — на
 * соседнюю страницу и через край в соседнюю тему; кнопки учитывают прогресс («Продолжить» — к месту чтения).
 * Страница 0 — стартовый экран темы (о чём она и какие карточки), карточка `i` — страница `i + 1`.
 *
 * @param initialCard с какой карточки открыть тему (переход из поиска); null — со стартового экрана.
 * @param onOpenPart переход по крошке раздела; обычно это «назад», но из поиска — к темам раздела.
 * @param onOpenTopic переход к следующей теме с последней карточки.
 * @param onPreviousTopic жест «назад» со стартового экрана — в предыдущую тему (у первой темы — [onOpenPart]).
 * @param onOpenAllExperiments к списку опытов — кнопка финала теории; null — у курса нет опытов.
 * @param feedback кнопка отзыва о карточке на экране (её даёт каркас); null — кнопки нет.
 * @param onHome сразу на главный экран — домик в верхней панели; null — домика нет.
 * @param nightPalette текущая ночная тема — пункт меню «⋮» (только в тёмной теме); null — пункта нет.
 * @param experiments уроки курса — для ссылок с карточек.
 */
@Composable
fun TheoryCardsScreen(
    theory: Theory,
    topic: TheoryTopic,
    progress: ReadProgress,
    experiments: ExperimentCatalog,
    onBack: () -> Unit,
    onOpenExperiments: (Int) -> Unit,
    modifier: Modifier = Modifier,
    initialCard: Int? = null,
    onOpenPart: () -> Unit = onBack,
    onOpenTopic: (TheoryTopic) -> Unit = {},
    onPreviousTopic: (TheoryTopic) -> Unit = {},
    onOpenAllExperiments: (() -> Unit)? = null,
    feedback: (@Composable (TheoryCard) -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    ratedKeys: Set<String> = emptySet(),
    onForgetFeedback: (Set<String>) -> Unit = {},
) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    // Правила чтения темы (что открыть, что засчитать, куда ведут тапы) — в TheoryTopicReader, тут только экран
    val reader = remember(topic) { TheoryTopicReader(topic) }
    val pager = rememberPagerState(initialPage = reader.initialPage(initialCard), pageCount = { reader.lastPage + 1 })
    val scope = rememberCoroutineScope()
    var courseEnd by remember { mutableStateOf(false) }
    // за последней темой жест открывает финал курса, а кнопка «К темам» — список тем
    val toNext by rememberUpdatedState { byGesture: Boolean ->
        val next = theory.nextTopic(topic)
        when {
            next != null -> onOpenTopic(next)
            byGesture -> courseEnd = true
            else -> onBack()
        }
    }
    val toPrevious by rememberUpdatedState { theory.previousTopic(topic)?.let(onPreviousTopic) ?: onOpenPart() }
    val state = remember(topic, pager) {
        TheoryCardsScreenState(pager, reader, scope, toPreviousTopic = { toPrevious() }, toNextTopic = { toNext(it) })
    }

    // что на странице: 0 — стартовый экран (на него тоже можно оставить отзыв), дальше — карточки
    val introCard = remember(topic) { theory.introCard(topic) }
    val pageCard: (Int) -> TheoryCard = { page -> reader.card(page) ?: introCard }
    MarkReadWhileReading(pager, topic, reader, progress)

    LabScaffold(
        modifier = modifier,
        overline = { TopicOverline(state.isIntro, theory, theory.partOf(topic), topic, readIds, onOpenPart) },
        titleContent = { TopicName(state.isIntro, theory.partOf(topic), topic) },
        onBack = onBack,
        // Вспомогательные действия — только тут, не на карточке: домик нужен часто и на виду, остальное — в «⋮»
        actions = {
            if (onHome != null) HomeAction(onHome)
            // сброс — только на стартовом экране, как в уроке: на карточке он ни к чему
            if (state.isIntro) {
                TopicIntroMenu(topic, progress, ratedKeys, onForgetFeedback, nightPalette, onNightPalette)
            } else {
                OverflowMenu(nightPalette, onNightPalette)
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            CardsProgressRow(state, topic, readIds, reader.percent(readIds))
            // Листание как в читалке: тап по левой трети — назад, по остальному — вперёд (isForwardTap), на соседнюю
            // страницу без оглядки на прогресс; свайп — то же, за край темы — в соседнюю тему (EdgeSwipe).
            // Тап и свайп не спорят: сдвинутый палец отменяет тап. Ссылки на уроки внутри карточки забирают тап себе.
            val edgeSwipe = rememberEdgeSwipe { forward -> state.gesture(forward) }
            val haptic = rememberTapHaptic()
            val onTap by rememberUpdatedState { x: Float ->
                haptic()
                state.gesture(isForwardTap(x))
            }
            HorizontalPager(
                state = pager,
                contentPadding = pagePadding,
                pageSpacing = pageSpacing,
                modifier = Modifier.weight(1f).nestedScroll(edgeSwipe).pointerInput(topic) {
                    detectTapGestures { tap -> onTap(tap.x / size.width) }
                },
            ) { page ->
                if (page == 0) {
                    TopicIntro(theory, topic, readIds)
                } else {
                    Box(Modifier.fillMaxSize()) {
                        TheoryCardView(
                            topic.cards[page - 1],
                            onShowAnswer = progress::markRead,
                            experiments = experiments,
                            onOpenExperiments = onOpenExperiments,
                        )
                        PageNumber(
                            "${theory.topicNumber(topic)}.$page",
                            Modifier.align(Alignment.BottomCenter),
                            theory.letter,
                        )
                    }
                }
            }
            CardsBottomBar(
                state = state,
                startLabel = reader.startAction(readIds).label,
                hasNextTopic = theory.nextTopic(topic) != null,
                onOpenPart = onOpenPart,
                onPrimary = { state.primary(readIds, progress.lastCard(topic)) },
                feedback = { feedback?.invoke(pageCard(state.page)) },
            )
        }
    }

    if (courseEnd) {
        TheoryEndDialog(
            percent = theory.percent(readIds),
            onOpenExperiments = onOpenAllExperiments,
            onOpenTopics = onOpenPart,
            onDismiss = { courseEnd = false },
        )
    }
}

/** «⋮» стартового экрана: ночная тема и сброс темы — прочитанное и оценки её карточек. */
@Composable
private fun TopicIntroMenu(
    topic: TheoryTopic,
    progress: ReadProgress,
    ratedKeys: Set<String>,
    onForgetFeedback: (Set<String>) -> Unit,
    nightPalette: NightPalette?,
    onNightPalette: (NightPalette) -> Unit,
) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    OverflowMenu(
        nightPalette,
        onNightPalette,
        resetLabel = "Сбросить прогресс темы",
        onReset = { confirmReset = true },
        resetEnabled = topic.readCount(readIds) > 0 || topic.feedbackKeys.any { it in ratedKeys },
    )
    if (confirmReset) {
        ResetProgressDialog(
            what = "темы",
            title = topic.title,
            onReset = {
                progress.restart(topic)
                onForgetFeedback(topic.feedbackKeys)
            },
            onDismiss = { confirmReset = false },
        )
    }
}

/**
 * Чтение темы: пролистанные карточки засчитываются, место запоминается. Корутина экрана: snapshotFlow превращает
 * состояние Compose во Flow. currentPage, а не settledPage: при быстрых нажатиях «Далее» пейджер не
 * останавливается на промежуточных карточках, и settledPage их бы пропустил.
 */
@Composable
private fun MarkReadWhileReading(
    pager: PagerState,
    topic: TheoryTopic,
    reader: TheoryTopicReader,
    progress: ReadProgress,
) {
    LaunchedEffect(pager, topic) {
        var previous = pager.currentPage
        snapshotFlow { pager.currentPage }.collect { page ->
            reader.cardsToMark(previous, page).forEach(progress::markRead)
            progress.setLastTopic(topic)
            if (page > 0) {
                val place = reader.placeAfter(progress.lastCard(topic), page)
                progress.setLastCard(topic, topic.cards.first { it.id == place })
            }
            previous = page
        }
    }
}

/**
 * Где я в теме: шаги (или полоса, если карточек много) и «5 / 19 · 26 %» справа — под заголовком. На стартовом
 * экране полоса невидима, но место держит: карта не меняет размер и экран не скачет.
 */
@Composable
private fun CardsProgressRow(state: TheoryCardsScreenState, topic: TheoryTopic, readIds: Set<String>, percent: Int) {
    val alpha by animateFloatAsState(if (state.isIntro) 0f else 1f, label = "steps")
    val total = topic.cards.size
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen).alpha(alpha),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepsBar(
            current = state.page - 1,
            total = total,
            isDone = { topic.cards[it].id in readIds },
            done = state.finishing,
            modifier = Modifier.weight(1f),
        )
        CounterText(
            "${state.page} / $total · $percent %",
            widest = "$total / $total · 100 %",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = LabTheme.spacing.s),
        )
    }
}

/** Низ экрана — как в уроках: на стартовом экране — выход и «Начать», на карточке — стрелки; звезда посередине. */
@Composable
private fun CardsBottomBar(
    state: TheoryCardsScreenState,
    startLabel: String,
    hasNextTopic: Boolean,
    onOpenPart: () -> Unit,
    onPrimary: () -> Unit,
    feedback: @Composable () -> Unit,
) {
    if (state.isIntro) {
        StartPageBar("К темам", startLabel, onBack = onOpenPart, onStart = onPrimary, feedback = feedback)
    } else {
        CardPageBar(state::back, onPrimary, NextKind.of(state.isLast, hasNextTopic), feedback = feedback)
    }
}
