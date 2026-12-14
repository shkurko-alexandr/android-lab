package shkurko.lab.coroutines.lessons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.conceptIndex
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.menu.MenuCard
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/** Экраны справочника — свои экраны курса ([Route.CourseScreen]); спека — docs/product/specs/reference.md. */
object ReferenceRoutes {
    val Root = Route.CourseScreen("reference")
    val Concepts = Route.CourseScreen("reference/concepts")
    val Experiments = Route.CourseScreen("reference/experiments")
    val Shortcuts = Route.CourseScreen("reference/shortcuts")
}

/**
 * Справочник: понятия и опыты со ссылкой на урок (собраны из уроков) и сокращения курса.
 */
@Composable
fun LabShellScope.ReferenceScreen(modifier: Modifier = Modifier) {
    val concepts = remember { conceptIndex(lessons).size }
    val experiments = lessons.sumOf { it.topic.experimentIds.size }
    val items = listOf(
        ReferenceItem(
            "Понятия",
            "${plural(concepts, "понятие", "понятия", "понятий")} — и урок, где каждое объяснено",
            LabIcons.List,
        ) { nav.open(ReferenceRoutes.Concepts) },
        ReferenceItem(
            "Опыты",
            "${plural(experiments, "опыт", "опыта", "опытов")} по урокам — открыть и запустить",
            LabIcons.Play,
        ) { nav.open(ReferenceRoutes.Experiments) },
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

/** Отступы списка экрана справочника — как у списков уроков. */
internal fun listPadding() = PaddingValues(
    start = LabTheme.spacing.screen,
    end = LabTheme.spacing.screen,
    bottom = LabTheme.spacing.xl,
)
