package shkurko.lab.coroutines.home

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.lesson.ExperimentProgress
import shkurko.lab.coroutines.core.lesson.PracticeReader
import shkurko.lab.coroutines.lessons.allLessons
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/** Главный экран: «Справочник» — из lab-kit, ниже — «Опыты» этого курса одним пунктом, как «Теория». */
@Composable
fun LabShellScope.HomeScreen(progress: ExperimentProgress) {
    val ran by progress.ran.collectAsStateWithLifecycle()
    val total = allLessons.sumOf { it.experimentCount }
    val done = allLessons.sumOf { PracticeReader(it.number, it.experimentCount).ranCount(ran) }
    LabHomeScreen(
        title = "Coroutines Lab",
        theory = coroutinesTheory,
        theoryHint = "Карточки: многопоточность, корутины, Flow, практики, ошибки, тесты",
        // название плашкой цвета курса — отличить Coroutines Lab от Compose Lab с первого взгляда
        titleColor = LabTheme.colors.coroutinesBadge,
        titleContentColor = LabTheme.colors.onCoroutinesBadge,
    ) {
        item {
            MenuCard(
                title = "Опыты",
                subtitle = "Запусти код и смотри на таймлайн. Тем: ${allLessons.size}, запущено $done из $total",
                leading = { Icon(LabIcons.Play, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            ) { nav.open(Route.Lessons) }
        }
    }
}
