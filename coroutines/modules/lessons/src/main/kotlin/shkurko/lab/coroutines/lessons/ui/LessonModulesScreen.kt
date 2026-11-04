package shkurko.lab.coroutines.lessons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.core.engine.ui.ResetExperimentsDialog
import shkurko.lab.coroutines.core.engine.ui.TopicKind
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.NumberBadge
import shkurko.lab.kit.designsystem.component.ProgressTitle
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.theory.ProgressLine

/**
 * «Уроки · Beta» — модули, как разделы теории: номер, название, о чём, «3 урока: 1–3 · 16 шагов», прогресс шагов.
 * Акцент — tertiary, как у разделов теории: не путать со списком уроков модуля (primary).
 */
@Composable
fun LessonModulesScreen(
    modules: List<LessonModule>,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    onOpen: (LessonModule) -> Unit,
    modifier: Modifier = Modifier,
) {
    val all by progress.progress.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    val kind = TopicKind.Lesson
    LabScaffold(
        modifier = modifier,
        titleContent = { ProgressTitle(kind.listTitle, modules.flatMap { it.progress(all) }.percent()) },
        onBack = onBack,
        actions = {
            IconButton(onClick = { confirmReset = true }, enabled = !all.isEmpty) {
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
                    "${kind.hint} Модули идут от простого к сложному.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LabTheme.spacing.s),
                )
            }
            items(modules, key = { it.number }) { module ->
                ModuleCard(module, module.progress(all)) { onOpen(module) }
            }
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = kind.resetAllTitle,
            text = kind.resetAllText,
            onReset = progress::resetAll,
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun ModuleCard(module: LessonModule, lessons: List<TopicProgress>, onClick: () -> Unit) {
    val done = lessons.sumOf { it.ranCount }
    val total = lessons.sumOf { it.count }
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(LabTheme.spacing.l), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(
                module.number,
                container = MaterialTheme.colorScheme.tertiaryContainer,
                content = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Column(Modifier.weight(1f).padding(horizontal = LabTheme.spacing.l)) {
                Text(module.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    module.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${module.lessonsLabel} · ${plural(total, "шаг", "шага", "шагов")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = LabTheme.spacing.xs),
                )
                ProgressLine(
                    done,
                    total,
                    Modifier.padding(top = LabTheme.spacing.s),
                    percent = true,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Icon(
                if (done == total) LabIcons.CheckCircle else LabIcons.ChevronRight,
                contentDescription = if (done == total) "Всё пройдено" else null,
                tint = if (done == total) LabTheme.colors.running else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
