package shkurko.lab.coroutines.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.theory.searchTheory

class TheorySearchTest {

    @Test
    fun `CoroutineContext находится первым в Корутинах`() {
        val hits = searchTheory("coroutinecontext", coroutinesTheory)
        val first = hits.first()
        assertEquals("Корутины", first.part.title)
        assertEquals("CoroutineContext", first.card.title)
    }

    @Test
    fun `один термин встречается в нескольких разделах`() {
        val parts = searchTheory("cancellation", coroutinesTheory).map { it.part.title }.distinct()
        assertTrue(parts.size > 1, "Ожидали несколько разделов, получили $parts")
    }

    @Test
    fun `регистр и ё не важны`() {
        assertEquals(
            searchTheory("ОТМЕНЁН", coroutinesTheory).map { it.card.title },
            searchTheory("отменен", coroutinesTheory).map { it.card.title },
        )
    }

    @Test
    fun `короткий запрос ничего не ищет`() {
        assertTrue(searchTheory("a", coroutinesTheory).isEmpty())
        assertTrue(searchTheory("  ", coroutinesTheory).isEmpty())
    }

    @Test
    fun `внутри раздела совпадения в заголовке идут раньше совпадений в тексте`() {
        searchTheory("flow", coroutinesTheory).groupBy { it.part }.values.forEach { hits ->
            assertEquals(hits.map { it.rank }.sorted(), hits.map { it.rank })
        }
    }
}
