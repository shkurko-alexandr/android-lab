package shkurko.lab.coroutines.app.home

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.experiments.experimentTopics
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/**
 * Главный экран из lab-kit; «Опыты» и «Уроки» этого курса — пунктами рядом с «Теорией», подпись по той же схеме.
 */
@Composable
fun LabShellScope.HomeScreen(
    progress: ExperimentProgress,
    lessonProgress: ExperimentProgress,
    modifier: Modifier = Modifier,
) {
    val all by progress.progress.collectAsStateWithLifecycle()
    val experiments = experimentTopics.map { TopicProgress(it.number, it.experimentIds, all) }
    val allLessons by lessonProgress.progress.collectAsStateWithLifecycle()
    val lessonSteps = lessons.map { it.progress(allLessons) }
    LabHomeScreen(
        modifier = modifier,
        title = "Coroutines Lab",
        theory = coroutinesTheory,
        theoryHint = "Карточки по корутинам и Flow",
        // название плашкой цвета курса — отличить Coroutines Lab от Compose Lab с первого взгляда
        titleColor = LabTheme.colors.coroutinesBadge,
        titleContentColor = LabTheme.colors.onCoroutinesBadge,
    ) {
        item {
            MenuCard(
                title = "Опыты",
                subtitle = "Код и его работа на таймлайне\n${experiments.doneLabel()}",
                leading = { Icon(LabIcons.Play, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = { nav.open(Route.ExperimentTopics) },
            )
        }
        item {
            MenuCard(
                title = "Уроки · Beta",
                subtitle = "Теория и опыты одной лентой\n${lessonSteps.doneLabel()}",
                leading = {
                    Icon(LabIcons.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = { nav.open(Route.Lessons) },
            )
        }
    }
}

/** «Пройдено 12 из 107 · 11 %» — шаги всех тем и процент из одной функции, как в заголовке списка тем. */
private fun List<TopicProgress>.doneLabel(): String = "Пройдено ${sumOf {
    it.ranCount
}} из ${sumOf { it.count }} · ${percent()} %"
