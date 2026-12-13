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
    fun readCardsAreSavedAndSurviveRestart() {
        progress.markRead(a1.cards[0])
        progress.markRead(a1.cards[0])
        assertEquals(setOf("a1-1"), ReadProgress(store).readIds.value)
    }

    @Test
    fun lastCardIsPerTopic() {
        progress.setLastCard(a1, a1.cards[2])
        progress.setLastCard(a2, a2.cards[0])
        assertEquals("a2", ReadProgress(store).lastTopicId.value, "последняя открытая тема переживает перезапуск")
        assertEquals("a1-3", progress.lastCard(a1))
        assertEquals("a2-1", progress.lastCard(a2))
    }

    @Test
    fun resettingPartClearsReadAndLastCardButKeepsOtherParts() {
        listOf(a1.cards[0], a2.cards[0], b1.cards[0]).forEach(progress::markRead)
        progress.setLastCard(a1, a1.cards[0])
        progress.setLastCard(b1, b1.cards[0])

        progress.reset(testTheory.parts[0])

        assertEquals(setOf("b1-1"), progress.readIds.value)
        assertNull(progress.lastCard(a1))
        assertEquals("b1-1", progress.lastCard(b1))
        assertEquals("b1", progress.lastTopicId.value)

        progress.reset(testTheory.parts[1])
        assertNull(progress.lastTopicId.value, "тему сброшенного раздела продолжать нечего")
        assertNull(ReadProgress(store).lastTopicId.value)
    }

    @Test
    fun topicResetFromItsStartScreenStaysPlaceToContinue() {
        listOf(a1.cards[0], a2.cards[0]).forEach(progress::markRead)
        progress.setLastCard(a1, a1.cards[0])

        progress.restart(a1)

        assertEquals(setOf("a2-1"), ReadProgress(store).readIds.value)
        assertNull(progress.lastCard(a1))
        assertEquals("a1", ReadProgress(store).lastTopicId.value)
    }

    @Test
    fun resetAllIsEmptyAfterRestart() {
        progress.markRead(a1.cards[0])
        progress.setLastCard(a1, a1.cards[0])

        progress.resetAll()

        assertNull(progress.lastTopicId.value)
        val reopened = ReadProgress(store)
        assertNull(reopened.lastTopicId.value)
        assertEquals(emptySet<String>(), reopened.readIds.value)
        assertNull(reopened.lastCard(a1))
    }
}
