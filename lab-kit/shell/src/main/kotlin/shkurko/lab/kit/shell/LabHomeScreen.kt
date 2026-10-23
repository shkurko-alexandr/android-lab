package shkurko.lab.kit.shell

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.LabIcons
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

    // Без верхней панели: шапка — первая строка списка и уезжает вместе с ним, пустого места сверху нет.
    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = LabTheme.spacing.screen,
                end = LabTheme.spacing.screen,
                top = padding.calculateTopPadding() + LabTheme.spacing.l,
                bottom = padding.calculateBottomPadding() + LabTheme.spacing.l,
            ),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            item { HomeHeader(title, appVersion, titleColor, titleContentColor) }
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

/**
 * Шапка главного: слева блок «название + версия», справа плитка ночной темы на его высоту — один ряд,
 * а не три отдельных элемента. Версия — плашкой: сразу видно, обновилось ли приложение,
 * и понятно, что её можно нажать — проверить обновления на Диске (если папка задана).
 */
@Composable
private fun LabShellScope.HomeHeader(title: String, appVersion: String, titleColor: Color, titleContentColor: Color) {
    val scope = rememberCoroutineScope()
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
            if (titleColor == Color.Unspecified) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
            } else {
                Surface(shape = MaterialTheme.shapes.small, color = titleColor, contentColor = titleContentColor) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(horizontal = LabTheme.spacing.s),
                    )
                }
            }
            // без невидимого запаса до 48 dp: иначе блок выше видимой плашки и плитка темы торчит ниже версии
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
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
                        modifier = Modifier.padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.xs),
                    )
                }
            }
        }
        // днём выбирать нечего: палитры только у тёмной темы
        if (isSystemInDarkTheme()) {
            NightThemeButton(
                current = night,
                onSelect = services.themeSettings::setNight,
                modifier = Modifier.fillMaxHeight(),
            )
        }
    }
}
