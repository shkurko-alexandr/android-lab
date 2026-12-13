package shkurko.lab.coroutines.lessons.content

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.lessons.model.conceptIndex
import shkurko.lab.coroutines.lessons.model.searchSection
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.shell.Route
import shkurko.lab.kit.shell.search
import shkurko.lab.kit.shell.searchSection

/** Поиск по курсу — docs/product/specs/home.md, правило 11. */
class CourseSearchTest {

    private val sections = listOf(lessons.searchSection(), coroutinesTheory.searchSection())

    @Test
    fun termIsFoundInLessonsAndInPractice() {
        assertEquals(listOf("Уроки", "На практике"), sections.search("mutex").map { it.title })
    }

    @Test
    fun everyLessonCardIsSearchedAndOpensItsStep() {
        val entries = lessons.searchSection().entries
        assertEquals(lessons.sumOf { it.cardSteps.size }, entries.size)
        entries.forEach { entry ->
            val route = entry.route as Route.Lesson
            val step = lessons.first { it.number == route.number }.steps[checkNotNull(route.step)]
            assertEquals(entry.card, (step as LessonStep.Card).card, entry.place)
        }
    }

    @Test
    fun lessonThatExplainsTermComesFirst() {
        val terms = listOf("launch", "Job", "Flow", "StateFlow", "withContext", "Channel", "async", "Mutex")
        val explained = conceptIndex(lessons).associate { it.concept.title to it.lesson.number }
        val firstHits = terms.associateWith { term ->
            (sections.search(term).first().entries.first().route as Route.Lesson).number
        }
        assertEquals(terms.associateWith { explained[it] }, firstHits)
    }

    @Test
    fun routesAreUnique() {
        // маршрут — ключ строки выдачи: повтор уронил бы список
        val repeated = sections.flatMap { it.entries }.groupBy { it.route }.filterValues { it.size > 1 }.keys
        assertTrue(repeated.isEmpty(), "один маршрут у нескольких карточек: $repeated")
    }
}
