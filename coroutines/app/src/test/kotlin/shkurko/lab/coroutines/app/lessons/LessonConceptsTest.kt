package shkurko.lab.coroutines.app.lessons

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.codeextractor.ExperimentCode
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.theory.asText

/**
 * Граф понятий: урок опирается только на введённое раньше — docs/LESSONS_PLAN.md, принцип 7. Курс — готовые уроки
 * и уроки из плана ([plannedLessons]); содержимое сканируется у готовых.
 */
class LessonConceptsTest {

    private class CourseLesson(val number: Int, val introduces: List<Concept>)

    private val course: List<CourseLesson> = lessons.map { CourseLesson(it.number, it.introduces) } +
        plannedLessons.map { CourseLesson(it.number, it.introduces) }

    private val allConcepts: List<Concept> = Concepts.all + PlannedConcepts.all

    /** Кто вводит понятие: номер урока. */
    private val introducedIn: Map<Concept, Int> =
        course.flatMap { lesson -> lesson.introduces.map { it to lesson.number } }.toMap()

    @Test
    fun plannedLessonsContinueBuiltOnes() {
        assertEquals((1..course.size).toList(), course.map { it.number }, "уроки плана — сразу после готовых, подряд")
    }

    @Test
    fun everyConceptIsIntroducedByExactlyOneLesson() {
        val byConcept = course.flatMap { lesson -> lesson.introduces.map { it to lesson.number } }
            .groupBy({ it.first }, { it.second })
        val twice = byConcept.filterValues { it.size > 1 }.map { (concept, numbers) -> "«$concept»: уроки $numbers" }
        val never = allConcepts.filter { it !in byConcept }.map { "«$it»" }
        assertEquals(emptyList<String>(), twice, "понятие вводится дважды")
        assertEquals(emptyList<String>(), never, "понятие словаря не вводит ни один урок")
    }

    @Test
    fun conceptNeedsAreIntroducedNoLaterThanConceptItself() {
        val problems = course.flatMap { lesson ->
            lesson.introduces.flatMap { concept ->
                concept.needs.filter { lessonOf(it) > lesson.number }
                    .map { "урок ${lesson.number}: «$concept» нужно «$it» (${where(it)})" }
            }
        }
        assertEquals(emptyList<String>(), problems, "предпосылка понятия вводится позже")
    }

    @Test
    fun lessonUsesOnlyConceptsIntroducedBefore() {
        val problems = lessons.flatMap { lesson ->
            pieces(lesson).flatMap { piece ->
                found(piece.text).filter { lessonOf(it) > lesson.number && it !in lesson.mentions }
                    .map { "урок ${lesson.number}, ${piece.where}: «$it» (${where(it)})" }
            }
        }.distinct()
        assertEquals(emptyList<String>(), problems, "урок опирается на то, что ещё не введено")
    }

    @Test
    fun mentionsAreFoundInLessonAndPointToLaterLessons() {
        val problems = lessons.flatMap { lesson ->
            val used = pieces(lesson).flatMap { found(it.text) }.toSet()
            lesson.mentions.mapNotNull {
                when {
                    lessonOf(it) <= lesson.number -> "урок ${lesson.number}: «$it» уже введено (${where(it)})"
                    it !in used -> "урок ${lesson.number}: «$it» в уроке не встречается"
                    else -> null
                }
            }
        }
        assertEquals(emptyList<String>(), problems, "лишнее упоминание")
    }

    /** Что урок показывает: стартовый экран, карточки, а у опытов — заголовок, описание и код вкладки «Код». */
    private class Piece(val where: String, val text: String)

    private fun pieces(lesson: Lesson): List<Piece> = buildList {
        add(Piece("стартовый экран", "${lesson.title}\n${lesson.summary}"))
        val env = ExperimentEnv(CoroutineScope(Job()), Tracer())
        val experiments = lesson.topic.experiments(env).associateBy { it.id }
        lesson.steps.forEach { step ->
            when (step) {
                is LessonStep.CardStep -> add(Piece("карточка ${step.cardId}", step.shown(coroutinesTheory).asText()))

                is LessonStep.Experiment -> {
                    val experiment = experiments.getValue(step.id)
                    val text = "${experiment.title}\n${experiment.description}\n${code(step.topic, step.id)}"
                    add(Piece("опыт ${step.topic}/${step.id}", text))
                }
            }
        }
    }

    private fun found(text: String): List<Concept> =
        allConcepts.filter { concept -> concept.markers.any { it.containsMatchIn(text) } }

    /** Код опытов по темам — как на вкладке «Код»: из исходников `*Experiments.kt` и изучаемого `Xxx.kt` рядом. */
    private val codes: Map<Int, Map<String, String>> by lazy {
        File("../modules/lessons/src/main/kotlin").walk().filter { it.name.endsWith("Experiments.kt") }
            .associate { file ->
                val text = file.readText()
                val number = Regex("""\bnumber = (\d+)""").find(text)!!.groupValues[1].toInt()
                val studied = File(file.parentFile, file.name.removeSuffix("Experiments.kt") + ".kt")
                number to ExperimentCode.forTopic(text, studied.takeIf { it.exists() }?.readText().orEmpty())
            }
    }

    private fun code(topic: Int, id: String): String = codes.getValue(topic).getValue(id)

    private fun lessonOf(concept: Concept): Int = introducedIn[concept] ?: Int.MAX_VALUE

    private fun where(concept: Concept): String = introducedIn[concept]?.let { "вводит урок $it" } ?: "не вводит никто"
}
