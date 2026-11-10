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
import shkurko.lab.kit.feedback.FeedbackKind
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
    private val subject = FeedbackSubject(
        kind = FeedbackKind.Experiments,
        part = "",
        topic = "1",
        id = "e1",
        title = "Оцените опыт 1.1",
        text = "",
        hasCode = false,
        hasAnalogy = false,
        subject = "этом опыте",
        textLabel = "Описание",
        hasTrace = false,
    )

    @Test
    fun cardSheetSurvivesRotationWithTypedComment() {
        val restoration = StateRestorationTester(rule)
        lateinit var feedback: ShellFeedback
        restoration.setContent {
            LabAppTheme {
                feedback = rememberShellFeedback(theory, services)
                feedback.Sheets()
            }
        }
        rule.runOnIdle { feedback.openCard(card) }
        rule.onNode(hasSetTextAction()).performTextInput("непонятно")

        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithText("Оцените карточку 1.1.1").assertExists()
        rule.onNodeWithText("непонятно").assertExists()
    }

    @Test
    fun subjectSheetSurvivesRotationWithTypedComment() {
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            LabAppTheme {
                val feedback = rememberShellFeedback(theory, services)
                feedback.SubjectButton(subject)
                feedback.Sheets()
            }
        }
        rule.onNodeWithContentDescription("Оценить").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("долго")

        restoration.emulateSavedInstanceStateRestore()

        rule.onNodeWithText("Оцените опыт 1.1").assertExists()
        rule.onNodeWithText("долго").assertExists()
    }
}
