package shkurko.lab.kit.shell

import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import shkurko.lab.kit.designsystem.theme.LabAppTheme
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic

/**
 * Поворот экрана не закрывает шторку отзыва и не теряет набранное (docs/product/specs/feedback.md, правило 3).
 * Поворот — пересоздание экрана с восстановлением сохранённого состояния ([StateRestorationTester]).
 * Запуск: ANDROID_SERIAL=emulator-5554 ./gradlew :lab-kit:shell:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class FeedbackSheetRotationTest {

    @get:Rule
    val rule = createComposeRule()

    private val card = TheoryCard(id = "job", title = "Job", subtitle = "Задача", definition = "суть")
    private val theory = Theory(
        listOf(
            TheoryPart(
                id = "basics",
                title = "Основы",
                subtitle = "",
                topics = listOf(
                    TheoryTopic(id = "cancellation", title = "Отмена", subtitle = "", cards = listOf(card)),
                ),
            ),
        ),
    )
    private val services = LabServices(
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application,
        LabBuildInfo(course = "test", versionName = "0.0.0"),
    )
    private val experiment = FeedbackSubject.experiment(
        lesson = "lesson",
        step = "e1",
        title = "Оцените опыт урока 1.1",
        experimentTitle = "",
        description = "",
        code = "",
    )

    @Test
    fun cardSheetSurvivesRotationWithTypedComment() =
        sheetSurvivesRotation(theory.feedbackSubject(card), "Оцените карточку 1.1.1", "непонятно")

    @Test
    fun lessonStepSheetSurvivesRotationWithTypedComment() =
        sheetSurvivesRotation(experiment, "Оцените опыт урока 1.1", "долго")

    private fun sheetSurvivesRotation(subject: FeedbackSubject, title: String, comment: String) {
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            LabAppTheme {
                val feedback = rememberShellFeedback(services)
                feedback.Star(subject)
                feedback.Sheets()
            }
        }
        rule.onNodeWithContentDescription("Оценить").performClick()
        rule.onNode(hasSetTextAction()).performTextInput(comment)

        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithText(title).assertExists()
        rule.onNodeWithText(comment).assertExists()
    }
}
