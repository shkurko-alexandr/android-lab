package shkurko.lab.coroutines.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.theory.searchTheory

class TheorySearchTest {

    @Test
    fun mutexIsFirstHitInProblems() {
        val first = searchTheory("mutex", coroutinesTheory).first()
        assertEquals("Устранение проблем", first.part.title)
        assertEquals("Mutex", first.card.title)
    }

    @Test
    fun oneTermIsFoundInSeveralParts() {
        val parts = searchTheory("cancellation", coroutinesTheory).map { it.part.title }.distinct()
        assertTrue(parts.size > 1, "Ожидали несколько разделов, получили $parts")
    }

    @Test
    fun caseAndYoLetterDoNotMatter() {
        assertEquals(
            searchTheory("ОТМЕНЁН", coroutinesTheory).map { it.card.title },
            searchTheory("отменен", coroutinesTheory).map { it.card.title },
        )
    }

    @Test
    fun shortQueryFindsNothing() {
        assertTrue(searchTheory("a", coroutinesTheory).isEmpty())
        assertTrue(searchTheory("  ", coroutinesTheory).isEmpty())
    }

    @Test
    fun titleMatchesComeBeforeTextMatchesWithinPart() {
        searchTheory("flow", coroutinesTheory).groupBy { it.part }.values.forEach { hits ->
            assertEquals(hits.map { it.rank }.sorted(), hits.map { it.rank })
        }
    }
}
