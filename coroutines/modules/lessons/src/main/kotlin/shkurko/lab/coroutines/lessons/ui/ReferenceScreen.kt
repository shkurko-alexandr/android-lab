package shkurko.lab.coroutines.lessons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import shkurko.lab.coroutines.lessons.content.LessonCatalog
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.conceptIndex
import shkurko.lab.coroutines.theory.content.about.aboutTopic
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.theory.TheoryCardView

/** Экраны справочника — свои экраны курса ([Route.CourseScreen]); спека — docs/product/specs/reference.md. */
object ReferenceRoutes {
    val Root = Route.CourseScreen("reference")
    val Concepts = Route.CourseScreen("reference/concepts")
    val Experiments = Route.CourseScreen("reference/experiments")
    val About = Route.CourseScreen("about")
    val Shortcuts = Route.CourseScreen("reference/shortcuts")
}

/**
 * Справочник: всё со ссылкой на урок — понятия и опыты (собраны из уроков), каверзные вопросы (раздел «На практике»)
 * «О приложении» и сокращения курса.
 */
@Composable
fun LabShellScope.ReferenceScreen(modifier: Modifier = Modifier) {
    val concepts = conceptIndex(lessons).size
    val experiments = lessons.sumOf { it.topic.experimentIds.size }
    val tricky = coroutinesTheory.parts.indexOfFirst { it.id == TRICKY_PART }
    val items = listOf(
        ReferenceItem(
            "Понятия",
            "${plural(concepts, "понятие", "понятия", "понятий")} — и урок, где каждое объяснено",
            LabIcons.Search,
        ) { nav.open(ReferenceRoutes.Concepts) },
        ReferenceItem(
            "Опыты",
            "${plural(experiments, "опыт", "опыта", "опытов")} по урокам — открыть и запустить",
            LabIcons.Play,
        ) { nav.open(ReferenceRoutes.Experiments) },
        ReferenceItem(
            "Каверзные вопросы",
            "тонкие детали и вопросы для собеседования — необязательно",
            LabIcons.Lightbulb,
        ) { nav.open(Route.TheoryPart(tricky)) },
        ReferenceItem(
            "О приложении",
            "как устроен курс, отзывы и прогресс, версии библиотек",
            LabIcons.Book,
        ) { nav.open(ReferenceRoutes.About) },
        ReferenceItem(
            "Сокращения курса",
            "name, log и другие функции примеров — чем их заменить в настоящем коде",
            LabIcons.Code,
        ) { nav.open(ReferenceRoutes.Shortcuts) },
    )
    LabScaffold(title = "Справочник", modifier = modifier, onBack = nav::back) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = listPadding(),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            item {
                Text(
                    "Понятие ведёт в карточку урока, где оно объяснено, опыт — на его шаг в уроке.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LabTheme.spacing.s),
                )
            }
            items(items, key = { it.title }) { item ->
                MenuCard(
                    title = item.title,
                    subtitle = item.subtitle,
                    leading = { Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = item.onClick,
                )
            }
        }
    }
}

private class ReferenceItem(val title: String, val subtitle: String, val icon: Painter, val onClick: () -> Unit)

/** Код раздела «Каверзные вопросы» в теории курса. */
private const val TRICKY_PART = "tricky"

/**
 * «О приложении»: карточки листаются вбок, как в теории (карточка рассчитана на экран и прокручивается сама —
 * в общий вертикальный список её не положить); ссылки с них — в уроки.
 */
@Composable
fun LabShellScope.AboutScreen(modifier: Modifier = Modifier) {
    val pager = rememberPagerState { aboutTopic.cards.size }
    LabScaffold(
        title = "${aboutTopic.title} · ${pager.currentPage + 1} из ${pager.pageCount}",
        modifier = modifier,
        onBack = nav::back,
    ) { padding ->
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = LabTheme.spacing.screen),
            pageSpacing = LabTheme.spacing.s,
            modifier = Modifier.padding(padding).padding(bottom = LabTheme.spacing.l).fillMaxSize(),
        ) { page ->
            TheoryCardView(
                aboutTopic.cards[page],
                LessonCatalog,
                onOpenExperiments = { nav.open(Route.Lesson(it)) },
                onShowAnswer = {},
            )
        }
    }
}

/** Отступы списка экрана справочника — как у списков уроков. */
internal fun listPadding() = PaddingValues(
    start = LabTheme.spacing.screen,
    end = LabTheme.spacing.screen,
    bottom = LabTheme.spacing.xl,
)
