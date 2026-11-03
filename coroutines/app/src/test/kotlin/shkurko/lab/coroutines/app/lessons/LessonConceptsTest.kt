package shkurko.lab.coroutines.app.lessons

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.app.lessons.Course.lessonOf
import shkurko.lab.coroutines.app.lessons.Course.where

/**
 * Граф понятий: урок опирается только на введённое раньше — docs/LESSONS_PLAN.md, принцип 7. Курс — готовые уроки
 * и уроки из плана ([plannedLessons]); содержимое сканируется у готовых.
 */
class LessonConceptsTest {

    @Test
    fun plannedLessonsContinueBuiltOnes() {
        assertEquals(
            (1..Course.lessons.size).toList(),
            Course.lessons.map { it.number },
            "уроки плана — сразу после готовых, подряд",
        )
    }

    @Test
    fun everyConceptIsIntroducedByExactlyOneLesson() {
        val byConcept = Course.lessons.flatMap { lesson -> lesson.introduces.map { it to lesson.number } }
            .groupBy({ it.first }, { it.second })
        val twice = byConcept.filterValues { it.size > 1 }.map { (concept, numbers) -> "«$concept»: уроки $numbers" }
        val never = allConcepts.filter { it !in byConcept }.map { "«$it»" }
        assertEquals(emptyList<String>(), twice, "понятие вводится дважды")
        assertEquals(emptyList<String>(), never, "понятие словаря не вводит ни один урок")
    }

    @Test
    fun conceptNeedsAreIntroducedNoLaterThanConceptItself() {
        val problems = Course.lessons.flatMap { lesson ->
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
        val problems = Course.lessons.flatMap { lesson ->
            lesson.mentions.mapNotNull {
                when {
                    lessonOf(it) <= lesson.number -> "урок ${lesson.number}: «$it» уже введено (${where(it)})"
                    it !in lesson.found -> "урок ${lesson.number}: «$it» в уроке не встречается"
                    else -> null
                }
            }
        }
        assertEquals(emptyList<String>(), problems, "лишнее упоминание")
    }
}
