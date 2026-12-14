package shkurko.lab.kit.shell

import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackOutbox
import shkurko.lab.kit.feedback.FeedbackStore
import shkurko.lab.kit.feedback.PartRatings
import shkurko.lab.kit.feedback.RatedPart

/** Когда черновик уходит и что забывает сброс — docs/product/specs/feedback.md, правила 5 и 14. */
@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackSessionTest {

    @TempDir
    lateinit var dir: File

    private val author = FeedbackAuthor("Аня", "a1b2c3d4", "Xiaomi", "15")
    private val draft = FeedbackDraft(PartRatings(mapOf(RatedPart.Text to 4)), "ок")
    private val first = subject("first")
    private val second = subject("second")

    private fun subject(step: String) =
        FeedbackSubject.lessonIntro("lesson", number = "Т.1", text = "Урок").copy(id = step)

    private fun TestScope.session(): FeedbackSession {
        val outbox = FeedbackOutbox(FeedbackStore(dir), StandardTestDispatcher(testScheduler), sender = null)
        return FeedbackSession(outbox, this) { subject, draft -> subject.feedback(draft, author, "0.1.0", "время") }
    }

    private fun FeedbackSession.write(subject: FeedbackSubject) {
        show(subject)
        close(subject.key, FeedbackDraft(), draft)
    }

    private fun FeedbackSession.sentKeys() = history.value.map { it.key }

    @Test
    fun leavingCardSendsItsDraftOnceAndOnlyIt() = runTest {
        val session = session()
        session.write(first)
        session.write(second)
        repeat(2) { session.leave(first.key) }
        advanceUntilIdle()
        assertEquals(listOf(first.key), session.sentKeys())
        assertEquals(setOf(second.key), session.drafts.value.keys)
    }

    @Test
    fun leavingCardWithoutDraftSendsNothing() = runTest {
        val session = session()
        session.show(first)
        session.leave(first.key)
        advanceUntilIdle()
        assertEquals(emptyList<String>(), session.sentKeys())
    }

    @Test
    fun goingToBackgroundSendsAllDraftsAndLeavingLaterDoesNotRepeatThem() = runTest {
        val session = session()
        session.write(first)
        session.write(second)
        session.sendAll()
        session.leave(second.key)
        advanceUntilIdle()
        assertEquals(setOf(first.key, second.key), session.sentKeys().toSet())
        assertEquals(2, session.sentKeys().size)
    }

    @Test
    fun resetForgetsRatingAndDraftOfItsKeysOnly() = runTest {
        val session = session()
        listOf(first, second).forEach {
            session.write(it)
            session.leave(it.key)
        }
        advanceUntilIdle()
        session.write(first)
        session.forget(setOf(first.key))
        advanceUntilIdle()
        assertEquals(listOf(second.key), session.sentKeys())
        assertEquals(emptySet<String>(), session.drafts.value.keys)
    }

    @Test
    fun fullResetForgetsEverything() = runTest {
        val session = session()
        session.write(first)
        session.leave(first.key)
        advanceUntilIdle()
        session.write(second)
        session.forgetAll()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), session.sentKeys())
        assertEquals(emptySet<String>(), session.drafts.value.keys)
    }
}
