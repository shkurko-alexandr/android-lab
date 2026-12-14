package shkurko.lab.kit.theory

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.DarkMode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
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
import shkurko.lab.kit.designsystem.component.ScreenMenu
import shkurko.lab.kit.designsystem.component.TopicExits
import shkurko.lab.kit.designsystem.theme.LabAppTheme
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Экран темы на эмуляторе: только то, что не видят unit-тесты TheoryTopicReader, — жесты и связка экрана с логикой.
 * Запуск: ./gradlew :lab-kit:theory:connectedDebugAndroidTest (из папки курса, эмулятор запущен).
 */
@RunWith(AndroidJUnit4::class)
class TheoryCardsScreenTest {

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
    private var previousTopic: TheoryTopic? = null
    private var wentHome = false

    private fun show(topic: TheoryTopic = topicA, initialCard: Int? = null) = rule.setContent {
        // светлая тема: в тёмной на карточке есть «⋮» с ночной палитрой — тест зависел бы от настройки эмулятора
        DeviceConfigurationOverride(DeviceConfigurationOverride.DarkMode(false)) {
            LabAppTheme {
                TheoryCardsScreen(
                    theory = theory,
                    topic = topic,
                    progress = progress,
                    experiments = ExperimentCatalog.None,
                    exits = TopicExits(
                        back = {},
                        list = {},
                        nextTopic = theory.nextTopic(topic)?.let { { openedTopic = it } },
                        previousTopic = theory.previousTopic(topic)?.let { { previousTopic = it } },
                    ),
                    onOpenLesson = {},
                    menu = ScreenMenu(
                        onHome = { wentHome = true },
                        nightPalette = NightPalette.Default,
                        onNightPalette = {},
                    ),
                    rated = RatedFeedback(emptySet(), forget = {}),
                    feedback = {},
                    initialCard = initialCard,
                )
            }
        }
    }

    @Test
    fun neighbourCardsDoNotPeekFromTheSides() {
        show(initialCard = 2)
        assertEquals(listOf("a3"), topicA.cards.map { it.id }.filter(::isOnScreen))
    }

    /** По границам, а не по наличию: пейджер держит в дереве и страницу, которая стоит ровно за краем экрана. */
    private fun isOnScreen(id: String): Boolean {
        val title = rule.onAllNodesWithText("Карточка $id").fetchSemanticsNodes().firstOrNull() ?: return false
        val card = checkNotNull(title.parent) // заголовок лежит прямо в карточке
        val left = card.positionInRoot.x
        return left < rule.onRoot().fetchSemanticsNode().size.width && left + card.size.width > 0
    }

    @Test
    fun startScreenTapOpensFirstCardAndMarksIt() {
        show()
        tapEdge(0.6f)
        rule.onNodeWithText("1 / 5 ·", substring = true).assertExists()
        rule.waitForIdle()
        assertEquals(setOf("a1"), progress.readIds.value)
    }

    @Test
    fun openedStartScreenIsRemembered() {
        show()
        rule.waitForIdle()
        assertEquals(topicA.id, progress.lastTopicId.value)
    }

    @Test
    fun topicIsResetOnlyFromStartScreen() {
        topicA.cards.take(2).forEach(progress::markRead)
        progress.markRead(topicB.cards[0])
        show()
        rule.onNodeWithContentDescription("Ещё").performClick()
        rule.onNodeWithText("Сбросить прогресс темы").performClick()
        rule.onNodeWithText("Сбросить").performClick()
        rule.waitForIdle()
        assertEquals(setOf("b1"), progress.readIds.value)
        assertEquals(topicA.id, progress.lastTopicId.value)

        tapEdge(0.6f)
        rule.onNodeWithContentDescription("Ещё").assertDoesNotExist()
    }

    @Test
    fun tapOnStartScreenOfHalfReadTopicOpensFirstCardButButtonContinues() {
        // владелец 2026-11-01: тап со старта прыгал на место чтения — к карточке 1 приходилось листать назад
        topicA.cards.take(3).forEach(progress::markRead)
        progress.setLastCard(topicA, topicA.cards[2])
        show()
        // по строке списка: тап листает, а не открывает карточку из строки (баг 2026-10-22)
        val row = rule.onNodeWithText("Карточка a5").fetchSemanticsNode().boundsInRoot.center
        rule.onRoot().performTouchInput { click(Offset(width * 0.6f, row.y)) }
        rule.onNodeWithText("1 / 5 ·", substring = true).assertExists()
        tapEdge(0.05f)
        rule.onNodeWithText("Продолжить").performClick()
        rule.onNodeWithText("3 / 5 ·", substring = true).assertExists()
    }

    @Test
    fun backOnStartScreenOpensPreviousTopic() {
        // владелец 2026-11-01: вперёд тап уводил в следующую тему, а назад упирался в стартовый экран
        show(topicB)
        tapEdge(0.05f)
        assertEquals(topicA, previousTopic)
    }

    @Test
    fun tapInCenterOfCardGoesForward() {
        // UX 2026-10-22: тап по центру карточки ничего не делал
        show(initialCard = 1)
        rule.onNodeWithText("2 / 5 ·", substring = true).assertExists()
        tapEdge(0.5f)
        rule.onNodeWithText("3 / 5 ·", substring = true).assertExists()
    }

    @Test
    fun backToStartScreenKeepsPlaceForContinue() {
        // баг 2026-10-22: дошёл до 4-й, вернулся тапами к старту — «Продолжить» вёл на 1-ю
        show()
        tapEdge(0.6f)
        repeat(3) { tapEdge(0.95f) }
        rule.onNodeWithText("4 / 5 ·", substring = true).assertExists()
        repeat(4) { tapEdge(0.05f) }
        rule.onNodeWithText("Продолжить").performClick()
        rule.onNodeWithText("4 / 5 ·", substring = true).assertExists()
    }

    @Test
    fun homeButtonGoesHomeWithoutTurningPage() {
        show(initialCard = 1)
        rule.onNodeWithContentDescription("На главный").performClick()
        rule.waitForIdle()
        assertTrue(wentHome)
        rule.onNodeWithText("2 / 5 ·", substring = true).assertExists()
    }

    @Test
    fun arrowsTurnPagesAndLastOneOpensNextTopic() {
        show(initialCard = topicA.cards.lastIndex - 1)
        rule.onNodeWithContentDescription("Далее").performClick()
        rule.onNodeWithText("5 / 5 ·", substring = true).assertExists()
        rule.onNodeWithContentDescription("Предыдущая страница").performClick()
        rule.onNodeWithText("4 / 5 ·", substring = true).assertExists()
        rule.onNodeWithContentDescription("Далее").performClick()
        rule.onNodeWithContentDescription("Следующая тема").performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitUntil(timeoutMillis = 3_000) { openedTopic != null }
        assertEquals(topicB, openedTopic)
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
