package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.content.Course.lessonOf
import shkurko.lab.coroutines.lessons.content.Course.where

/**
 * Граф понятий: урок опирается только на введённое раньше, а до своего урока понятие встречается только в знакомой
 * форме («магия» с пояснением на месте) — docs/product/content/LESSONS.md. Курс — готовые уроки и уроки из плана
 * ([plannedLessons]); содержимое сканируется у готовых.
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
    fun laterConceptsAreReallyIntroducedLater() {
        val problems = allConcepts.flatMap { concept ->
            concept.later.filter { lessonOf(it) <= lessonOf(concept) }
                .map { "«$concept» ссылается вперёд на «$it», а оно ${where(it)} — это needs" }
        }
        assertEquals(emptyList<String>(), problems)
    }

    @Test
    fun conceptBeforeItsLessonAppearsOnlyInFamiliarForm() {
        val problems = lessons.flatMap { lesson ->
            val familiar = lessons.filter { it.number <= lesson.number }.flatMap { it.magic }
            pieces(lesson).flatMap { piece ->
                allConcepts.filter { lessonOf(it) > lesson.number }.flatMap { concept ->
                    occurrences(concept, piece.text)
                        .filter { at -> familiar.none { it.covers(concept, at, piece.text) } }
                        .map { at ->
                            "урок ${lesson.number}, ${piece.where}: «$concept» (${where(concept)}) — " +
                                "…${snippet(piece.text, at)}…"
                        }
                }
            }
        }.distinct()
        assertEquals(emptyList<String>(), problems, "понятие до своего урока — не в знакомой форме")
    }

    @Test
    fun magicIsShownInLessonAndPointsForward() {
        val problems = lessons.flatMap { lesson ->
            val texts = pieces(lesson).map { it.text }
            val earlier = lessons.filter { it.number < lesson.number }.flatMap { it.magic }.map { it.title }
            lesson.magic.flatMap { form ->
                listOfNotNull(
                    "урок ${lesson.number}: «$form» в уроке нет".takeIf { texts.none { form.isIn(it) } },
                    "урок ${lesson.number}: «$form» уже знакома".takeIf { form.title in earlier },
                ) + form.concepts.filter { lessonOf(it) <= lesson.number }
                    .map { "урок ${lesson.number}: «$form» — «$it» уже введено (${where(it)})" }
            }
        }
        assertEquals(emptyList<String>(), problems, "лишняя магия")
    }

    @Test
    fun lessonHasFewNewMagicForms() {
        val many = lessons.filter { it.magic.size > MAGIC_MAX }.map { "урок ${it.number}: ${it.magic}" }
        assertEquals(emptyList<String>(), many, "больше $MAGIC_MAX магий в уроке — механики не видно за ними")
    }

    private companion object {
        const val MAGIC_MAX = 3
    }
}
