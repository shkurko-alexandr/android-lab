package shkurko.coroutinelab.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.coroutinelab.core.lesson.Lesson
import shkurko.coroutinelab.core.lesson.LessonRunner
import shkurko.coroutinelab.designsystem.component.LabIcons
import shkurko.coroutinelab.designsystem.component.LabScaffold
import shkurko.coroutinelab.designsystem.theme.LabTheme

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
    val spacing = LabTheme.spacing

    LabScaffold(
        title = "${lesson.number}. ${lesson.title}",
        onBack = onBack,
        actions = { MainThreadHeartbeat(Modifier.padding(horizontal = spacing.l)) },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(spacing.m),
        ) {
            Column(Modifier.padding(horizontal = spacing.screen)) {
                Text(lesson.summary, style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = spacing.xs)) {
                    Icon(
                        LabIcons.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        lesson.sourcePath,
                        style = LabTheme.codeTypography.log,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = spacing.xs),
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = spacing.screen),
                horizontalArrangement = Arrangement.spacedBy(spacing.s),
            ) {
                itemsIndexed(scenarios) { index, item ->
                    FilterChip(
                        selected = index == selected,
                        onClick = { selected = index },
                        label = { Text("${index + 1}. ${item.title}") },
                    )
                }
            }

            // Описание выбранного сценария: что произойдёт и на что смотреть
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.padding(horizontal = spacing.screen).fillMaxWidth(),
            ) {
                Column(
                    Modifier
                        .heightIn(max = 140.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(spacing.m),
                ) {
                    Text(scenario.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        scenario.description,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = spacing.xs),
                    )
                }
            }

            Row(
                Modifier.padding(horizontal = spacing.screen),
                horizontalArrangement = Arrangement.spacedBy(spacing.s),
            ) {
                Button(
                    onClick = { runner.run(scenario) },
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) { IconLabel(LabIcons.Play, "Запустить") }
                OutlinedButton(
                    onClick = runner::cancelAll,
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) { IconLabel(LabIcons.Stop, "Отменить всё") }
            }

            Column(Modifier.weight(1f).padding(horizontal = spacing.screen)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Таймлайн", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(
                        "Цвет по потокам",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = spacing.s),
                    )
                    Switch(checked = colorByThread, onCheckedChange = { colorByThread = it })
                }
                TimelineView(
                    tracer = runner.tracer,
                    snapshot = snapshot,
                    colorByThread = colorByThread,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }

            LogConsole(
                snapshot.log,
                Modifier
                    .padding(start = spacing.screen, end = spacing.screen, bottom = spacing.s)
                    .fillMaxWidth()
                    .height(170.dp),
            )
        }
    }
}

/** Иконка + текст внутри кнопки (размеры и отступ — по Material). */
@Composable
private fun IconLabel(icon: Painter, text: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
    Text(text)
}
