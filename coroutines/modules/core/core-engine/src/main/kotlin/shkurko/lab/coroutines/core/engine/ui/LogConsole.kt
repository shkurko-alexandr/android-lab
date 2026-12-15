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
import kotlin.time.Duration
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.trace.LogLine
import shkurko.lab.coroutines.core.engine.trace.NAME_MAX
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Лог: «время мс [поток] корутина: текст», текст — с одной колонки. Автоматически прокручивается вниз.
 * [gap] — пауза, после которой строка отбита пустой строкой ([Experiment.logGap]); [timeLabel] — подпись над логом
 * к колонке времени ([Experiment.logTimeLabel]).
 */
@Composable
internal fun LogConsole(
    log: List<LogLine>,
    modifier: Modifier = Modifier,
    showThreads: Boolean = true,
    gap: Duration? = null,
    timeLabel: String? = null,
) {
    val state = rememberLazyListState()
    val marks = rememberLaneMarkInlines(MaterialTheme.colorScheme.surfaceContainerHighest)
    val rows = remember(log, showThreads) { logRows(log, showThreads) }
    val pauses = remember(log, gap) { logPauses(log, gap) }
    LaunchedEffect(log.size) {
        // подпись времени — первым элементом списка, поэтому последняя строка лога на одну дальше
        if (log.isNotEmpty()) state.scrollToItem(log.lastIndex + if (timeLabel != null) 1 else 0)
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.medium,
    ) {
        LazyColumn(state = state, contentPadding = PaddingValues(LabTheme.spacing.m)) {
            if (timeLabel != null && log.isNotEmpty()) {
                item {
                    Text(
                        timeLabel,
                        style = LabTheme.codeTypography.log,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(bottom = LabTheme.spacing.s),
                    )
                }
            }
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
                    line.isError -> engineColors().failed

                    // отметка движка, а не запись приложения: значок цветной, текст заметно бледнее лога
                    line.isEvent -> MaterialTheme.colorScheme.outline

                    else -> MaterialTheme.colorScheme.onSurface
                }
                // «▶ шаг» отбит от строк опыта: видно, где кончился один запуск и начался другой
                val runGap = if (line.isRun) LabTheme.spacing.s else 0.dp
                // пауза — пустой строкой: промежуток, когда ничего не шло, виден без чтения времени
                val top = if (pauses[i]) LabTheme.spacing.l else runGap
                Row(Modifier.padding(top = if (i > 0) top else 0.dp, bottom = runGap)) {
                    Text(rows[i].prefix, style = LabTheme.codeTypography.log, color = color)
                    Text(
                        withLaneMarks(rows[i].text),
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

/**
 * Перед какими строками пауза дольше [gap]: строка отбита пустой. Первая строка и «▶ шаг» не отбиваются — у шага
 * свой отступ, а время шага с прошлым запуском не сравнивают.
 */
fun logPauses(log: List<LogLine>, gap: Duration?): List<Boolean> = log.mapIndexed { i, line ->
    val previous = log.getOrNull(i - 1)
    gap != null && previous != null && !line.isRun && !previous.isRun &&
        line.timeMs - previous.timeMs > gap.inWholeMilliseconds
}

/** Число не отрывается от единицы: «3 МБ» не переносится так, что «МБ» уходит на следующую строку. Время пишется слитно — «1045ms». */
internal fun logText(text: String): String = text.replace(UNIT, "$1\u00A0$2")

private val UNIT = Regex("(\\d) (МБ|КБ)(?!\\p{L})")

/** Строка лога на экране: [prefix] — своей колонкой, [text] — справа от него. */
data class LogRow(val prefix: String, val text: String)

/** Строки лога, как их рисует [LogConsole]. По ним тест меряет ширину — `prefix + text` не больше [LOG_WIDTH]. */
fun logRows(log: List<LogLine>, showThreads: Boolean): List<LogRow> {
    val columns = runColumns(log)
    return log.mapIndexed { i, line -> LogRow(logPrefix(line, columns[i], showThreads), logText(line.text)) }
}

/** Столько символов лога помещается в строку на телефоне шириной 393 dp (шрифт 11sp, замер на 0.44.2). */
const val LOG_WIDTH = 50

/** Ширина колонок потока и корутины в логе — по самому длинному имени, но не шире [NAME_MAX]. */
internal data class LogColumns(val thread: Int, val coroutine: Int)

/**
 * Колонки для каждой строки лога — свои у каждого запуска «▶ шаг»: строки следующего шага с длинными именами не
 * сдвигают уже показанный шаг.
 */
internal fun runColumns(log: List<LogLine>): List<LogColumns> {
    val runs = mutableListOf<MutableList<LogLine>>()
    for (line in log) {
        if (line.isRun || runs.isEmpty()) runs += mutableListOf<LogLine>()
        runs.last() += line
    }
    return runs.flatMap { run -> List(run.size) { logColumns(run) } }
}

internal fun logColumns(log: List<LogLine>): LogColumns {
    val lines = log.filterNot { it.isRun }
    return LogColumns(
        thread = lines.maxOfOrNull { it.thread.length }.orZero().coerceAtMost(NAME_MAX),
        coroutine = lines.maxOfOrNull { it.coroutine?.length ?: 0 }.orZero().coerceAtMost(NAME_MAX),
    )
}

/**
 * «  120 [main] loader: » — время, поток (если [showThread]) и корутина перед текстом строки. Имена прижаты вправо
 * до ширины [columns]: двоеточия и текст строк корутин стоят в одной колонке. Строка вне корутины (обработчик
 * ошибок, код до `launch`) и «▶ шаг» места под имя не оставляют.
 */
internal fun logPrefix(line: LogLine, columns: LogColumns, showThread: Boolean = true): String {
    val time = "%5d".format(Locale.ROOT, line.timeMs)
    if (line.isRun) return "$time "
    val thread = if (showThread) " " + "[${line.thread}]".padStart(columns.thread + THREAD_BRACKETS) else ""
    val who = line.coroutine?.let { " " + it.padStart(columns.coroutine) + ":" }.orEmpty()
    return "$time$thread$who "
}

private fun Int?.orZero() = this ?: 0

/** Скобки вокруг имени потока: «[main]». */
private const val THREAD_BRACKETS = 2
