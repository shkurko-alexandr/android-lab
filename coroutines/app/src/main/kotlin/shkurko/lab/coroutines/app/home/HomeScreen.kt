package shkurko.lab.coroutines.app.home

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.coroutines.core.engine.progress.percent
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.coroutines.lessons.model.resumePlace
import shkurko.lab.coroutines.lessons.ui.ReferenceRoutes
import shkurko.lab.coroutines.lessons.ui.resumeLesson
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
import shkurko.lab.kit.designsystem.component.MenuProgress
import shkurko.lab.kit.designsystem.component.MenuResume
import shkurko.lab.kit.designsystem.component.ProgressWords
import shkurko.lab.kit.designsystem.text.plural
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.shell.LabHomeScreen
import shkurko.lab.kit.shell.LabShellScope
import shkurko.lab.kit.shell.Route

/**
 * Главный экран из lab-kit, три раздела: «Уроки» — над теорией, теория курса — «На практике», под ней — «Справочник».
 * Спека — docs/product/specs/home.md.
 */
@Composable
fun LabShellScope.HomeScreen(lessonProgress: ExperimentProgress, modifier: Modifier = Modifier) {
    val allProgress by lessonProgress.progress.collectAsStateWithLifecycle()
    val lessonSteps = lessons.map { it.progress(allProgress) }
    val resumePlace = remember(allProgress) { lessons.resumePlace(allProgress) }
    LabHomeScreen(
        modifier = modifier,
        title = "Coroutines Lab",
        theory = coroutinesTheory,
        theoryIcon = LabIcons.Wrench,
        theoryHint = "Практики, ошибки, миграция",
        // название плашкой цвета курса — отличить Coroutines Lab от Compose Lab с первого взгляда
        titleColor = LabTheme.colors.coroutinesBadge,
        titleContentColor = LabTheme.colors.onCoroutinesBadge,
        onResetProgress = lessonProgress::resetAll,
        before = {
            item {
                MenuCard(
                    title = "Уроки",
                    subtitle = "${lessons.size} уроков: от потоков до тестов",
                    progress = MenuProgress.of(
                        lessonSteps.sumOf { it.ranCount },
                        lessonSteps.sumOf { it.count },
                        lessonSteps.percent(),
                        stepWords,
                    ),
                    leading = {
                        Icon(LabIcons.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = { nav.open(Route.Lessons) },
                    resume = resumePlace?.let { place ->
                        MenuResume("Урок ${place.lesson.number} · ${place.lesson.title}") { resumeLesson(place) }
                    },
                )
            }
        },
    ) {
        item {
            MenuCard(
                title = "Справочник",
                subtitle = "Понятия, опыты, вопросы\nВсё — со ссылкой на урок",
                leading = {
                    Icon(LabIcons.Book, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = { nav.open(ReferenceRoutes.Root) },
            )
        }
    }
}

/** «Пройдено 12 из 283 шагов», всё — «Пройдены все 283 шага»; процент — у полоски, из той же функции, что в списке уроков. */
private val stepWords = ProgressWords(
    partial = "Пройдено",
    complete = "Пройдены все",
    of = { plural(it, "шага", "шагов", "шагов") },
    all = { plural(it, "шаг", "шага", "шагов") },
)
