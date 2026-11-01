package shkurko.lab.kit.theory

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.StepsBar
import shkurko.lab.kit.designsystem.component.isForwardTap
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
 * @param onFeedback отзыв о текущей карточке (модуль :feedback подключает :app); null — кнопки нет.
 * @param ratings по id карточки — средняя оценка последнего отзыва (0 — отзыв без оценок): её показывает кнопка.
 * @param draftRatings черновики отзывов, ещё не отправленные: id карточки → средняя оценка (0 — только комментарий).
 * @param onLeaveCard ушли с карточки (на другую или с экрана) — тут отправляется её черновик отзыва.
 * @param onHome сразу на главный экран — домик в верхней панели; null — домика нет.
 * @param nightPalette текущая ночная тема — пункт меню «⋮» (только в тёмной теме); null — пункта нет.
 * @param experiments уроки курса — для ссылок «Где посмотреть вживую».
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
    onFeedback: ((TheoryCard) -> Unit)? = null,
    ratings: Map<String, Double> = emptyMap(),
    draftRatings: Map<String, Double> = emptyMap(),
    onLeaveCard: (TheoryCard) -> Unit = {},
    onHome: (() -> Unit)? = null,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    // Правила чтения темы (что открыть, что засчитать, куда ведут тапы) — в TheoryTopicReader, тут только экран
    val reader = remember(topic) { TheoryTopicReader(topic) }
    val pager = rememberPagerState(initialPage = reader.initialPage(initialCard), pageCount = { reader.lastPage + 1 })
    val scope = rememberCoroutineScope()
    var confirmReset by remember { mutableStateOf(false) }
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
    MarkReadWhileReading(pager, topic, reader, progress) { onLeaveCard(pageCard(it)) }

    LabScaffold(
        modifier = modifier,
        overline = { TopicOverline(state.isIntro, theory, theory.partOf(topic), topic, readIds, onOpenPart) },
        titleContent = { TopicName(state.isIntro, theory.partOf(topic), topic) },
        onBack = onBack,
        // Вспомогательные действия — только тут, не на карточке: домик нужен часто и на виду, остальное — в «⋮»
        actions = {
            if (onHome != null) HomeAction(onHome)
            OverflowMenu(nightPalette, onNightPalette, "Сбросить прогресс темы", onReset = { confirmReset = true })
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
                contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.m),
                pageSpacing = LabTheme.spacing.s,
                modifier = Modifier.weight(1f).nestedScroll(edgeSwipe).pointerInput(topic) {
                    detectTapGestures { tap -> onTap(tap.x / size.width) }
                },
            ) { page ->
                if (page == 0) {
                    TopicIntro(theory, topic, readIds)
                } else {
                    TheoryCardView(topic.cards[page - 1], experiments, onOpenExperiments, progress::markRead)
                }
            }
            CardsBottomBar(
                state = state,
                startLabel = reader.startAction(readIds).label,
                hasNextTopic = theory.nextTopic(topic) != null,
                onOpenPart = onOpenPart,
                onPrimary = { state.primary(readIds, progress.lastCard(topic)) },
                feedback = onFeedback?.let { open ->
                    {
                        val card = pageCard(state.page)
                        FeedbackButton(draft = draftRatings[card.id], sent = ratings[card.id]) { open(card) }
                    }
                },
            )
        }
    }

    if (confirmReset) {
        ResetProgressDialog(
            what = "темы",
            title = topic.title,
            onReset = {
                progress.reset(topic)
                state.restart()
            },
            onDismiss = { confirmReset = false },
        )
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

/**
 * Чтение темы: пролистанные карточки засчитываются, место запоминается. Корутина экрана: snapshotFlow превращает
 * состояние Compose во Flow. currentPage, а не settledPage: при быстрых нажатиях «Далее» пейджер не
 * останавливается на промежуточных карточках, и settledPage их бы пропустил. Ушли со страницы или с экрана —
 * [onLeave] (там отправляется черновик отзыва).
 */
@Composable
private fun MarkReadWhileReading(
    pager: PagerState,
    topic: TheoryTopic,
    reader: TheoryTopicReader,
    progress: ReadProgress,
    onLeave: (page: Int) -> Unit,
) {
    // эффекты ниже живут дольше одной recomposition — берём свежую лямбду
    val leave by rememberUpdatedState(onLeave)
    LaunchedEffect(pager, topic) {
        var previous = pager.currentPage
        snapshotFlow { pager.currentPage }.collect { page ->
            reader.cardsToMark(previous, page).forEach(progress::markRead)
            if (page > 0) {
                val place = reader.placeAfter(progress.lastCard(topic), page)
                progress.setLastCard(topic, topic.cards.first { it.id == place })
            }
            if (page != previous) leave(previous)
            previous = page
        }
    }
    DisposableEffect(topic) {
        onDispose { leave(pager.currentPage) }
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

/**
 * Три кнопки в ряд должны влезть в телефон шириной 393 dp рядом с длинной «Следующая тема»: поля ряда меньше
 * экранных (у текстовых кнопок свои отступы), у «Назад» нет стрелки. Отзыв ([feedback]) — между кнопками:
 * на виду, и карточке остаётся больше места.
 */
@Composable
private fun CardsBottomBar(
    state: TheoryCardsScreenState,
    startLabel: String,
    hasNextTopic: Boolean,
    onOpenPart: () -> Unit,
    onPrimary: () -> Unit,
    feedback: (@Composable () -> Unit)?,
) {
    val intro = state.isIntro
    val last = state.isLast
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // на стартовом экране — выйти из темы: так можно прервать чтение
        TextButton(onClick = { if (intro) onOpenPart() else state.back() }) {
            Text(if (intro) "К темам" else "Назад")
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { feedback?.invoke() }
        Button(
            onClick = onPrimary,
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            // на последней карточке — к следующей непройденной теме; всё прочитано — к списку тем
            Text(
                when {
                    intro -> startLabel
                    last && hasNextTopic -> "Следующая тема"
                    last -> "К темам"
                    else -> "Далее"
                },
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Icon(
                if (last && !hasNextTopic) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        }
    }
}
