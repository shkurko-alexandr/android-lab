package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Каркас экрана по Material 3: верхняя панель (top app bar) + содержимое.
 *
 * - [onBack] != null — слева кнопка «назад» (стандартная зона нажатия 48 dp).
 * - [large] — большая шапка, которая сворачивается при прокрутке (для главного экрана).
 * - [content] получает отступы: под панелью и над системными барами — их нужно применить.
 */
@Composable
fun LabScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
): Unit = LabScaffold(
    titleContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    modifier = modifier,
    onBack = onBack,
    large = large,
    actions = actions,
    content = content,
)

/**
 * То же, но заголовок — произвольный composable (например, [ProgressTitle]).
 *
 * [overline] — строка над названием (путь, точки прогресса). С ней панель своя, в два ряда: надстрочка
 * начинается по левому краю названия, а «назад», название и [actions] стоят по центру строки названия.
 * У стандартной панели значки центрированы по всей высоте и оказываются между двумя строками.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabScaffold(
    titleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    overline: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(LabIcons.ArrowBack, contentDescription = "Назад")
            }
        }
    }

    if (overline != null) {
        Scaffold(
            modifier = modifier,
            topBar = { OverlineTopBar(overline, titleContent, navigationIcon, hasBack = onBack != null, actions) },
            content = content,
        )
    } else if (large) {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = titleContent,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                )
            },
            content = content,
        )
    } else {
        Scaffold(
            modifier = modifier,
            topBar = { TopAppBar(title = titleContent, navigationIcon = navigationIcon, actions = actions) },
            content = content,
        )
    }
}

/** Панель в два ряда: надстрочка и строка «назад — название — действия» (см. [LabScaffold]). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverlineTopBar(
    overline: @Composable () -> Unit,
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit,
    hasBack: Boolean,
    actions: @Composable RowScope.() -> Unit,
) {
    // поле панели и отступ названия от «назад» — те же, что у TopAppBar: края совпадают с другими экранами
    val edge = LabTheme.spacing.xs
    val titleStart = if (hasBack) LabTheme.spacing.xs else LabTheme.spacing.m
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .padding(start = edge, end = edge, top = LabTheme.spacing.s),
        ) {
            // над названием: сдвиг на ширину кнопки «назад» — надстрочка начинается там же, где название
            // высота одна для любой надстрочки (текст или только точки) — строка названия не прыгает
            Box(
                Modifier
                    .padding(start = (if (hasBack) LocalMinimumInteractiveComponentSize.current else 0.dp) + titleStart)
                    .heightIn(min = OVERLINE_MIN_HEIGHT),
                contentAlignment = Alignment.CenterStart,
            ) { overline() }
            Row(Modifier.height(TITLE_ROW_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
                navigationIcon()
                Box(Modifier.weight(1f).padding(start = titleStart)) {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
                }
                actions()
            }
        }
    }
}

/** Надстрочка — высотой со строку labelLarge (крошка пути). */
private val OVERLINE_MIN_HEIGHT = 20.dp

/** Строка названия — высотой с кнопку-значок. */
private val TITLE_ROW_HEIGHT = 48.dp
