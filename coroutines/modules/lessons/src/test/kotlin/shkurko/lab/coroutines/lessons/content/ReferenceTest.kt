package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.conceptIndex
import shkurko.lab.coroutines.lessons.model.experimentEntries
import shkurko.lab.coroutines.lessons.model.matching

/** Справочник из уроков — docs/product/specs/reference.md. */
class ReferenceTest {

    private val index = conceptIndex(lessons)

    @Test
    fun everyIntroducedConceptIsListedOnce() {
        val introduced = lessons.flatMap { it.introduces }
        assertEquals(introduced.size, index.size)
        assertEquals(introduced.toSet(), index.map { it.concept }.toSet())
    }

    @Test
    fun conceptOpensCardThatExplainsIt() {
        // «ошибка в await» — вопрос урока 19 целиком («почему try вокруг await не ловит»): хватит стартового экрана
        val startIsEnough = setOf(Concepts.asyncErrors)
        val atStart = index.filter { it.step == null && it.concept !in startIsEnough }
            .map { "${it.concept} (урок ${it.lesson.number})" }
        assertEquals(emptyList<String>(), atStart, "не нашлась карточка с понятием — откроется стартовый экран")
        index.forEach { entry ->
            entry.step?.let {
                assertTrue(entry.lesson.steps[it] is LessonStep.Own, "${entry.concept}: шаг — не карточка")
            }
        }
    }

    @Test
    fun conceptsAreSortedLatinFirst() {
        val titles = index.map { it.concept.title }
        assertEquals(titles.sortedWith(String.CASE_INSENSITIVE_ORDER), titles)
        assertTrue(titles.first().first() in 'A'..'z', "первым — термин латиницей: ${titles.first()}")
    }

    @Test
    fun apiNamesKeepTheirCaseAndTermsStartCapitalized() {
        val titles = index.associate { it.concept.title to it.title }
        assertEquals("async", titles["async"])
        assertEquals("callbackFlow", titles["callbackFlow"])
        assertEquals("Главный поток", titles["главный поток"])
    }

    @Test
    fun hintDoesNotRepeatConceptTitle() {
        val repeats = index.filter { it.hint.equals(it.concept.title, ignoreCase = true) }.map { it.concept.title }
        assertEquals(emptyList<String>(), repeats)
    }

    @Test
    fun queryFiltersByConceptOrLessonTitle() {
        assertTrue(index.matching("mutex").any { it.concept.title == "Mutex" })
        assertTrue(index.matching("Таймауты").all { it.lesson.title == "Таймауты" || "аймаут" in it.concept.title })
        assertEquals(index, index.matching("  "))
    }

    @Test
    fun experimentEntriesPointToExperimentStepsInLessonOrder() {
        lessons.forEach { lesson ->
            val entries = lesson.experimentEntries()
            val steps = lesson.steps.filterIsInstance<LessonStep.Experiment>()
            assertEquals(steps.size, entries.size, "урок ${lesson.number}")
            entries.zip(steps).forEach { (entry, step) -> assertEquals(step, lesson.steps[entry.step]) }
        }
    }
}
