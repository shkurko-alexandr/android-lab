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
import shkurko.lab.coroutines.lessons.content.lessons
import shkurko.lab.coroutines.lessons.model.progress
import shkurko.lab.coroutines.lessons.ui.ReferenceRoutes
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.component.MenuCard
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
    LabHomeScreen(
        modifier = modifier,
        title = "Coroutines Lab",
        theory = coroutinesTheory,
        theoryHint = "Практики, ошибки, миграция",
        // название плашкой цвета курса — отличить Coroutines Lab от Compose Lab с первого взгляда
        titleColor = LabTheme.colors.coroutinesBadge,
        titleContentColor = LabTheme.colors.onCoroutinesBadge,
        onResetProgress = lessonProgress::resetAll,
        before = {
            item {
                MenuCard(
                    title = "Уроки",
                    subtitle = "${lessons.size} уроков: от потоков до тестов\n${lessonSteps.doneLabel()}",
                    leading = {
                        Icon(LabIcons.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = { nav.open(Route.Lessons) },
                )
            }
        },
    ) {
        item {
            MenuCard(
                title = "Справочник",
                subtitle = "Понятия, опыты, вопросы\nВсё — со ссылкой на урок",
                leading = {
                    Icon(LabIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                onClick = { nav.open(ReferenceRoutes.Root) },
            )
        }
    }
}

/** «Пройдено 12 из 283 шагов · 4 %» — шаги всех уроков и процент из одной функции, как в заголовке списка уроков. */
private fun List<TopicProgress>.doneLabel(): String =
    "Пройдено ${sumOf { it.ranCount }} из ${plural(sumOf { it.count }, "шага", "шагов", "шагов")} · ${percent()} %"
