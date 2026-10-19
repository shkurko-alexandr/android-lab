package shkurko.lab.coroutines.theory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.designsystem.component.LabIcons
import shkurko.lab.coroutines.designsystem.component.LabScaffold
import shkurko.lab.coroutines.designsystem.component.NumberBadge
import shkurko.lab.coroutines.designsystem.component.SectionHeader
import shkurko.lab.coroutines.designsystem.theme.LabTheme

/** Список тем теории по частям, с прогрессом чтения. Номер темы — сквозной. */
@Composable
fun TopicsScreen(progress: ReadProgress, onBack: () -> Unit, onOpenTopic: (index: Int) -> Unit) {
    val readIds by progress.readIds.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }

    val total = theoryTopics.sumOf { it.cards.size }
    val read = theoryTopics.sumOf { it.readCount(readIds) }

    LabScaffold(
        title = "Теория",
        onBack = onBack,
        actions = {
            IconButton(onClick = { confirmReset = true }, enabled = read > 0) {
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
                Column(Modifier.padding(bottom = LabTheme.spacing.s)) {
                    Text(
                        "Карточки читаются по одной, темы — по порядку. Карточка считается прочитанной, " +
                            "как только ты её открыл.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ProgressLine(read, total, Modifier.padding(top = LabTheme.spacing.m))
                }
            }
            theoryParts.forEach { part ->
                item(key = part.title) { PartHeader(part) }
                items(part.topics, key = { it.title }) { topic ->
                    val index = theoryTopics.indexOf(topic)
                    TopicCard(index + 1, topic, topic.readCount(readIds)) { onOpenTopic(index) }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Сбросить прогресс?") },
            text = { Text("Все карточки снова станут непрочитанными.") },
            confirmButton = {
                TextButton(onClick = {
                    progress.resetAll()
                    confirmReset = false
                }) { Text("Сбросить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Отмена") }
            },
        )
    }
}

/** Заголовок части: «Основы · что это такое», у необязательной — пометка. */
@Composable
private fun PartHeader(part: TheoryPart) {
    val note = if (part.optional) " · необязательно" else ""
    SectionHeader("${part.title} · ${part.subtitle}$note")
}

@Composable
private fun TopicCard(number: Int, topic: TheoryTopic, read: Int, onClick: () -> Unit) {
    val done = read == topic.cards.size
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(number)
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    topic.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ProgressLine(read, topic.cards.size, Modifier.padding(top = LabTheme.spacing.s))
            }
            Icon(
                if (done) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (done) "Прочитано" else null,
                tint = if (done) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Полоска прогресса + «12 / 24». */
@Composable
fun ProgressLine(read: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        LinearProgressIndicator(
            progress = { if (total == 0) 0f else read.toFloat() / total },
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
            modifier = Modifier.weight(1f),
        )
        Text(
            "$read / $total",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            // фиксированная ширина — чтобы полоски во всех карточках были одной длины
            modifier = Modifier.padding(start = LabTheme.spacing.s).width(52.dp),
        )
    }
}
