package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale
import shkurko.lab.coroutines.core.engine.trace.LogLine
import shkurko.lab.coroutines.core.engine.trace.NAME_MAX
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Лог: «время мс [поток] корутина: текст», текст — с одной колонки. Автоматически прокручивается вниз. */
@Composable
fun LogConsole(log: List<LogLine>, modifier: Modifier = Modifier, showThreads: Boolean = true) {
    val state = rememberLazyListState()
    val marks = rememberLaneMarkInlines(MaterialTheme.colorScheme.surfaceContainerHighest)
    val columns = remember(log) { logColumns(log) }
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
                val color = when {
                    line.isError -> LabTheme.colors.failed

                    // отметка движка, а не запись приложения: значок цветной, текст приглушён
                    line.isEvent -> MaterialTheme.colorScheme.onSurfaceVariant

                    else -> MaterialTheme.colorScheme.onSurface
                }
                // «▶ шаг» отбит от строк опыта: видно, где кончился один запуск и начался другой
                val gap = if (line.isRun) LabTheme.spacing.s else 0.dp
                Row(Modifier.padding(top = if (i > 0) gap else 0.dp, bottom = gap)) {
                    Text(logPrefix(line, columns, showThreads), style = LabTheme.codeTypography.log, color = color)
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

/** Число не отрывается от единицы: «3 МБ» не переносится так, что «МБ» уходит на следующую строку. Время пишется слитно — «1045ms». */
internal fun logText(text: String): String = text.replace(UNIT, "$1\u00A0$2")

private val UNIT = Regex("(\\d) (МБ|КБ)(?!\\p{L})")

/** Ширина колонок потока и корутины в логе — по самому длинному имени, но не шире [NAME_MAX]. */
internal data class LogColumns(val thread: Int, val coroutine: Int)

internal fun logColumns(log: List<LogLine>): LogColumns {
    val lines = log.filterNot { it.isRun }
    return LogColumns(
        thread = lines.maxOfOrNull { it.thread.length }.orZero().coerceAtMost(NAME_MAX),
        coroutine = lines.maxOfOrNull { it.coroutine?.length ?: 0 }.orZero().coerceAtMost(NAME_MAX),
    )
}

/**
 * «  120 [main] loader: » — время, поток (если [showThread]) и корутина перед текстом строки. Имена добиты пробелами
 * до ширины [columns]: текст строк начинается с одной колонки. Строка «▶ шаг» — заголовок, её не выравниваем.
 */
internal fun logPrefix(line: LogLine, columns: LogColumns, showThread: Boolean = true): String {
    val time = "%5d".format(Locale.ROOT, line.timeMs)
    if (line.isRun) return "$time "
    val thread = if (showThread) " [${line.thread}]".padEnd(columns.thread + THREAD_FRAME) else ""
    val who = when {
        columns.coroutine == 0 -> ""
        else -> line.coroutine?.let { " $it:" }.orEmpty().padEnd(columns.coroutine + NAME_FRAME)
    }
    return "$time$thread$who "
}

private fun Int?.orZero() = this ?: 0

/** Пробел и скобки вокруг имени потока: « [main]». */
private const val THREAD_FRAME = 3

/** Пробел и двоеточие вокруг имени корутины: « loader:». */
private const val NAME_FRAME = 2
