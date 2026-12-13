package shkurko.lab.kit.shell

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.lerp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.component.MenuProgress
import shkurko.lab.kit.designsystem.component.MenuResume
import shkurko.lab.kit.designsystem.component.NightThemeButton
import shkurko.lab.kit.designsystem.component.ProgressWords
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.theory.ResumePlace
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.percent
import shkurko.lab.kit.theory.readCount
import shkurko.lab.kit.theory.resumePlace

/**
 * Главный экран курса: название с версией, [before] — разделы курса над теорией (например, «Уроки»), теория
 * ([Theory.title]), [more] — разделы под ней. Внизу — поиск по курсу и мелкими строками очередь отзывов и имя для них.
 * Скрытый сброс всего прогресса — удержание названия 6 секунд ([holdToConfirm]): теория и оценки — здесь,
 * свой прогресс курса (уроки) — [onResetProgress].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabShellScope.LabHomeScreen(
    title: String,
    theory: Theory,
    /** Что в теории — одной короткой строкой («Карточки по Jetpack Compose»), до ~26 символов: на 393 dp длиннее
     *  переносится. */
    theoryHint: String,
    /** Название плашкой, как версия: фон и цвет текста из темы курса; не задан — обычный текст. */
    modifier: Modifier = Modifier,
    titleColor: Color = Color.Unspecified,
    titleContentColor: Color = Color.Unspecified,
    theoryIcon: Painter = LabIcons.Book,
    onResetProgress: () -> Unit = {},
    before: LazyListScope.() -> Unit = {},
    more: LazyListScope.() -> Unit = {},
) {
    val readIds by services.readProgress.readIds.collectAsStateWithLifecycle()
    val userName by services.feedbackUser.name.collectAsStateWithLifecycle()
    val lastTopicId by services.readProgress.lastTopicId.collectAsStateWithLifecycle()
    val resumePlace = remember(theory, readIds, lastTopicId) {
        theory.resumePlace(readIds, lastTopicId, services.readProgress::lastCard)
    }
    val readCount = theory.topics.sumOf { it.readCount(readIds) }

    // Шапка сворачивается прокруткой, как большая панель Material: сначала сжимается она, потом едет список.
    // collapsedFraction (0 — развёрнута, 1 — свёрнута) плавно меняет всё в шапке сразу.
    val collapse = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(collapse.nestedScrollConnection),
        topBar = {
            HomeTopBar(collapse.state, title, titleColor, titleContentColor) {
                services.readProgress.resetAll()
                forgetAllFeedback()
                onResetProgress()
            }
        },
        // поиск — внизу: до него достаёт большой палец; с фоном — плитки при прокрутке уходят под него.
        // Под ним мелкие строки: нужны редко и не должны путаться с разделами курса
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.navigationBarsPadding()) {
                    SearchLine(onClick = { nav.open(Route.Search) })
                    FeedbackQueueLine()
                    UserNameLine(userName)
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = LabTheme.spacing.screen,
                end = LabTheme.spacing.screen,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + LabTheme.spacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            before()
            item {
                MenuCard(
                    title = theory.title,
                    subtitle = theoryHint,
                    progress = MenuProgress.of(readCount, theory.cardCount, theory.percent(readIds), cardWords),
                    leading = {
                        Icon(theoryIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = { nav.open(Route.Theory) },
                    resume = resumePlace?.let { place ->
                        MenuResume(theory.resumeLabel(place)) { openTheory(theory, place) }
                    },
                )
            }
            more()
        }
    }
}

/** Где остановился — «Каверзные вопросы · Корутины»: с разделом, потому что имена тем в разделах повторяются. */
internal fun Theory.resumeLabel(place: ResumePlace): String = "${partOf(place.topic).title} · ${place.topic.title}"

/** Сразу на место чтения; под ним — раздел и список разделов, как если бы дошёл сам: «назад» ведёт туда. */
private fun LabShellScope.openTheory(theory: Theory, place: ResumePlace) {
    nav.open(Route.Theory)
    nav.showTopic(theory.partRoute(place.topic), theory.topicRoute(place.topic, place.card))
}

/** Вход в поиск — вид поля, но по нажатию открывается экран поиска: ввод и выдача там. */
@Composable
private fun SearchLine(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = LabTheme.spacing.screen)
            .padding(top = LabTheme.spacing.s),
    ) {
        Row(
            Modifier.padding(LabTheme.spacing.l),
            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(LabIcons.Search, contentDescription = null)
            Text("Найти в курсе", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Имя для отзывов — мелкой строкой у нижнего края, чтобы не путалось с разделами курса. */
@Composable
private fun LabShellScope.UserNameLine(userName: String) {
    TextButton(onClick = editUserName, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (userName.isBlank()) {
                "Отзывы анонимные · Указать имя"
            } else {
                "Отзывы подписаны: $userName · Изменить"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Шапка главного. Развёрнута: слева название и под ним плашка версии, справа плитка ночной темы на их высоту.
 * Свёрнута: строка высотой с панель Material — название и значок луны. Между ними — плавно по
 * [TopAppBarState.collapsedFraction]: версия бледнеет и складывается, название уменьшается,
 * плитка теряет фон и подпись. Версия — плашкой: сразу видно, обновилось ли приложение,
 * и понятно, что её можно нажать — проверить обновления (если сервер задан).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabShellScope.HomeTopBar(
    state: TopAppBarState,
    title: String,
    titleColor: Color,
    titleContentColor: Color,
    onResetAll: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val holdToast = remember { SingleToast() }
    val buildToast = remember { SingleToast() }
    val resetAll by rememberUpdatedState(onResetAll)
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    val fraction = state.collapsedFraction
    val colors = MaterialTheme.colorScheme
    Surface(color = lerp(colors.surface, colors.surfaceContainer, fraction)) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .height(IntrinsicSize.Min)
                // справа: развёрнута — плитка по краю экрана, свёрнута — луна там же, где «⋮» на экранах теории
                .padding(
                    start = LabTheme.spacing.screen,
                    end = lerp(LabTheme.spacing.screen, LabTheme.spacing.xs, fraction),
                ),
            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            Column(Modifier.weight(1f)) {
                // строка названия — всегда высотой со свёрнутую панель; меняется только шрифт
                // без ряби и подписи: сброс скрытый, о нём знает владелец; результат видно по плиткам
                Box(
                    Modifier.height(COLLAPSED_HEIGHT).pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                val hold = scope.launch {
                                    holdToConfirm(
                                        RESET_HOLD_SECONDS,
                                        onTick = { holdToast.show(context, "Удерживайте для сброса прогресса: $it") },
                                    ) {
                                        holdToast.show(context, "Прогресс сброшен")
                                        resetAll()
                                    }
                                }
                                tryAwaitRelease()
                                if (hold.isActive) {
                                    hold.cancel()
                                    holdToast.cancel()
                                }
                            },
                        )
                    },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    TitleBadge(
                        title,
                        titleColor,
                        titleContentColor,
                        lerp(MaterialTheme.typography.headlineSmall, MaterialTheme.typography.titleLarge, fraction),
                    )
                }
                // Версия: её высота — то, на сколько шапка сворачивается. Складывается и бледнеет быстрее,
                // чем едет: к середине прокрутки её уже не видно.
                Box(
                    Modifier
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            // полная высота, без предела от ряда: ряд уже учёл свёрнутую часть, и с пределом
                            // граница сворачивания уменьшалась бы вслед за шапкой — прокрутка не доходила до списка
                            val placeable = measurable.measure(
                                constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity),
                            )
                            state.heightOffsetLimit = -placeable.height.toFloat()
                            val height = (placeable.height + state.heightOffset).roundToInt().coerceAtLeast(0)
                            layout(placeable.width, height) { placeable.place(0, 0) }
                        }
                        .graphicsLayer { alpha = (1 - 2 * fraction).coerceIn(0f, 1f) }
                        .padding(bottom = LabTheme.spacing.l),
                ) {
                    // без невидимого запаса до 48 dp: иначе блок выше видимой плашки
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
                        ) {
                            Plaque(
                                services.buildInfo.versionName,
                                enabled = services.updater.enabled,
                                onClick = { scope.launch { services.updater.check(manual = true) } },
                            )
                            buildLabel(services.buildInfo)?.let { build ->
                                val built = buildTimeLabel(services.buildInfo.buildTime)
                                Plaque(
                                    build,
                                    enabled = built != null,
                                    onClick = { buildToast.show(context, built.orEmpty()) },
                                )
                            }
                        }
                    }
                }
            }
            // днём выбирать нечего: палитры только у тёмной темы
            if (isSystemInDarkTheme()) {
                NightThemeButton(
                    current = night,
                    onSelect = services.themeSettings::setNight,
                    collapse = fraction,
                    // развёрнута — вровень с названием и версией, свёрнута — 48 dp, как кнопка-значок
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = lerp(LabTheme.spacing.l, LabTheme.spacing.s, fraction)),
                )
            }
        }
    }
}

/** Название курса — плашкой цвета курса (если задан) или обычным текстом. */
@Composable
private fun TitleBadge(title: String, titleColor: Color, titleContentColor: Color, style: TextStyle) {
    if (titleColor == Color.Unspecified) {
        Text(title, style = style)
    } else {
        Surface(shape = MaterialTheme.shapes.small, color = titleColor, contentColor = titleContentColor) {
            Text(title, style = style, modifier = Modifier.padding(horizontal = LabTheme.spacing.s))
        }
    }
}

/** «из 101 карточки», «из 182 карточек» — без единицы непонятно, сколько чего. */
private val cardWords = ProgressWords(
    partial = "Прочитано",
    complete = "Прочитаны все",
    of = { plural(it, "карточки", "карточек", "карточек") },
    all = { plural(it, "карточка", "карточки", "карточек") },
)

/** Плашка шапки: версия или сборка. */
@Composable
private fun Plaque(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.xs),
        )
    }
}

/** «сборка 158» — только в debug: тестировщикам на release номер не нужен; у сборки из IDE номера нет. */
internal fun buildLabel(info: LabBuildInfo): String? =
    if (info.debug && info.buildNumber > 0) "сборка ${info.buildNumber}" else null

/** Тост, который заменяет прошлый: частые нажатия не копят очередь тостов. */
private class SingleToast {
    private var shown: Toast? = null

    fun show(context: Context, text: String) {
        shown?.cancel()
        shown = Toast.makeText(context, text, Toast.LENGTH_SHORT).apply { show() }
    }

    fun cancel() {
        shown?.cancel()
        shown = null
    }
}

/** Сколько держать палец на названии, чтобы сбросить весь прогресс: случайное касание не должно его стереть. */
private const val RESET_HOLD_SECONDS = 6

/** «2026.11.23 20:12» — по часам телефона; у сборки из IDE времени нет. */
internal fun buildTimeLabel(buildTime: Long, zone: ZoneId = ZoneId.systemDefault()): String? =
    if (buildTime > 0) {
        BUILD_TIME_FORMAT.format(Instant.ofEpochSecond(buildTime).atZone(zone))
    } else {
        null
    }

private val BUILD_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")

/** Высота свёрнутой шапки — как у верхней панели Material. */
private val COLLAPSED_HEIGHT = 64.dp
