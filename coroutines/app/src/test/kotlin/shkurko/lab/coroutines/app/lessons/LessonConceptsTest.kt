package shkurko.lab.coroutines.app.lessons

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Граф понятий: урок опирается только на введённое раньше — docs/LESSONS_PLAN.md, принцип 7. */
class LessonConceptsTest {

    /** Кто вводит понятие: номер урока. */
    private val introducedIn: Map<Concept, Int> =
        lessons.flatMap { lesson -> lesson.introduces.map { it to lesson.number } }.toMap()

    @Test
    fun everyConceptIsIntroducedByExactlyOneLesson() {
        val byConcept = lessons.flatMap { lesson -> lesson.introduces.map { it to lesson.number } }
            .groupBy({ it.first }, { it.second })
        val twice = byConcept.filterValues { it.size > 1 }.map { (concept, numbers) -> "«$concept»: уроки $numbers" }
        val never = Concepts.all.filter { it !in byConcept }.map { "«$it»" }
        assertEquals(emptyList<String>(), twice, "понятие вводится дважды")
        assertEquals(emptyList<String>(), never, "понятие словаря не вводит ни один урок")
    }

    @Test
    fun conceptNeedsAreIntroducedNoLaterThanConceptItself() {
        val problems = lessons.flatMap { lesson ->
            lesson.introduces.flatMap { concept ->
                concept.needs.filter { (introducedIn[it] ?: Int.MAX_VALUE) > lesson.number }
                    .map { "урок ${lesson.number}: «$concept» нужно «$it» (${where(it)})" }
            }
        }
        assertEquals(emptyList<String>(), problems, "предпосылка понятия вводится позже")
    }

    @Test
    fun mentionsPointToLaterLessons() {
        val problems = lessons.flatMap { lesson ->
            lesson.mentions.filter { (introducedIn[it] ?: Int.MAX_VALUE) <= lesson.number }
                .map { "урок ${lesson.number}: «$it» уже введено (${where(it)}) — упоминание лишнее" }
        }
        assertEquals(emptyList<String>(), problems)
    }

    private fun where(concept: Concept): String = introducedIn[concept]?.let { "вводит урок $it" } ?: "не вводит никто"
}
