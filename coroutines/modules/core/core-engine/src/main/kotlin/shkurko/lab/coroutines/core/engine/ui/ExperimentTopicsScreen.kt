package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.PlannedTopic
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.SectionHeader
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * «Опыты» — темы опытов с прогрессом «пройдено N из M», как разделы теории; ниже — какие темы будут.
 * [onReset] — после сброса прогресса всех тем (приложение забывает отзывы на опыты).
 */
@Composable
fun ExperimentTopicsScreen(
    topics: List<ExperimentTopic>,
    planned: List<PlannedTopic>,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    onOpen: (ExperimentTopic) -> Unit,
    onReset: () -> Unit = {},
) {
    val ran by progress.ran.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    LabScaffold(
        title = "Опыты",
        onBack = onBack,
        actions = {
            IconButton(onClick = { confirmReset = true }, enabled = ran.isNotEmpty()) {
                Icon(LabIcons.Restart, contentDescription = "Сбросить прогресс")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(
                start = LabTheme.spacing.screen,
                end = LabTheme.spacing.screen,
                bottom = LabTheme.spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            item {
                Text(
                    "Запусти код и смотри на таймлайн: что выполняется, что ждёт, на каком потоке.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LabTheme.spacing.s),
                )
            }
            items(topics, key = { it.number }) { topic ->
                val count = topic.experimentIds.size
                ExperimentTopicCard(topic, ExperimentTopicReader(topic.number, topic.experimentIds), ran, count) {
                    onOpen(topic)
                }
            }
            if (planned.isNotEmpty()) {
                item { SectionHeader("Скоро") }
                items(planned) { (number, title) ->
                    ListItem(
                        headlineContent = { Text("$number. $title") },
                        leadingContent = { Icon(LabIcons.Schedule, contentDescription = null) },
                        colors = ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                            headlineColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            leadingIconColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                }
            }
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = "Сбросить прогресс опытов?",
            text = "Все опыты снова станут непройденными, а прошлые оценки опытов — забытыми.",
            onReset = {
                progress.resetAll()
                onReset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun ExperimentTopicCard(
    topic: ExperimentTopic,
    reader: ExperimentTopicReader,
    ranIds: Set<String>,
    count: Int,
    onClick: () -> Unit,
) {
    val ran = reader.ranCount(ranIds)
    val done = count > 0 && ran == count
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(topic.number)
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    topic.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = LabTheme.spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { if (count == 0) 0f else ran.toFloat() / count },
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round,
                        drawStopIndicator = {},
                        modifier = Modifier.weight(1f),
                    )
                    CounterText(
                        reader.progressLabel(ranIds),
                        widest = reader.widestProgressLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = LabTheme.spacing.s).widthIn(min = 40.dp),
                    )
                }
            }
            Icon(
                if (done) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (done) "Все опыты пройдены" else null,
                tint = if (done) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
