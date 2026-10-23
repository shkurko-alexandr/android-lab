package shkurko.lab.kit.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

    // Полная шапка — первая строка списка: пустого места сверху нет. Когда она уехала, сверху остаётся
    // сжатая строка: название и луна. Поверх списка, а не верхней панелью — иначе список прыгал бы на её высоту.
    val list = rememberLazyListState()
    val collapsed by remember { derivedStateOf { list.firstVisibleItemIndex > 0 } }
    Scaffold { padding ->
        LazyColumn(
            state = list,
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
        AnimatedVisibility(collapsed, enter = fadeIn(), exit = fadeOut()) {
            CompactHeader(title, titleColor, titleContentColor)
        }
    }
}

/** Сжатая шапка при прокрутке: название и луна в одну строку, как панель экранов теории. */
@Composable
private fun LabShellScope.CompactHeader(title: String, titleColor: Color, titleContentColor: Color) {
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(COMPACT_HEADER_HEIGHT)
                .padding(start = LabTheme.spacing.screen, end = LabTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TitleBadge(title, titleColor, titleContentColor, MaterialTheme.typography.titleLarge, Modifier.weight(1f))
            // днём выбирать нечего: палитры только у тёмной темы
            if (isSystemInDarkTheme()) {
                NightThemeButton(current = night, onSelect = services.themeSettings::setNight, compact = true)
            }
        }
    }
}

/** Название курса — плашкой цвета курса (если задан) или обычным текстом. */
@Composable
private fun TitleBadge(
    title: String,
    titleColor: Color,
    titleContentColor: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (titleColor == Color.Unspecified) {
            Text(title, style = style)
        } else {
            Surface(shape = MaterialTheme.shapes.small, color = titleColor, contentColor = titleContentColor) {
                Text(title, style = style, modifier = Modifier.padding(horizontal = LabTheme.spacing.s))
            }
        }
    }
}

/** Высота сжатой шапки — как у верхней панели Material. */
private val COMPACT_HEADER_HEIGHT = 64.dp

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
            TitleBadge(title, titleColor, titleContentColor, MaterialTheme.typography.headlineSmall)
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
