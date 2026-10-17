package shkurko.lab.coroutines.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.trace.LogLine
import shkurko.lab.coroutines.designsystem.component.LabIcons
import shkurko.lab.coroutines.designsystem.theme.LabTheme

/** Лог: «время мс [поток] корутина: текст». Автоматически прокручивается вниз. */
@Composable
fun LogConsole(log: List<LogLine>, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) state.scrollToItem(log.lastIndex)
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.medium,
    ) {
        LazyColumn(state = state, contentPadding = PaddingValues(LabTheme.spacing.m)) {
            if (log.isEmpty()) {
                item {
                    Text(
                        "Лог пуст",
                        style = LabTheme.codeTypography.log,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(log) { line ->
                Text(
                    text = format(line),
                    style = LabTheme.codeTypography.log,
                    color = if (line.isError) LabTheme.colors.failed else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Высота «верхушки» лога в свёрнутом виде (без системной панели навигации). */
val LogSheetPeekHeight = 76.dp

/**
 * Лог в выдвижной панели. В заголовке всегда видна последняя строка — и в свёрнутом виде понятно,
 * что внизу есть лог.
 * Потяни вверх или нажми на заголовок — откроется весь лог.
 *
 * @param bottomInset высота системной панели навигации: в свёрнутом виде под заголовком
 *   остаётся пустое место этой высоты, чтобы из-под панели не выглядывал список.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSheet(log: List<LogLine>, sheetState: SheetState, bottomInset: Dp, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val expanded = sheetState.targetValue == SheetValue.Expanded
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(LogSheetPeekHeight)
                .clickable {
                    scope.launch { if (expanded) sheetState.partialExpand() else sheetState.expand() }
                }
                .padding(horizontal = LabTheme.spacing.screen),
        ) {
            // «ручка» панели — подсказка, что её можно потянуть
            Box(
                Modifier
                    .padding(vertical = LabTheme.spacing.s)
                    .size(width = 32.dp, height = 4.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), CircleShape)
                    .align(Alignment.CenterHorizontally),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Лог", style = MaterialTheme.typography.titleSmall)
                Text(
                    " · ${log.size} ${linesWord(log.size)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    LabIcons.ExpandMore,
                    contentDescription = if (expanded) "Свернуть лог" else "Развернуть лог",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(if (expanded) 0f else 180f),
                )
            }
            val last = log.lastOrNull()
            Text(
                text = last?.let(::format) ?: "пусто — запусти сценарий",
                style = LabTheme.codeTypography.log,
                color = if (last?.isError ==
                    true
                ) {
                    LabTheme.colors.failed
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!expanded) Spacer(Modifier.height(bottomInset))
        LogConsole(
            log,
            Modifier
                .padding(
                    start = LabTheme.spacing.screen,
                    end = LabTheme.spacing.screen,
                    bottom =
                        LabTheme.spacing.m + bottomInset,
                )
                .fillMaxWidth()
                .height(380.dp),
        )
    }
}

private fun linesWord(n: Int): String = when {
    n % 100 in 11..14 -> "строк"
    n % 10 == 1 -> "строка"
    n % 10 in 2..4 -> "строки"
    else -> "строк"
}

private fun format(line: LogLine): String {
    val who = line.coroutine?.let { " $it:" }.orEmpty()
    return "%5d [%s]%s %s".format(line.timeMs, line.thread, who, line.text)
}
