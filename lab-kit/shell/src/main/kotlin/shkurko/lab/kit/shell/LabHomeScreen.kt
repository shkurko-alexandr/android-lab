package shkurko.lab.kit.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.component.SectionHeader
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.readCount

/**
 * Главный экран курса: название с версией, «Справочник» (теория, имя для отзывов) и [more] — разделы курса
 * (например, список уроков).
 */
@Composable
fun LabShellScope.LabHomeScreen(
    title: String,
    appVersion: String,
    theory: Theory,
    /** Что в теории — коротко, для подписи пункта «Теория». */
    theoryHint: String,
    more: LazyListScope.() -> Unit = {},
) {
    val readIds by services.readProgress.readIds.collectAsStateWithLifecycle()
    val userName by services.feedbackUser.name.collectAsStateWithLifecycle()
    val readCount = theory.topics.sumOf { it.readCount(readIds) }

    LabScaffold(
        titleContent = {
            // Версия рядом с названием — сразу видно, обновилось ли приложение на телефоне
            Column {
                Text(title)
                Text(appVersion, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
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
                    subtitle = "$theoryHint. Прочитано $readCount из ${theory.cardCount}",
                    leading = {
                        Icon(LabIcons.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                ) { nav.open("theory") }
            }
            item {
                MenuCard(
                    title = "Имя для отзывов",
                    subtitle = userName.ifBlank { "Не указано — отзывы анонимные" },
                    leading = {
                        Icon(LabIcons.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = editUserName,
                )
            }
            more()
        }
    }
}
