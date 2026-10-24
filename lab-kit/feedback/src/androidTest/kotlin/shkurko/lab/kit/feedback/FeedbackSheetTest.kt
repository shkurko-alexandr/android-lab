package shkurko.lab.kit.feedback

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import shkurko.lab.kit.designsystem.theme.LabAppTheme

/**
 * Шторка отзыва на эмуляторе: смахивание отдаёт набранное так же, как «Сохранить» (docs/specs/feedback.md).
 * Запуск: ./gradlew :lab-kit:feedback:connectedDebugAndroidTest (из папки курса, эмулятор запущен).
 */
@RunWith(AndroidJUnit4::class)
class FeedbackSheetTest {

    @get:Rule
    val rule = createComposeRule()

    private var closed: FeedbackDraft? = null

    private fun openSheet() {
        rule.setContent {
            LabAppTheme {
                FeedbackSheet(cardTitle = "Карточка", hasCode = false, initial = FeedbackDraft(), onClose = {
                    closed =
                        it
                })
            }
        }
    }

    @Test
    fun swipeDownKeepsTypedComment() {
        openSheet()
        rule.onNodeWithText("Комментарий (необязательно)").performTextInput("непонятно")
        rule.onNodeWithText("Как вам карточка?").performTouchInput {
            swipe(center, Offset(center.x, center.y + 3000f), durationMillis = 150)
        }
        rule.waitUntil(5_000) { closed != null }
        assertEquals("непонятно", closed?.comment)
    }

    @Test
    fun saveButtonReturnsComment() {
        openSheet()
        rule.onNodeWithText("Комментарий (необязательно)").performTextInput("ок")
        rule.onNodeWithText("Сохранить").performClick()
        rule.waitUntil(5_000) { closed != null }
        assertEquals("ок", closed?.comment)
    }
}
