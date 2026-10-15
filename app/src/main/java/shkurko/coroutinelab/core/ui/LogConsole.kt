package shkurko.coroutinelab.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shkurko.coroutinelab.core.trace.LogLine

/** Лог: «время мс [поток] корутина: текст». Автоматически прокручивается вниз. */
@Composable
fun LogConsole(log: List<LogLine>, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) state.scrollToItem(log.lastIndex)
    }
    LazyColumn(
        state = state,
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(6.dp),
    ) {
        items(log) { line ->
            Text(
                text = format(line),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                color = if (line.isError) FailedColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun format(line: LogLine): String {
    val who = line.coroutine?.let { " $it:" }.orEmpty()
    return "%5d [%s]%s %s".format(line.timeMs, line.thread, who, line.text)
}
