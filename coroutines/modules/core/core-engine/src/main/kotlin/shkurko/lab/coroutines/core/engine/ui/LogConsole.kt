package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import shkurko.lab.coroutines.core.engine.trace.LogLine
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Лог: «время мс [поток] корутина: текст». Автоматически прокручивается вниз. */
@Composable
fun LogConsole(log: List<LogLine>, modifier: Modifier = Modifier, showThreads: Boolean = true) {
    val state = rememberLazyListState()
    val marks = rememberLaneMarkInlines(MaterialTheme.colorScheme.surfaceContainerHighest)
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
            itemsIndexed(log) { i, line ->
                // Префикс — своей колонкой: длинный текст переносится под текст, а не под время
                val color = if (line.isError) LabTheme.colors.failed else MaterialTheme.colorScheme.onSurface
                // «▶ шаг» отбит от строк опыта: видно, где кончился один запуск и начался другой
                val gap = LabTheme.spacing.s
                Row(
                    Modifier.padding(
                        top = if (line.isRun &&
                            i > 0
                        ) {
                            gap
                        } else {
                            0.dp
                        },
                        bottom = if (line.isRun) gap else 0.dp,
                    ),
                ) {
                    Text(logPrefix(line, showThreads), style = LabTheme.codeTypography.log, color = color)
                    Text(
                        withLaneMarks(logText(line.text)),
                        inlineContent = marks,
                        style = LabTheme.codeTypography.log,
                        color = color,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Число не отрывается от единицы: «1045 мс» не переносится так, что «мс» уходит на следующую строку. */
internal fun logText(text: String): String = text.replace(UNIT, "$1\u00A0$2")

private val UNIT = Regex("(\\d) (мс|с|МБ|КБ)(?!\\p{L})")

/** «  120 [main] loader: » — время, поток (если [showThread]) и корутина перед текстом строки. */
internal fun logPrefix(line: LogLine, showThread: Boolean = true): String {
    val who = line.coroutine?.let { " $it:" }.orEmpty()
    val thread = if (showThread) " [${line.thread}]" else ""
    return "%5d%s%s ".format(line.timeMs, thread, who)
}
