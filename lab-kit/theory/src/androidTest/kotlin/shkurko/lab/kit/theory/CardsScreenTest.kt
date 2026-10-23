package shkurko.lab.kit.theory

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import shkurko.lab.kit.designsystem.theme.LabAppTheme

/**
 * Экран темы на эмуляторе: только то, что не видят unit-тесты TopicReader, — жесты и связка экрана с логикой.
 * Запуск: ./gradlew :lab-kit:theory:connectedDebugAndroidTest (из папки курса, эмулятор запущен).
 */
@RunWith(AndroidJUnit4::class)
class CardsScreenTest {

    @get:Rule
    val rule = createComposeRule()

    private fun card(id: String) =
        TheoryCard(id = id, title = "Карточка $id", subtitle = null, definition = "Суть.", analogy = "Аналогия.")

    private val topicA = TheoryTopic("a", "Тема А", "первая", (1..5).map { card("a$it") })
    private val topicB = TheoryTopic("b", "Тема Б", "вторая", (1..2).map { card("b$it") })
    private val topicC = TheoryTopic("c", "Тема В", "третья", (1..2).map { card("c$it") })
    private val theory = Theory(listOf(TheoryPart("p", "Раздел", "раздел", listOf(topicA, topicB, topicC))))

    /** Прогресс в памяти — без SharedPreferences. */
    private class MemoryStore : ProgressStore {
        private val sets = mutableMapOf<String, Set<String>>()
        private val strings = mutableMapOf<String, String>()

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

    private val progress = ReadProgress(MemoryStore())
    private var openedTopic: TheoryTopic? = null
    private var wentHome = false

    private fun show(topic: TheoryTopic = topicA, initialCard: Int? = null) = rule.setContent {
        LabAppTheme {
            CardsScreen(
                theory = theory,
                topic = topic,
                progress = progress,
                lessonTitle = { null },
                availableLessons = emptySet(),
                onBack = {},
                onOpenLesson = {},
                initialCard = initialCard,
                onOpenTopic = { openedTopic = it },
                onHome = { wentHome = true },
            )
        }
    }

    @Test
    fun startScreenTapOpensFirstCardAndMarksIt() {
        show()
        rule.onNodeWithText("Нажми, чтобы начать").performClick()
        rule.onNodeWithText("1 / 5").assertExists()
        rule.waitForIdle()
        assertEquals(setOf("a1"), progress.readIds.value)
    }

    @Test
    fun tapOnCardListContinuesWhereStoppedInsteadOfOpeningThatCard() {
        // баг 2026-10-22: тап по строке списка открывал карточку из строки
        topicA.cards.take(3).forEach(progress::markRead)
        progress.setLastCard(topicA, topicA.cards[2])
        show()
        // по строке списка, но не у левого края: левая четверть экрана — «назад», на старте она ничего не делает
        val row = rule.onNodeWithText("Карточка a5").fetchSemanticsNode().boundsInRoot.center
        rule.onRoot().performTouchInput { click(Offset(width * 0.6f, row.y)) }
        rule.onNodeWithText("3 / 5").assertExists()
        rule.waitForIdle()
        assertEquals(setOf("a1", "a2", "a3"), progress.readIds.value)
    }

    @Test
    fun tapInCenterOfCardGoesForward() {
        // UX 2026-10-22: тап по центру карточки ничего не делал
        show(initialCard = 1)
        rule.onNodeWithText("2 / 5").assertExists()
        tapEdge(0.5f)
        rule.onNodeWithText("3 / 5").assertExists()
    }

    @Test
    fun backToStartScreenKeepsPlaceForContinue() {
        // баг 2026-10-22: дошёл до 4-й, вернулся тапами к старту — «Продолжить» вёл на 1-ю
        show()
        rule.onNodeWithText("Нажми, чтобы начать").performClick()
        repeat(3) { tapEdge(0.95f) }
        rule.onNodeWithText("4 / 5").assertExists()
        repeat(4) { tapEdge(0.05f) }
        rule.onNodeWithText("Нажми, чтобы продолжить").performClick()
        rule.onNodeWithText("4 / 5").assertExists()
    }

    @Test
    fun homeCornerGoesHomeWithoutTurningPage() {
        // домик в левом нижнем углу — в зоне «назад»: тап должен уйти домику, а не листать
        show(initialCard = 1)
        // соседние карточки пейджер тоже держит (чуть видны по краям) — берём домик текущей
        val homes = rule.onAllNodesWithContentDescription("На главный")
        // у карточек за краем экрана видимая область пустая или справа
        val half = rule.onRoot().fetchSemanticsNode().size.width / 2f
        val current = homes.fetchSemanticsNodes().indexOfFirst {
            !it.boundsInRoot.isEmpty && it.boundsInRoot.left < half
        }
        homes[current].performClick()
        rule.waitForIdle()
        assertTrue(wentHome)
        rule.onNodeWithText("2 / 5").assertExists()
    }

    private fun tapEdge(x: Float) {
        rule.onRoot().performTouchInput { click(Offset(width * x, height / 2f)) }
        rule.waitForIdle()
    }

    @Test
    fun repeatingTopicGoesToNeighbourEvenIfItIsRead() {
        // отзыв 0.2.3: повторял тему — «Следующая тема» уводила к непройденной в другом месте
        topicB.cards.forEach(progress::markRead)
        show(initialCard = topicA.cards.lastIndex)
        tapEdge(0.95f)
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitUntil(timeoutMillis = 3_000) { openedTopic != null }
        assertEquals(topicB, openedTopic)
    }

    @Test
    fun rightEdgeOnLastCardOpensNextTopic() {
        show(initialCard = topicA.cards.lastIndex)
        rule.onRoot().performTouchInput { click(Offset(width * 0.95f, height / 2f)) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitUntil(timeoutMillis = 3_000) { openedTopic != null }
        assertEquals(topicB, openedTopic)
        assertTrue("a5" in progress.readIds.value)
    }
}
