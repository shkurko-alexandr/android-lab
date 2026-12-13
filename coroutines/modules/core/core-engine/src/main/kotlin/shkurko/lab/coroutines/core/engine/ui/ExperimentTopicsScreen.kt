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
import shkurko.lab.kit.designsystem.component.Crumb
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.OverflowMenu
import shkurko.lab.kit.designsystem.component.PathLine
import shkurko.lab.kit.designsystem.component.ProgressTitle
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Уроки модуля ([title], [hint]) с прогрессом «пройдено N из M», как разделы теории; путь наверху ([path] —
 * «Модуль 1») — к списку модулей.
 * [stepIds] — шаги урока для прогресса: карточки и опыты. «⋮» — ночная тема и сброс модуля, как у раздела теории;
 * [onReset] — после сброса (приложение забывает отзывы на его шаги).
 */
@Composable
fun ExperimentTopicsScreen(
    topics: List<ExperimentTopic>,
    stepIds: (ExperimentTopic) -> List<String>,
    path: String,
    title: String,
    hint: String,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onOpen: (ExperimentTopic) -> Unit,
    modifier: Modifier = Modifier,
    nightPalette: NightPalette? = null,
    onNightPalette: (NightPalette) -> Unit = {},
    onReset: () -> Unit = {},
) {
    val all by progress.progress.collectAsStateWithLifecycle()
    val topicsProgress = topics.map { TopicProgress(it.number, stepIds(it), all) }
    var confirmReset by remember { mutableStateOf(false) }
    LabScaffold(
        modifier = modifier,
        titleContent = { ProgressTitle(title, topicsProgress.percent()) },
        onBack = onBack,
        overline = { PathLine(listOf(Crumb(path, onBack))) },
        actions = {
            HomeButton(onHome)
            OverflowMenu(
                nightPalette,
                onNightPalette,
                resetLabel = LessonLabels.RESET_MODULE,
                onReset = { confirmReset = true },
                resetEnabled = topicsProgress.any { it.anyStarted },
            )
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
            title = LessonLabels.RESET_MODULE_TITLE,
            text = LessonLabels.resetModuleText(title),
            onReset = {
                progress.reset(topics.map { it.number }.toSet())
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
