package shkurko.lab.coroutines.lessons.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.core.engine.ui.LessonLabels
import shkurko.lab.coroutines.core.engine.ui.ResetExperimentsDialog
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.component.ProgressTitle
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.theory.SectionCard

/**
 * «Уроки» — модули, как разделы теории: номер, название, о чём, «3 урока: 1–3 · 16 шагов», прогресс шагов.
 * Акцент — tertiary, как у разделов теории: не путать со списком уроков модуля (primary).
 * [onReset] — после сброса прогресса всех уроков (приложение забывает отзывы на их шаги).
 */
@Composable
fun LessonModulesScreen(
    modules: List<LessonModule>,
    progress: ExperimentProgress,
    onBack: () -> Unit,
    onOpen: (LessonModule) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val all by progress.progress.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }
    LabScaffold(
        modifier = modifier,
        titleContent = { ProgressTitle(LessonLabels.TITLE, modules.flatMap { it.progress(all) }.percent()) },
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
                    "${LessonLabels.HINT} Модули идут от простого к сложному.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = LabTheme.spacing.s),
                )
            }
            items(modules, key = { it.number }) { module ->
                val lessons = module.progress(all)
                val steps = lessons.sumOf { it.count }
                SectionCard(
                    number = module.number,
                    title = module.title,
                    subtitle = module.subtitle,
                    contents = "${module.lessonsLabel} · ${plural(steps, "шаг", "шага", "шагов")}",
                    done = lessons.sumOf { it.ranCount },
                    total = steps,
                    doneDescription = "Всё пройдено",
                    onClick = { onOpen(module) },
                )
            }
        }
    }

    if (confirmReset) {
        ResetExperimentsDialog(
            title = LessonLabels.RESET_ALL_TITLE,
            text = LessonLabels.RESET_ALL_TEXT,
            onReset = {
                progress.resetAll()
                onReset()
            },
            onDismiss = { confirmReset = false },
        )
    }
}
