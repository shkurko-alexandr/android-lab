package shkurko.lab.coroutines.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.BuildConfig
import shkurko.lab.coroutines.designsystem.component.LabIcons
import shkurko.lab.coroutines.designsystem.component.LabScaffold
import shkurko.lab.coroutines.designsystem.component.NumberBadge
import shkurko.lab.coroutines.designsystem.component.SectionHeader
import shkurko.lab.coroutines.designsystem.theme.LabTheme
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.lessons.plannedLessons
import shkurko.lab.coroutines.theory.ReadProgress
import shkurko.lab.coroutines.theory.readCount
import shkurko.lab.coroutines.theory.theoryTopics

@Composable
fun HomeScreen(progress: ReadProgress, userName: String, onEditName: () -> Unit, onOpen: (route: String) -> Unit) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    val totalCards = theoryTopics.sumOf { it.cards.size }
    val readCount = theoryTopics.sumOf { it.readCount(readIds) }

    LabScaffold(
        titleContent = {
            // Версия рядом с названием — сразу видно, обновилось ли приложение на телефоне
            Column {
                Text("Coroutines Lab")
                Text(
                    BuildConfig.VERSION_NAME,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        large = true,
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
            item { SectionHeader("Справочник") }
            item {
                MenuCard(
                    title = "Теория",
                    subtitle = "Карточки: основы, как устроено, лучшие практики, подводные камни, тесты. " +
                        "Прочитано $readCount из $totalCards",
                    leading = {
                        Icon(LabIcons.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                ) { onOpen("theory") }
            }
            item {
                MenuCard(
                    title = "Имя для отзывов",
                    subtitle = userName.ifBlank { "Не указано — отзывы анонимные" },
                    leading = {
                        Icon(LabIcons.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = onEditName,
                )
            }

            item { SectionHeader("Часть I. Основы корутин") }
            items(allLessons, key = { it.number }) { lesson ->
                MenuCard(
                    title = lesson.title,
                    subtitle = lesson.summary,
                    leading = { NumberBadge(lesson.number) },
                ) { onOpen("lesson/${lesson.number}") }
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
}

/** Пункт меню: карточка с ListItem внутри (M3: «list item» = иконка + заголовок + подпись + шеврон). */
@Composable
private fun MenuCard(title: String, subtitle: String, leading: @Composable () -> Unit, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            headlineContent = { Text(title, style = MaterialTheme.typography.titleMedium) },
            supportingContent = { Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            leadingContent = leading,
            trailingContent = { Icon(LabIcons.ChevronRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
