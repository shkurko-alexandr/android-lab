package shkurko.coroutinelab.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.coroutinelab.core.lesson.Lesson
import shkurko.coroutinelab.core.lesson.LessonRunner

/**
 * Общий экран для всех уроков:
 * сценарии (чипы) → описание → кнопки → таймлайн → лог.
 */
@Composable
fun LessonScreen(lesson: Lesson, onBack: () -> Unit) {
    // Runner живёт, пока экран на экране; при уходе — scope отменяется (onDispose).
    val runner = remember(lesson) { LessonRunner() }
    DisposableEffect(runner) {
        onDispose { runner.close() }
    }
    val scenarios = remember(runner) { lesson.scenarios(runner.scope, runner.tracer) }
    val snapshot by runner.tracer.snapshot.collectAsStateWithLifecycle()

    var selected by remember { mutableIntStateOf(0) }
    var colorByThread by remember { mutableStateOf(lesson.colorByThread) }
    val scenario = scenarios[selected]

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("←") }
            Text(
                "${lesson.number}. ${lesson.title}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            MainThreadHeartbeat()
        }
        Text(lesson.summary, fontSize = 12.sp, lineHeight = 15.sp)
        Text("Код: ${lesson.sourcePath}", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(scenarios) { index, item ->
                FilterChip(
                    selected = index == selected,
                    onClick = { selected = index },
                    label = { Text("${index + 1}. ${item.title}", fontSize = 12.sp) },
                )
            }
        }

        Column(Modifier.heightIn(max = 130.dp).verticalScroll(rememberScrollState())) {
            Text(scenario.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(scenario.description, fontSize = 12.sp, lineHeight = 15.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { runner.run(scenario) }) { Text("▶ Запустить") }
            OutlinedButton(onClick = runner::cancelAll) { Text("■ Отменить всё") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Цвет по потокам", fontSize = 12.sp)
            Switch(
                checked = colorByThread,
                onCheckedChange = { colorByThread = it },
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        HorizontalDivider()

        TimelineView(
            tracer = runner.tracer,
            snapshot = snapshot,
            colorByThread = colorByThread,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp),
        )
        LogConsole(snapshot.log, Modifier.fillMaxWidth().height(170.dp).padding(bottom = 8.dp))
    }
}
