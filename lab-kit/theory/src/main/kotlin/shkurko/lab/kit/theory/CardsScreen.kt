package shkurko.lab.kit.theory

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.CodeBlock
import shkurko.lab.kit.designsystem.component.CodeTone
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.PathTitle
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Карточки одной темы: по одной на экран, листаются тапом по краю или кнопками.
 * Страница 0 — стартовый экран темы (о чём она и какие карточки), карточка `i` — страница `i + 1`.
 *
 * @param initialCard с какой карточки открыть тему (переход из поиска); null — со стартового экрана.
 * @param onOpenPart переход по крошке раздела; обычно это «назад», но из поиска — к темам раздела.
 * @param onOpenTopic переход к следующей непройденной теме с последней карточки.
 * @param onFeedback отзыв о текущей карточке (модуль :feedback подключает :app); null — кнопки нет.
 * @param ratings по id карточки — средняя оценка последнего отзыва (0 — отзыв без оценок): её показывает кнопка.
 * @param draftIds карточки с сохранённым, но ещё не отправленным отзывом.
 * @param onLeaveCard ушли с карточки (на другую или с экрана) — тут отправляется её черновик отзыва.
 * @param lessonTitle название урока по номеру (для ссылок на уроки).
 * @param availableLessons номера готовых уроков — на них карточка даёт перейти.
 *   Оба приходят из :app, чтобы модуль теории не зависел от модуля уроков.
 */
@Composable
fun CardsScreen(
    theory: Theory,
    topic: TheoryTopic,
    progress: ReadProgress,
    lessonTitle: (Int) -> String?,
    availableLessons: Set<Int>,
    onBack: () -> Unit,
    onOpenLesson: (Int) -> Unit,
    initialCard: Int? = null,
    onOpenPart: () -> Unit = onBack,
    onOpenTopic: (TheoryTopic) -> Unit = {},
    onFeedback: ((TheoryCard) -> Unit)? = null,
    ratings: Map<String, Double> = emptyMap(),
    draftIds: Set<String> = emptySet(),
    onLeaveCard: (TheoryCard) -> Unit = {},
) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    // Карточка `i` — страница `i + 1`: на странице 0 стартовый экран темы.
    // Тема всегда открывается с него — напомнить, о чём она и где ты в ней; из поиска — сразу на карточку.
    val pager = rememberPagerState(initialPage = initialCard?.plus(1) ?: 0, pageCount = { topic.cards.size + 1 })
    val scope = rememberCoroutineScope()
    var confirmReset by remember { mutableStateOf(false) }
    // тема закончена: полоса вверху на миг зеленеет, потом — следующая тема
    var finishing by remember { mutableStateOf(false) }

    // что на странице: 0 — стартовый экран (на него тоже можно оставить отзыв), дальше — карточки
    val introCard = remember(topic) { theory.introCard(topic) }
    val pageCard: (Int) -> TheoryCard = { page -> if (page == 0) introCard else topic.cards[page - 1] }
    // эффекты ниже живут дольше одной recomposition — берём свежую лямбду
    val leaveCard by rememberUpdatedState(onLeaveCard)
    // Прочитана — карточка, которую открыли: одно правило для заголовка, галочек и списков тем.
    // Где остановился, хранится отдельно (lastCard) — туда ведёт «Продолжить».
    // Вопрос из «Каверзных» засчитывается только по «Показать ответ» (см. TheoryCardView).
    val markRead: (TheoryCard) -> Unit = { if (it.question == null) progress.markRead(it) }
    // Корутина экрана: snapshotFlow превращает состояние Compose во Flow.
    // currentPage, а не settledPage: при быстрых нажатиях «Далее» пейджер не останавливается
    // на промежуточных карточках, и settledPage их бы пропустил.
    LaunchedEffect(pager, topic) {
        var previous = pager.currentPage
        snapshotFlow { pager.currentPage }.collect { page ->
            if (page > 0) {
                // открытая карточка и те, что пролистали «Далее» по пути к ней (быстрые нажатия snapshotFlow
                // может склеить); прыжок со стартового экрана промежуточных не засчитывает
                val from = if (page > previous && previous >= 1) previous else page
                topic.cards.subList(from - 1, page).forEach(markRead)
                progress.setLastCard(topic, topic.cards[page - 1])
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
        titleContent = {
            // «Раздел › Тема» без «Теории»: к ней ведёт крошка раздела, а с раздела — его заголовок
            val part = theory.partOf(topic)
            PathTitle(
                listOf(Crumb(part.title, onOpenPart)),
                topic.title,
                percent = topic.readCount(readIds) * 100 / topic.cards.size,
                pathExtra = { TopicDots(part, topic, readIds, Modifier.padding(start = LabTheme.spacing.s)) },
            )
        },
        onBack = onBack,
        actions = {
            IconButton(onClick = { confirmReset = true }) {
                Icon(LabIcons.Restart, contentDescription = "Сбросить прогресс темы")
            }
        },
    ) { padding ->
        val toPage: (Int) -> Unit = { page ->
            if (page in 0..topic.cards.size) scope.launch { pager.animateScrollToPage(page) }
        }
        // со стартового экрана — сразу, без прокрутки через промежуточные карточки
        val jumpTo: (Int) -> Unit = { page -> scope.launch { pager.scrollToPage(page) } }
        // со стартового экрана: тема начата — туда, где остановился (а если это не запомнено — на первую
        // непрочитанную); новая или пройденная — на первую карточку.
        // Жест ниже запоминает лямбды один раз на тему — поэтому прогресс берём свежий, а не readIds.
        val start: () -> Unit = {
            val read = progress.readIds.value
            val last = topic.cards.indexOfFirst { it.id == progress.lastCard(topic) }
            val target = when {
                topic.isDone(read) -> 0
                last >= 0 -> last
                else -> topic.cards.indexOfFirst { it.id !in read }.coerceAtLeast(0)
            }
            jumpTo(target + 1)
        }
        val intro = pager.currentPage == 0
        // действие стартового экрана — и на кнопке, и в подсказке «Нажми, чтобы …»
        val startAction = when {
            topic.isDone(readIds) -> "Повторить"
            topic.readCount(readIds) > 0 -> "Продолжить"
            else -> "Начать"
        }
        val last = pager.currentPage == topic.cards.size
        // на последней карточке — к следующей непройденной теме; всё прочитано — к списку тем
        val next = if (last) theory.nextUnreadTopic(topic, readIds) else null
        val finish: () -> Unit = {
            if (!finishing) {
                finishing = true
                scope.launch {
                    delay(FINISH_FLASH_MS)
                    theory.nextUnreadTopic(topic, progress.readIds.value)?.let(onOpenTopic) ?: onBack()
                }
            }
        }
        Column(Modifier.padding(padding).fillMaxSize()) {
            // Где я в теме: шаги (или полоса, если карточек много) и "5 / 19" справа
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopicSteps(
                    current = pager.currentPage - 1,
                    total = topic.cards.size,
                    done = finishing,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${pager.currentPage} / ${topic.cards.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = LabTheme.spacing.s),
                )
            }
            // Листание как в читалке: свайп выключен, тап по левому или правому краю карточки — назад/вперёд.
            // На стартовом экране тап где угодно, кроме левого края, открывает карточки.
            // Ссылки на уроки внутри карточки забирают тап себе, поэтому продолжают работать.
            HorizontalPager(
                state = pager,
                userScrollEnabled = false,
                contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.m),
                pageSpacing = LabTheme.spacing.s,
                modifier = Modifier.weight(1f).pointerInput(topic) {
                    detectTapGestures { tap ->
                        when {
                            tap.x < size.width * 0.25f -> toPage(pager.currentPage - 1)

                            pager.currentPage == 0 -> start()

                            tap.x > size.width * 0.75f ->
                                if (pager.currentPage == topic.cards.size) finish() else toPage(pager.currentPage + 1)
                        }
                    }
                },
            ) { page ->
                if (page == 0) {
                    TopicIntro(theory, topic, readIds, startAction, onStart = start, onOpenCard = { jumpTo(it + 1) })
                } else {
                    TheoryCardView(
                        topic.cards[page - 1],
                        lessonTitle,
                        availableLessons,
                        onOpenLesson,
                        progress::markRead,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen, vertical = LabTheme.spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // на стартовом экране — выйти из темы: так можно прервать чтение
                TextButton(
                    onClick = { if (intro) onOpenPart() else toPage(pager.currentPage - 1) },
                    contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
                ) {
                    Icon(LabIcons.ChevronLeft, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(if (intro) "К темам" else "Назад")
                }
                // Отзыв — в нижнем ряду между кнопками: на виду, и карточке остаётся больше места
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (onFeedback != null) {
                        val card = pageCard(pager.currentPage)
                        val rating = ratings[card.id]
                        TextButton(
                            onClick = { onFeedback(card) },
                            contentPadding = ButtonDefaults.TextButtonWithIconContentPadding,
                        ) {
                            Icon(LabIcons.Star, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                            Text(
                                when {
                                    card.id in draftIds -> "Сохранено"
                                    rating == null -> "Оценить"
                                    rating == 0.0 -> "Оценено"
                                    else -> "Оценка " + "%.1f".format(rating).removeSuffix(",0").removeSuffix(".0")
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        when {
                            intro -> start()
                            last -> finish()
                            else -> toPage(pager.currentPage + 1)
                        }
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
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Сбросить прогресс темы?") },
            text = { Text("Карточки темы \"${topic.title}\" снова станут непрочитанными.") },
            confirmButton = {
                TextButton(onClick = {
                    progress.reset(topic)
                    confirmReset = false
                    scope.launch { pager.scrollToPage(0) }
                }) { Text("Сбросить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Отмена") }
            },
        )
    }
}

/**
 * Стартовый экран темы: зачем она и какие в ней карточки. У первой темы раздела сверху — ещё и о разделе,
 * чтобы при входе в новый раздел было видно, куда попал. Любой тап, и по списку тоже, — «Продолжить»:
 * строки во всю ширину ловили случайные тапы и уводили не туда. Долгое нажатие на строку открывает
 * эту карточку (так её открывает и tools/emulator/goto.sh).
 */
@Composable
private fun TopicIntro(
    theory: Theory,
    topic: TheoryTopic,
    readIds: Set<String>,
    startAction: String,
    onStart: () -> Unit,
    onOpenCard: (Int) -> Unit,
) {
    val part = theory.partOf(topic)
    // свой фон — чтобы стартовый экран сразу отличался от карточек
    val content = MaterialTheme.colorScheme.onPrimaryContainer
    val muted = content.copy(alpha = 0.72f)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = content,
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        // содержимое прокручивается, а подсказка «Нажми, чтобы начать» прижата к низу блока
        Column(Modifier.fillMaxSize().padding(LabTheme.spacing.l + LabTheme.spacing.xs)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
            ) {
                if (part.topics.first() == topic) {
                    Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
                        Text(
                            "Раздел " + (theory.parts.indexOf(part) + 1) + " · " + part.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            (part.about ?: part.subtitle).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodyMedium,
                            color = muted,
                        )
                    }
                    HorizontalDivider(color = content.copy(alpha = 0.2f))
                }
                Column {
                    Text(
                        "Тема " + (part.topics.indexOf(topic) + 1) + " из " + part.topics.size,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(topic.title, style = MaterialTheme.typography.headlineSmall)
                }
                ParagraphText((topic.about ?: topic.subtitle).replaceFirstChar { it.uppercase() })
                Column {
                    Text(
                        "Карточки",
                        style = MaterialTheme.typography.labelLarge,
                        color = muted,
                    )
                    topic.cards.forEachIndexed { index, card ->
                        val read = card.id in readIds
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .pointerInput(index) {
                                    detectTapGestures(onTap = { onStart() }, onLongPress = { onOpenCard(index) })
                                }
                                .padding(vertical = LabTheme.spacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                if (read) LabIcons.CheckCircle else LabIcons.ChevronRight,
                                contentDescription = if (read) "Прочитано" else null,
                                tint = if (read) LabTheme.colors.running else muted,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                card.title,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = LabTheme.spacing.s),
                            )
                        }
                    }
                }
            }
            Text(
                "Нажми, чтобы " + startAction.lowercase(),
                style = MaterialTheme.typography.labelLarge,
                color = muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = LabTheme.spacing.m),
            )
        }
    }
}

/** Одна карточка: заголовок → подзаголовок → суть → аналогия → код («плохо / так лучше») → уроки. */
@Composable
private fun TheoryCardView(
    card: TheoryCard,
    lessonTitle: (Int) -> String?,
    availableLessons: Set<Int>,
    onOpenLesson: (Int) -> Unit,
    onAnswerShown: (TheoryCard) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Прокрутка — только страховка для маленьких экранов: карточки рассчитаны на один экран.
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(LabTheme.spacing.l + LabTheme.spacing.xs),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
        ) {
            Column {
                Text(card.title, style = MaterialTheme.typography.headlineSmall)
                card.subtitle?.let {
                    Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            // каверзный вопрос: сначала вопрос и код, ответ — по кнопке, чтобы успеть подумать
            var answerShown by rememberSaveable(card.id) { mutableStateOf(card.question == null) }
            card.question?.let { Paragraphs(it) }
            if (card.question != null) card.code?.let { CodeBlock(it) }
            if (!answerShown) {
                FilledTonalButton(
                    onClick = {
                        answerShown = true
                        onAnswerShown(card)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Показать ответ")
                }
                return@Column
            }
            // ответ отделён от вопроса чертой с подписью
            if (card.question != null) {
                Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
                    HorizontalDivider()
                    Text(
                        "Ответ",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Paragraphs(card.definition)
            Analogy(card.analogy)
            if (card.question == null) card.code?.let { CodeBlock(it) }
            card.bad?.let { CodeBlock(it, label = "Плохо", tone = CodeTone.Bad) }
            card.good?.let { CodeBlock(it, label = "Так лучше", tone = CodeTone.Good) }
            if (card.lessons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                    Text(
                        "Где посмотреть вживую",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    card.lessons.forEach { link ->
                        LessonLinkItem(link, lessonTitle(link.number), available = link.number in availableLessons) {
                            onOpenLesson(link.number)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Текст карточки: каждая строка — отдельный абзац.
 * Строки «• …» и «1. …» — пункты списка: маркер стоит отдельно, текст пункта — колонкой справа от него.
 * Иначе выравнивание по ширине растягивает и пробел после маркера.
 */
@Composable
private fun Paragraphs(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        text.lines().forEach { line ->
            val marker = listMarker.find(line)?.value
            if (marker == null) {
                ParagraphText(line)
            } else {
                Row {
                    Text(
                        marker.trimEnd(),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.width(markerWidth),
                    )
                    ParagraphText(line.removePrefix(marker), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ParagraphText(text: String, modifier: Modifier = Modifier) {
    Text(
        withCode(text),
        // по ширине + переносы слов: без переносов между словами остаются дыры
        style = MaterialTheme.typography.bodyLarge.copy(
            hyphens = Hyphens.Auto,
            localeList = LocaleList("ru"), // русские правила переносов при любом языке телефона
            lineBreak = LineBreak.Paragraph,
        ),
        textAlign = TextAlign.Justify,
        modifier = modifier,
    )
}

/** Сколько длится зелёная вспышка полосы в конце темы, прежде чем откроется следующая. */
private const val FINISH_FLASH_MS = 600L

private val listMarker = Regex("""^(• |\d+\. )""")
private val markerWidth = 18.dp

/**
 * Где тема в разделе: точка на каждую тему. Пройденные — залиты, текущая — кольцом, остальные — серые.
 * Видно, сколько осталось до конца раздела.
 */
@Composable
private fun TopicDots(part: TheoryPart, current: TheoryTopic, readIds: Set<String>, modifier: Modifier = Modifier) {
    val number = part.topics.indexOf(current) + 1
    Row(
        modifier.semantics { contentDescription = "Тема " + number + " из " + part.topics.size },
        horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        part.topics.forEach { topic ->
            val primary = MaterialTheme.colorScheme.primary
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .then(
                        when {
                            topic == current -> Modifier.border(2.dp, primary, CircleShape)
                            topic.isDone(readIds) -> Modifier.background(primary)
                            else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        },
                    ),
            )
        }
    }
}

/**
 * Позиция в теме: отдельные шаги с разрывами, а если карточек больше 20 — сплошная полоса.
 * [done] — тема закончена: всё заполняется цветом «готово».
 */
@Composable
private fun TopicSteps(current: Int, total: Int, done: Boolean, modifier: Modifier = Modifier) {
    val fill by animateColorAsState(
        if (done) LabTheme.colors.running else MaterialTheme.colorScheme.primary,
        animationSpec = tween(FINISH_FLASH_MS.toInt() / 2),
        label = "steps",
    )
    if (total > 20) {
        LinearProgressIndicator(
            progress = { if (done) 1f else (current + 1f) / total },
            color = fill,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
            modifier = modifier,
        )
        return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(total) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        if (done || i <= current) fill else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ),
            )
        }
    }
}

/**
 * Разметка текста карточки, сами знаки не видны:
 * - `обратные кавычки` — код: моноширинный шрифт акцентного цвета;
 * - **двойные звёздочки** — главная мысль жирным (редко, чтобы не перегружать).
 */
@Composable
private fun withCode(text: String): AnnotatedString {
    val code = SpanStyle(
        fontFamily = LabTheme.codeTypography.code.fontFamily,
        color = MaterialTheme.colorScheme.primary,
    )
    val bold = SpanStyle(fontWeight = FontWeight.SemiBold)
    return buildAnnotatedString {
        text.split("**").forEachIndexed { b, chunk ->
            if (b % 2 == 1) pushStyle(bold)
            chunk.split('`').forEachIndexed { i, part ->
                if (i % 2 == 1) withStyle(code) { append(part) } else append(part)
            }
            if (b % 2 == 1) pop()
        }
    }
}

@Composable
private fun Analogy(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(LabTheme.spacing.m), verticalAlignment = Alignment.CenterVertically) {
            Icon(LabIcons.Lightbulb, contentDescription = "Аналогия", modifier = Modifier.size(20.dp))
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
    }
}

/**
 * Ссылка на урок: «Урок 4 — на что смотреть». Название урока — в подсказке для доступности,
 * чтобы не тратить на него строку. Неготовый урок показан, но не нажимается.
 */
@Composable
private fun LessonLinkItem(link: LessonLink, lessonTitle: String?, available: Boolean, onClick: () -> Unit) {
    val accent = if (available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val text = buildAnnotatedString {
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) {
            append("Урок ${link.number}")
            if (!available) append(" · скоро")
        }
        append(" — ")
        append(link.focus)
    }
    Surface(
        onClick = onClick,
        enabled = available,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Урок ${link.number}. ${lessonTitle.orEmpty()}" },
    ) {
        Row(
            Modifier.padding(horizontal = LabTheme.spacing.m, vertical = LabTheme.spacing.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (available) {
                Icon(
                    LabIcons.ChevronRight,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(start = LabTheme.spacing.xs),
                )
            }
        }
    }
}
