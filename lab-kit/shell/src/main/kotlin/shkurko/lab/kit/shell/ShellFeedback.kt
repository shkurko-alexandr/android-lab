package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import shkurko.lab.kit.feedback.FeedbackSheet
import shkurko.lab.kit.theory.RatedFeedback

/** Открытая шторка переживает поворот: сохраняется только ключ, набранное хранит сама шторка. */
@Composable
internal fun rememberShellFeedback(services: LabServices): ShellFeedback = rememberSaveable(
    services,
    saver = ShellFeedback.saver(services),
) { ShellFeedback(services.feedbackSession()) }

private fun LabServices.feedbackSession() = FeedbackSession(feedback, appScope) { subject, draft ->
    subject.feedback(draft, feedbackUser.author, buildInfo.versionName, Instant.now().toString())
}

/** Отзывы на экране: звезда и шторка. Правила — когда черновик уходит, что забыть — в [FeedbackSession]. */
@Stable
internal class ShellFeedback(private val session: FeedbackSession) {
    /** Открыта шторка отзыва — ключ черновика. */
    private var openKey by mutableStateOf<String?>(null)

    fun sendAll() = session.sendAll()

    fun forget(keys: Set<String>) = session.forget(keys)

    fun forgetAll() = session.forgetAll()

    /** Отправленные отзывы — есть ли отзыв на ключ; их показывает звезда. */
    @Composable
    private fun sentKeys(): Set<String> {
        val history by session.history.collectAsStateWithLifecycle()
        return remember(history) { history.map { it.key }.toSet() }
    }

    @Composable
    private fun draftKeys(): Set<String> {
        val drafts by session.drafts.collectAsStateWithLifecycle()
        return drafts.keys
    }

    /** Что есть забыть при сбросе теории: отправленные оценки и черновики. */
    @Composable
    fun rated() = RatedFeedback(sentKeys() + draftKeys(), forget = ::forget)

    /** Кнопка отзыва. Ушли с карточки или экрана (опыт сменился) — черновик отправляется. */
    @Composable
    fun Star(about: FeedbackSubject) {
        DisposableEffect(about.key) {
            session.show(about)
            onDispose { session.leave(about.key) }
        }
        FeedbackIconButton(
            draft = about.key in draftKeys(),
            sent = about.key in sentKeys(),
            onClick = { openKey = about.key },
        )
    }

    /** Открытая шторка отзыва. После поворота появляется, как только экран снова покажет свою кнопку. */
    @Composable
    fun Sheets() {
        val history by session.history.collectAsStateWithLifecycle()
        val subjects by session.subjects.collectAsStateWithLifecycle()
        openKey?.let { subjects[it] }?.let { subject ->
            val initial = session.initialFor(subject.key, history)
            FeedbackSheet(
                title = subject.title,
                subject = subject.subject,
                hasCode = subject.hasCode,
                hasAnalogy = subject.hasAnalogy,
                textLabel = subject.textLabel,
                hasTrace = subject.hasTrace,
                initial = initial,
                onClose = { draft ->
                    session.close(subject.key, initial, draft)
                    openKey = null
                },
            )
        }
    }

    companion object {
        fun saver(services: LabServices) = Saver<ShellFeedback, String>(
            save = { it.openKey },
            restore = { key -> ShellFeedback(services.feedbackSession()).apply { openKey = key } },
        )
    }
}
