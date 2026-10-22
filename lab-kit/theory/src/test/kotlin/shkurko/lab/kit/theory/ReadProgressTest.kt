package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ReadProgressTest {

    /** Хранилище в памяти вместо SharedPreferences. */
    private class MemoryStore : ProgressStore {
        val sets = mutableMapOf<String, Set<String>>()
        val strings = mutableMapOf<String, String>()

        override fun getStringSet(key: String) = sets[key].orEmpty()

        override fun putStringSet(key: String, value: Set<String>) {
            sets[key] = value
        }

        override fun getString(key: String) = strings[key]

        override fun putString(key: String, value: String) {
            strings[key] = value
        }

        override fun remove(key: String) {
            strings.remove(key)
        }

        override fun clear() {
            sets.clear()
            strings.clear()
        }
    }

    private val store = MemoryStore()
    private val progress = ReadProgress(store)
    private val a1 = testTheory.topics[0]
    private val a2 = testTheory.topics[1]
    private val b1 = testTheory.topics[2]

    @Test
    fun `прочитанное сохраняется и переживает перезапуск`() {
        progress.markRead(a1.cards[0])
        progress.markRead(a1.cards[0])
        assertEquals(setOf("a1-1"), ReadProgress(store).readIds.value)
    }

    @Test
    fun `место в теме — своё у каждой темы`() {
        progress.setLastCard(a1, a1.cards[2])
        progress.setLastCard(a2, a2.cards[0])
        assertEquals("a1-3", progress.lastCard(a1))
        assertEquals("a2-1", progress.lastCard(a2))
    }

    @Test
    fun `сброс темы чистит и прочитанное, и место — а другие темы не трогает`() {
        listOf(a1.cards[0], a2.cards[0]).forEach(progress::markRead)
        progress.setLastCard(a1, a1.cards[0])
        progress.setLastCard(a2, a2.cards[0])

        progress.reset(a1)

        assertEquals(setOf("a2-1"), progress.readIds.value)
        assertNull(progress.lastCard(a1))
        assertEquals("a2-1", progress.lastCard(a2))
    }

    @Test
    fun `сброс раздела не трогает другие разделы`() {
        listOf(a1.cards[0], a2.cards[0], b1.cards[0]).forEach(progress::markRead)
        progress.setLastCard(b1, b1.cards[0])

        progress.reset(testTheory.parts[0])

        assertEquals(setOf("b1-1"), progress.readIds.value)
        assertEquals("b1-1", progress.lastCard(b1))
    }

    @Test
    fun `сброс всего — и после перезапуска пусто`() {
        progress.markRead(a1.cards[0])
        progress.setLastCard(a1, a1.cards[0])

        progress.resetAll()

        val reopened = ReadProgress(store)
        assertEquals(emptySet<String>(), reopened.readIds.value)
        assertNull(reopened.lastCard(a1))
    }
}
