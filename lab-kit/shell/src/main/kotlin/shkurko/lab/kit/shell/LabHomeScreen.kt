package shkurko.lab.kit.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.component.MenuProgress
import shkurko.lab.kit.designsystem.component.MenuResume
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
    nav.open(theory.partRoute(place.topic))
    nav.open(theory.topicRoute(place.topic, place.card))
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

/** «из 101 карточки», «из 182 карточек» — без единицы непонятно, сколько чего. */
private val cardWords = ProgressWords(
    partial = "Прочитано",
    complete = "Прочитаны все",
    of = { plural(it, "карточки", "карточек", "карточек") },
    all = { plural(it, "карточка", "карточки", "карточек") },
)
