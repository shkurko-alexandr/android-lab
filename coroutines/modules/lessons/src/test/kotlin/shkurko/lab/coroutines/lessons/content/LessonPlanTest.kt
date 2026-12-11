package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.experiments.experimentTopic
import shkurko.lab.coroutines.lessons.model.LessonStep

/** Объём урока — docs/product/content/METHOD.md, разделы 1 и 6. */
class LessonPlanTest {

    @Test
    fun everyCardAndExperimentOfLessonExists() {
        val missing = lessons.flatMap { lesson ->
            lesson.steps.mapNotNull { step ->
                when (step) {
                    is LessonStep.Card -> null

                    is LessonStep.Experiment -> "${step.topic}/${step.id}".takeIf {
                        step.id !in experimentTopic(step.topic).experimentIds
                    }
                }?.let { "урок ${lesson.number}: $it" }
            }
        }
        assertEquals(emptyList<String>(), missing, "нет таких карточек или опытов")
    }

    @Test
    fun lessonIsFourToSevenStepsSoItTakesAboutFiveMinutes() {
        val wrong = lessons.filter { it.steps.size !in 4..7 }.map { "урок ${it.number}: ${it.steps.size}" }
        assertEquals(emptyList<String>(), wrong, "шагов в уроке — от 4 до 7")
    }

    @Test
    fun atMostThreeCardsInRowWithoutExperiment() {
        val wrong = lessons.filter { lesson ->
            lesson.steps.windowed(4).any { window -> window.all { it is LessonStep.Card } }
        }.map { "урок ${it.number}" }
        assertEquals(emptyList<String>(), wrong, "больше 3 карточек подряд")
    }

    @Test
    fun lessonHasTwoExperimentsOrOneInFirstModules() {
        val wrong = lessons.filter { lesson ->
            val needed = if (moduleOf(lesson).number <= 1) 1 else 2
            lesson.steps.count { it is LessonStep.Experiment } !in needed..MAX_EXPERIMENTS
        }.map { "урок ${it.number}" }
        assertEquals(emptyList<String>(), wrong, "опытов меньше нужного или больше $MAX_EXPERIMENTS")
    }

    @Test
    fun lessonsGoInOrderWithUniqueIds() {
        assertEquals(lessons.map { it.number }.sorted(), lessons.map { it.number }, "уроки не по порядку")
        assertEquals(lessons.map { it.id }.distinct(), lessons.map { it.id }, "код урока повторяется")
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
    fun modulesGoFromZeroAndKeepLessonsInOrder() {
        assertEquals(lessonModules.indices.toList(), lessonModules.map { it.number }, "модули — по порядку с нуля")
        assertTrue(lessonModules.none { it.lessons.isEmpty() }, "пустой модуль")
        assertEquals((1..lessons.size).toList(), lessons.map { it.number }, "уроки — сквозь модули, с 1 подряд")
    }

    private companion object {
        const val MAX_EXPERIMENTS = 2
    }
}
