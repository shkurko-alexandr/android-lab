package shkurko.lab.coroutines.app.home

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.app.lessons.lessons
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.TopicProgress
import shkurko.lab.coroutines.lessons.experimentTopics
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
    val total = experimentTopics.sumOf { it.experimentIds.size }
    val done = experimentTopics.sumOf { TopicProgress(it.number, it.experimentIds, all).ranCount }
    val allLessons by lessonProgress.progress.collectAsStateWithLifecycle()
    val lessonSteps = lessons.sumOf { it.stepIds.size }
    val lessonsDone = lessons.sumOf { TopicProgress(it.number, it.stepIds, allLessons).ranCount }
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
                subtitle = "Код и его работа на таймлайне\nПройдено $done из $total",
                leading = { Icon(LabIcons.Play, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                onClick = { nav.open(Route.ExperimentTopics) },
            )
        }
        item {
            MenuCard(
                title = "Уроки · эксперимент",
                subtitle = "Теория и опыты одной лентой\nПройдено $lessonsDone из $lessonSteps",
                leading = {
                    Icon(LabIcons.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = { nav.open(Route.Lessons) },
            )
        }
    }
}
