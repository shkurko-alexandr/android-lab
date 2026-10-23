package shkurko.lab.kit.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.component.NightThemeButton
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
    /** Название плашкой, как версия: фон и цвет текста из темы курса; не задан — обычный текст. */
    titleColor: Color = Color.Unspecified,
    titleContentColor: Color = Color.Unspecified,
    more: LazyListScope.() -> Unit = {},
) {
    val readIds by services.readProgress.readIds.collectAsStateWithLifecycle()
    val userName by services.feedbackUser.name.collectAsStateWithLifecycle()
    val readCount = theory.topics.sumOf { it.readCount(readIds) }

    LabScaffold(
        titleContent = {
            // Версия и номер сборки — плашкой под названием: сразу видно, обновилось ли приложение,
            // и понятно, что её можно нажать — проверить обновления на Диске (если папка задана).
            val scope = rememberCoroutineScope()
            val night by services.themeSettings.night.collectAsStateWithLifecycle()
            Column(verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs)) {
                // ночная тема — справа в одной строке с названием, по его центру: «☾ Янтарь», выбор в меню рядом
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (titleColor == Color.Unspecified) {
                        Text(title, modifier = Modifier.weight(1f))
                    } else {
                        Box(Modifier.weight(1f)) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = titleColor,
                                contentColor = titleContentColor,
                            ) {
                                Text(title, modifier = Modifier.padding(horizontal = LabTheme.spacing.s))
                            }
                        }
                    }
                    NightThemeButton(current = night, onSelect = services.themeSettings::setNight, showTitle = true)
                }
                Surface(
                    onClick = { scope.launch { services.updater.check(manual = true) } },
                    enabled = services.updater.enabled,
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        appVersion + (if (services.buildNumber > 0) " · сборка " + services.buildNumber else ""),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(
                            horizontal = LabTheme.spacing.s,
                            vertical = LabTheme.spacing.xs,
                        ),
                    )
                }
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
