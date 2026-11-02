package shkurko.lab.coroutines.app.lessons

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.theory.coroutinesTheory

class LessonPlanTest {

    @Test
    fun everyCardAndExperimentOfLessonExists() {
        val missing = lessons.flatMap { lesson ->
            lesson.steps.mapNotNull { step ->
                when (step) {
                    is LessonStep.Card -> step.id.takeIf { coroutinesTheory.findCard(it) == null }
                    is LessonStep.Experiment -> step.id.takeIf { it !in lesson.source.experimentIds }
                }?.let { "урок ${lesson.number}: $it" }
            }
        }
        assertEquals(emptyList<String>(), missing, "нет таких карточек или опытов")
    }

    @Test
    fun everyLessonMixesTheoryAndPractice() {
        for (lesson in lessons) {
            assertTrue(lesson.steps.any { it is LessonStep.Card }, "урок ${lesson.number} без карточек")
            assertTrue(lesson.steps.any { it is LessonStep.Experiment }, "урок ${lesson.number} без опытов")
        }
    }

    @Test
    fun stepsOfLessonDoNotRepeat() {
        for (lesson in lessons) {
            assertEquals(lesson.stepIds.distinct(), lesson.stepIds, "шаг дважды в уроке ${lesson.number}")
        }
    }

    @Test
    fun lessonDescriptionsFitCodeTab() {
        val long = lessons.flatMap { lesson ->
            lesson.steps.filterIsInstance<LessonStep.Experiment>()
                .filter { (it.description?.length ?: 0) > Experiment.DESCRIPTION_MAX }
                .map { "урок ${lesson.number}: ${it.id}" }
        }
        assertEquals(emptyList<String>(), long, "описание длиннее ${Experiment.DESCRIPTION_MAX}")
    }

    @Test
    fun cardWithoutCodeHadCodeToHide() {
        val pointless = lessons.flatMap { lesson ->
            lesson.cardSteps.filter { it.withoutCode && coroutinesTheory.findCard(it.id)?.second?.code == null }
                .map { "урок ${lesson.number}: ${it.id}" }
        }
        assertEquals(emptyList<String>(), pointless, "\"без кода\" у карточки, где кода и так нет")
    }
}
