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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.FINISH_FLASH_MS
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PageTap
import shkurko.lab.kit.designsystem.component.StepsBar
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Карточки одной темы: по одной на экран, листаются тапом (левая треть — назад) или кнопками.
 * Страница 0 — стартовый экран темы (о чём она и какие карточки), карточка `i` — страница `i + 1`.
 *
 * @param initialCard с какой карточки открыть тему (переход из поиска); null — со стартового экрана.
 * @param onOpenPart переход по крошке раздела; обычно это «назад», но из поиска — к темам раздела.
 * @param onOpenTopic переход к следующей непройденной теме с последней карточки.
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
    initialCard: Int? = null,
    onOpenPart: () -> Unit = onBack,
    onOpenTopic: (TheoryTopic) -> Unit = {},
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
    // тема закончена: полоса вверху на миг зеленеет, потом — следующая тема
    var finishing by remember { mutableStateOf(false) }

    // что на странице: 0 — стартовый экран (на него тоже можно оставить отзыв), дальше — карточки
    val introCard = remember(topic) { theory.introCard(topic) }
    val pageCard: (Int) -> TheoryCard = { page -> reader.card(page) ?: introCard }
    // эффекты ниже живут дольше одной recomposition — берём свежую лямбду
    val leaveCard by rememberUpdatedState(onLeaveCard)
    // Корутина экрана: snapshotFlow превращает состояние Compose во Flow.
    // currentPage, а не settledPage: при быстрых нажатиях «Далее» пейджер не останавливается
    // на промежуточных карточках, и settledPage их бы пропустил.
    LaunchedEffect(pager, topic) {
        var previous = pager.currentPage
        snapshotFlow { pager.currentPage }.collect { page ->
            reader.cardsToMark(previous, page).forEach(progress::markRead)
            if (page > 0) {
                val place = reader.placeAfter(progress.lastCard(topic), page)
                progress.setLastCard(topic, topic.cards.first { it.id == place })
            }
            if (page != previous) leaveCard(pageCard(previous))
            previous = page
        }
    }
    // ушли с экрана темы — тоже уход с карточки
    DisposableEffect(topic) {
        onDispose { leaveCard(pageCard(pager.currentPage)) }
    }

    LabScaffold(
        overline = { TopicOverline(pager.currentPage == 0, theory, theory.partOf(topic), topic, readIds, onOpenPart) },
        titleContent = { TopicName(pager.currentPage == 0, theory.partOf(topic), topic) },
        onBack = onBack,
        // Вспомогательные действия — только тут, не на карточке: домик нужен часто и на виду, остальное — в «⋮»
        actions = {
            if (onHome != null) HomeAction(onHome)
            OverflowMenu(nightPalette, onNightPalette, "Сбросить прогресс темы", onReset = { confirmReset = true })
        },
    ) { padding ->
        val toPage: (Int) -> Unit = { page ->
            if (page in 0..reader.lastPage) scope.launch { pager.animateScrollToPage(page) }
        }
        // со стартового экрана — сразу, без прокрутки через промежуточные карточки
        val start: () -> Unit = {
            scope.launch { pager.scrollToPage(reader.startPage(readIds, progress.lastCard(topic))) }
        }
        val intro = pager.currentPage == 0
        val startAction = reader.startAction(readIds).label
        val last = pager.currentPage == reader.lastPage
        // на последней карточке — к следующей непройденной теме; всё прочитано — к списку тем
        val next = if (last) theory.nextTopic(topic) else null
        val finish: () -> Unit = {
            if (!finishing) {
                finishing = true
                scope.launch {
                    delay(FINISH_FLASH_MS)
                    theory.nextTopic(topic)?.let(onOpenTopic) ?: onBack()
                }
            }
        }
        val act: (PageTap) -> Unit = { action ->
            when (action) {
                PageTap.Back -> toPage(pager.currentPage - 1)
                PageTap.Start -> start()
                PageTap.Next -> toPage(pager.currentPage + 1)
                PageTap.Finish -> finish()
                PageTap.None -> Unit
            }
        }
        // жест создаётся один раз на тему — через rememberUpdatedState он видит свежие readIds и лямбды
        val onTap by rememberUpdatedState(act)
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Где я в теме: шаги (или полоса, если карточек много) и "5 / 19" справа — под заголовком.
            // На стартовом экране полоса невидима, но место держит: карта не меняет размер и экран не скачет.
            val stepsAlpha by animateFloatAsState(if (pager.currentPage == 0) 0f else 1f, label = "steps")
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LabTheme.spacing.screen)
                    .alpha(stepsAlpha),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepsBar(
                    current = pager.currentPage - 1,
                    total = topic.cards.size,
                    isDone = { topic.cards[it].id in readIds },
                    done = finishing,
                    modifier = Modifier.weight(1f),
                )
                val total = topic.cards.size
                CounterText(
                    "${pager.currentPage} / $total · ${reader.percent(readIds)} %",
                    widest = "$total / $total · 100 %",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = LabTheme.spacing.s),
                )
            }
            // Листание как в читалке: свайп выключен, тап по левой трети карточки — назад, по остальному — вперёд
            // (зоны — в TheoryTopicReader.tapAction). На стартовом экране тап правее левой трети открывает карточки.
            // Ссылки на уроки внутри карточки забирают тап себе, поэтому продолжают работать.
            HorizontalPager(
                state = pager,
                userScrollEnabled = false,
                contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.m),
                pageSpacing = LabTheme.spacing.s,
                modifier = Modifier.weight(1f).pointerInput(topic) {
                    detectTapGestures { tap -> onTap(reader.tapAction(tap.x / size.width, pager.currentPage)) }
                },
            ) { page ->
                if (page == 0) {
                    TopicIntro(theory, topic, readIds)
                } else {
                    TheoryCardView(
                        topic.cards[page - 1],
                        experiments,
                        onOpenExperiments,
                        progress::markRead,
                    )
                }
            }

            // Три кнопки в ряд должны влезть в телефон шириной 393 dp рядом с длинной «Следующая тема»:
            // поля ряда меньше экранных (у текстовых кнопок свои отступы), у «Назад» нет стрелки.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // на стартовом экране — выйти из темы: так можно прервать чтение
                TextButton(onClick = { if (intro) onOpenPart() else toPage(pager.currentPage - 1) }) {
                    Text(if (intro) "К темам" else "Назад")
                }
                // Отзыв — в нижнем ряду между кнопками: на виду, и карточке остаётся больше места
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (onFeedback != null) {
                        val card = pageCard(pager.currentPage)
                        FeedbackButton(draft = draftRatings[card.id], sent = ratings[card.id]) { onFeedback(card) }
                    }
                }
                Button(
                    onClick = {
                        act(
                            when {
                                intro -> PageTap.Start
                                last -> PageTap.Finish
                                else -> PageTap.Next
                            },
                        )
                    },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Text(
                        when {
                            intro -> startAction
                            next != null -> "Следующая тема"
                            last -> "К темам"
                            else -> "Далее"
                        },
                    )
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Icon(
                        if (last && next == null) LabIcons.CheckCircle else LabIcons.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                }
            }
        }
    }

    if (confirmReset) {
        ResetProgressDialog(
            what = "темы",
            title = topic.title,
            onReset = {
                progress.reset(topic)
                scope.launch { pager.scrollToPage(0) }
            },
            onDismiss = { confirmReset = false },
        )
    }
}
