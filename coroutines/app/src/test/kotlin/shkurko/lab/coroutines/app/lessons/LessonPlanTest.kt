package shkurko.lab.coroutines.app.lessons

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.theory.coroutinesTheory

/** Правила плана уроков — docs/LESSONS_PLAN.md, «Принципы». */
class LessonPlanTest {

    @Test
    fun everyCardAndExperimentOfLessonExists() {
        val missing = lessons.flatMap { lesson ->
            lesson.steps.mapNotNull { step ->
                when (step) {
                    is LessonStep.TheoryRef -> step.id.takeIf { coroutinesTheory.findCard(it) == null }

                    is LessonStep.Own -> null

                    is LessonStep.Experiment -> "${step.topic}/${step.id}".takeIf {
                        step.id !in source(step.topic).experimentIds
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
            lesson.steps.windowed(4).any { window -> window.all { it is LessonStep.CardStep } }
        }.map { "урок ${it.number}" }
        assertEquals(emptyList<String>(), wrong, "больше 3 карточек подряд")
    }

    @Test
    fun lessonHasTwoExperimentsExceptModuleZero() {
        val wrong = lessons.filter { lesson ->
            val needed = if (moduleOf(lesson).number == 0) 1 else 2
            lesson.steps.count { it is LessonStep.Experiment } < needed
        }.map { "урок ${it.number}" }
        assertEquals(emptyList<String>(), wrong, "мало опытов")
    }

    @Test
    fun termIsIntroducedBeforeItIsUsed() {
        val known = mutableSetOf<String>()
        val problems = buildList {
            for (lesson in lessons) {
                lesson.requires.filter { it !in known }.forEach { add("урок ${lesson.number} опирается на «$it»") }
                lesson.introduces.filter { it in known }.forEach { add("урок ${lesson.number} вводит «$it» повторно") }
                known += lesson.introduces
            }
        }
        assertEquals(emptyList<String>(), problems)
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
    fun ownCardsDoNotReuseTheoryIdsBecauseFeedbackWouldMerge() {
        val clash = lessons.flatMap { it.cardSteps }.filterIsInstance<LessonStep.Own>()
            .map { it.card.id }.filter { coroutinesTheory.findCard(it) != null }
        assertEquals(emptyList<String>(), clash, "своя карточка урока с кодом карточки теории")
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
            lesson.cardSteps.filterIsInstance<LessonStep.TheoryRef>()
                .filter { it.withoutCode && coroutinesTheory.findCard(it.id)?.second?.code == null }
                .map { "урок ${lesson.number}: ${it.id}" }
        }
        assertTrue(pointless.isEmpty(), "\"без кода\" у карточки, где кода и так нет: $pointless")
    }

    @Test
    fun modulesGoFromZeroAndKeepLessonsInOrder() {
        assertEquals(lessonModules.indices.toList(), lessonModules.map { it.number }, "модули — по порядку с нуля")
        assertTrue(lessonModules.none { it.lessons.isEmpty() }, "пустой модуль")
        assertEquals((1..lessons.size).toList(), lessons.map { it.number }, "уроки — сквозь модули, с 1 подряд")
    }
}
