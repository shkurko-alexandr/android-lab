package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import kotlinx.coroutines.launch
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackDraftStore
import shkurko.lab.kit.feedback.FeedbackSheet

/** Открытая шторка переживает поворот: сохраняется только ключ, набранное хранит сама шторка. */
@Composable
internal fun rememberShellFeedback(services: LabServices): ShellFeedback = rememberSaveable(
    services,
    saver = ShellFeedback.saver(services),
) { ShellFeedback(services) }

/**
 * Отзывы в каркасе: черновики (правила — в [FeedbackDraftStore]), какая шторка открыта, отправка. Отзыв — всегда о
 * [FeedbackSubject]: карточке теории, шаге урока. Черновик уходит, когда ушли с карточки или экрана курса и когда
 * приложение ушло в фон: черновики живут в памяти.
 */
@Stable
internal class ShellFeedback(private val services: LabServices) {
    private val drafts = FeedbackDraftStore()

    /**
     * То, о чём оставляют отзыв, по ключу черновика: из него строится строка таблицы. Состояние — чтобы шторка,
     * открытая до поворота, появилась, как только экран снова покажет свою кнопку.
     */
    private val subjects = mutableStateMapOf<String, FeedbackSubject>()

    /** Открыта шторка отзыва — ключ черновика. */
    private var openKey by mutableStateOf<String?>(null)

    fun sendAll() = drafts.takeAll().forEach { (key, draft) -> send(key, draft) }

    /** Сброс прогресса курса: забыть отзывы с ключами [keys] ([FeedbackSubject.key]) и их черновики. */
    fun forget(keys: Set<String>) {
        drafts.forget(keys)
        services.appScope.launch { services.feedback.forget(keys) }
    }

    /** Скрытый сброс всего прогресса: забыть все оценки и черновики. */
    fun forgetAll() = forget(services.feedback.history.value.map { it.key }.toSet() + drafts.drafts.value.keys)

    /** Отправленные отзывы — есть ли отзыв на ключ; их показывает звезда. */
    @Composable
    private fun sentKeys(): Set<String> {
        val history by services.feedback.history.collectAsStateWithLifecycle()
        return remember(history) { history.map { it.key }.toSet() }
    }

    @Composable
    private fun draftKeys(): Set<String> {
        val map by drafts.drafts.collectAsStateWithLifecycle()
        return map.keys
    }

    /** Что есть забыть при сбросе: ключи отправленных оценок и черновиков. */
    @Composable
    fun ratedKeys(): Set<String> = sentKeys() + draftKeys()

    /** Кнопка отзыва. Ушли с карточки или экрана (опыт сменился) — черновик отправляется. */
    @Composable
    fun Star(about: FeedbackSubject) {
        DisposableEffect(about.key) {
            subjects[about.key] = about
            onDispose { drafts.take(about.key)?.let { send(about.key, it) } }
        }
        FeedbackIconButton(
            draft = about.key in draftKeys(),
            sent = about.key in sentKeys(),
            onClick = { openKey = about.key },
        )
    }

    /** Открытая шторка отзыва. */
    @Composable
    fun Sheets() {
        val history by services.feedback.history.collectAsStateWithLifecycle()
        openKey?.let { subjects[it] }?.let { subject ->
            val initial = drafts.initialFor(subject.key, history)
            FeedbackSheet(
                title = subject.title,
                subject = subject.subject,
                hasCode = subject.hasCode,
                hasAnalogy = subject.hasAnalogy,
                textLabel = subject.textLabel,
                hasTrace = subject.hasTrace,
                initial = initial,
                onClose = { draft ->
                    drafts.close(subject.key, initial, draft)
                    openKey = null
                },
            )
        }
    }

    private fun send(key: String, draft: FeedbackDraft) {
        val subject = subjects[key] ?: return
        val feedback = subject.feedback(
            draft,
            services.feedbackUser.author,
            services.buildInfo.versionName,
            Instant.now().toString(),
        )
        // в scope приложения: экран можно закрыть, отправка продолжится
        services.appScope.launch { services.feedback.submit(feedback) }
    }

    companion object {
        fun saver(services: LabServices) = Saver<ShellFeedback, String>(
            save = { it.openKey },
            restore = { key -> ShellFeedback(services).apply { openKey = key } },
        )
    }
}
