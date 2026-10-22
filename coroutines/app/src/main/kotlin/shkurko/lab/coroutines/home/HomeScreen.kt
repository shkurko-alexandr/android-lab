package shkurko.lab.coroutines.home

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import shkurko.lab.coroutines.BuildConfig
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.plannedLessons
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.SectionHeader
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShellScope

/** Главный экран: «Справочник» — из lab-kit, ниже — уроки этого курса. */
@Composable
fun LabShellScope.HomeScreen() {
    LabHomeScreen(
        title = "Coroutines Lab",
        appVersion = BuildConfig.VERSION_NAME,
        theory = coroutinesTheory,
        theoryHint = "Карточки: многопоточность, корутины, Flow, практики, ошибки, тесты",
        // название плашкой цвета курса — отличить Coroutines Lab от Compose Lab с первого взгляда
        titleColor = LabTheme.colors.coroutinesBadge,
        titleContentColor = LabTheme.colors.onCoroutinesBadge,
    ) {
        item { SectionHeader("Часть I. Основы корутин") }
        items(allLessons, key = { it.number }) { lesson ->
            MenuCard(
                title = lesson.title,
                subtitle = lesson.summary,
                leading = { NumberBadge(lesson.number) },
            ) { nav.open("lesson/${lesson.number}") }
        }

        item { SectionHeader("Скоро") }
        items(plannedLessons) { lesson ->
            ListItem(
                headlineContent = { Text("${lesson.number}. ${lesson.title}") },
                leadingContent = { Icon(LabIcons.Schedule, contentDescription = null) },
                colors = ListItemDefaults.colors(
                    containerColor = Color.Transparent,
                    headlineColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    leadingIconColor = MaterialTheme.colorScheme.outline,
                ),
            )
        }
    }
}
