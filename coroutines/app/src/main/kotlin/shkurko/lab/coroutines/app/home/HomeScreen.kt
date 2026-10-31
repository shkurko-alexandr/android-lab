package shkurko.lab.coroutines.app.home

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader
import shkurko.lab.coroutines.lessons.experimentTopics
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/** Главный экран из lab-kit; «Опыты» этого курса — одним пунктом рядом с «Теорией», подпись по той же схеме. */
@Composable
fun LabShellScope.HomeScreen(progress: ExperimentProgress) {
    val ran by progress.ran.collectAsStateWithLifecycle()
    val total = experimentTopics.sumOf { it.experimentIds.size }
    val done = experimentTopics.sumOf { ExperimentTopicReader(it.number, it.experimentIds).ranCount(ran) }
    LabHomeScreen(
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
            ) { nav.open(Route.ExperimentTopics) }
        }
    }
}
