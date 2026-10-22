package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow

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
) = LabScaffold(
    titleContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    modifier = modifier,
    onBack = onBack,
    large = large,
    actions = actions,
    content = content,
)

/**
 * То же, но заголовок — произвольный composable (например, [Breadcrumbs]).
 * [topBarColor] / [topBarContentColor] — свой фон шапки и цвет текста на нём (из темы); по умолчанию — как в Material.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabScaffold(
    titleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    large: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    topBarColor: Color = Color.Unspecified,
    topBarContentColor: Color = Color.Unspecified,
    content: @Composable (PaddingValues) -> Unit,
) {
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(LabIcons.ArrowBack, contentDescription = "Назад")
            }
        }
    }

    if (large) {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = titleContent,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.largeTopAppBarColors(
                        containerColor = topBarColor,
                        scrolledContainerColor = topBarColor,
                        titleContentColor = topBarContentColor,
                    ),
                )
            },
            content = content,
        )
    } else {
        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = titleContent,
                    navigationIcon = navigationIcon,
                    actions = actions,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarColor,
                        scrolledContainerColor = topBarColor,
                        titleContentColor = topBarContentColor,
                    ),
                )
            },
            content = content,
        )
    }
}
