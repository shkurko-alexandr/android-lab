package shkurko.lab.kit.feedback

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import shkurko.lab.kit.designsystem.theme.LabAppTheme

/**
 * Шторка отзыва на эмуляторе: смахивание отдаёт набранное так же, как «Сохранить»; оценка — шкалой,
 * тап по эмодзи её снимает (docs/product/specs/feedback.md).
 * Запуск: ./gradlew :lab-kit:feedback:connectedDebugAndroidTest (из папки курса, эмулятор запущен).
 */
@RunWith(AndroidJUnit4::class)
class FeedbackSheetTest {

    @get:Rule
    val rule = createComposeRule()

    private val form =
        RatingForm("Оцените карточку П.4.3", about = "этой карточке", parts = setOf(RatedPart.Text, RatedPart.Analogy))
    private var closed: FeedbackDraft? = null

    private fun openSheet(initial: FeedbackDraft = FeedbackDraft()) {
        rule.setContent {
            LabAppTheme {
                FeedbackSheet(form, initial, onClose = { closed = it })
            }
        }
    }

    @Test
    fun swipeDownKeepsTypedComment() {
        openSheet()
        rule.onNode(hasSetTextAction()).performTextInput("непонятно")
        rule.onNodeWithText("Оцените карточку П.4.3").performTouchInput {
            swipe(center, Offset(center.x, center.y + 3000f), durationMillis = 150)
        }
        rule.waitUntil(5_000) { closed != null }
        assertEquals("непонятно", closed?.comment)
    }

    @Test
    fun tapAtFirstStepGivesOneNotNothing() {
        openSheet()
        rule.onNodeWithContentDescription("Текст: не оценено").performTouchInput { click(percentOffset(0.2f, 0.5f)) }
        rule.onNodeWithText("💩").assertExists()
        rule.onNodeWithText("Сохранить").performClick()
        rule.waitUntil(5_000) { closed != null }
        assertEquals(1, closed?.parts?.get(RatedPart.Text))
    }

    @Test
    fun tapAtEndOfBarGivesFive() {
        openSheet()
        rule.onNodeWithContentDescription("Текст: не оценено").performTouchInput { click(percentOffset(0.95f, 0.5f)) }
        rule.onNodeWithText("🤩").assertExists()
        rule.onNodeWithText("Сохранить").performClick()
        rule.waitUntil(5_000) { closed != null }
        assertEquals(5, closed?.parts?.get(RatedPart.Text))
    }

    @Test
    fun emojiTapClearsRating() {
        openSheet(FeedbackDraft(PartRatings(mapOf(RatedPart.Text to 4))))
        rule.onNodeWithText("👍").performClick()
        rule.onNodeWithContentDescription("Текст: не оценено").assertExists()
        rule.onNodeWithText("Сохранить").performClick()
        rule.waitUntil(5_000) { closed != null }
        assertNull(closed?.parts?.get(RatedPart.Text))
    }

    @Test
    fun saveButtonReturnsComment() {
        openSheet()
        rule.onNode(hasSetTextAction()).performTextInput("ок")
        rule.onNodeWithText("Сохранить").performClick()
        rule.waitUntil(5_000) { closed != null }
        assertEquals("ок", closed?.comment)
    }
}
