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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.ProgressTitle
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * «Опыты» (или «Уроки», [kind]) — темы с прогрессом «пройдено N из M», как разделы теории.
 * [onReset] — после сброса прогресса всех тем (приложение забывает отзывы на опыты).
 * [stepIds] — шаги темы для прогресса: у опытов — опыты, у урока — ещё и карточки.
 * Уроки одного модуля — тот же экран: [title] и [hint] модуля, [overline] — путь к списку модулей, без сброса
 * ([canReset]): он сбросил бы все модули. [onHome] — домик в шапке, null — без него.
 */
@Composable
fun ExperimentTopicsScreen(
    topics: List<ExperimentTopic>,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    onOpen: (ExperimentTopic) -> Unit,
    modifier: Modifier = Modifier,
    onReset: () -> Unit = {},
    kind: TopicKind = TopicKind.Experiments,
    stepIds: (ExperimentTopic) -> List<String> = { it.experimentIds },
    title: String = kind.listTitle,
    hint: String = kind.hint,
    overline: (@Composable () -> Unit)? = null,
    canReset: Boolean = true,
    onHome: (() -> Unit)? = null,
) {
    val all by progress.progress.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    val percent = topics.map { TopicProgress(it.number, stepIds(it), all) }.percent()
    LabScaffold(
        modifier = modifier,
        titleContent = { ProgressTitle(title, percent) },
        onBack = onBack,
        overline = overline,
        actions = {
            HomeButton(onHome)
            if (canReset) {
                IconButton(onClick = { confirmReset = true }, enabled = !all.isEmpty) {
                    Icon(LabIcons.Restart, contentDescription = "Сбросить прогресс")
                }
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
                    hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LabTheme.spacing.s),
                )
            }
            items(topics, key = { it.number }) { topic ->
                ExperimentTopicCard(topic, TopicProgress(topic.number, stepIds(topic), all)) { onOpen(topic) }
            }
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = kind.resetAllTitle,
            text = kind.resetAllText,
            onReset = {
                progress.resetAll()
                onReset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun ExperimentTopicCard(topic: ExperimentTopic, progress: TopicProgress, onClick: () -> Unit) {
    val done = progress.ranCount > 0 && progress.allRan
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(topic.number)
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    topic.fullSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = LabTheme.spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { progress.fraction },
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round,
                        drawStopIndicator = {},
                        modifier = Modifier.weight(1f),
                    )
                    CounterText(
                        progress.label,
                        widest = progress.widestLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = LabTheme.spacing.s).widthIn(min = 40.dp),
                    )
                }
            }
            Icon(
                if (done) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (done) "Всё пройдено" else null,
                tint = if (done) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
