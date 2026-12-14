package shkurko.lab.kit.shell

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackDraftStore
import shkurko.lab.kit.feedback.FeedbackOutbox

/**
 * Отзывы, пока приложение открыто: о чём их оставляют, черновики (правила — в [FeedbackDraftStore]), когда черновик
 * уходит и что забыть при сбросе. Отзыв — всегда о [FeedbackSubject]: карточке теории, шаге урока.
 *
 * @param scope приложения: экран можно закрыть, отправка продолжится.
 * @param toFeedback строка таблицы из черновика: автора, версию и время знает приложение.
 */
internal class FeedbackSession(
    private val outbox: FeedbackOutbox,
    private val scope: CoroutineScope,
    private val toFeedback: (FeedbackSubject, FeedbackDraft) -> Feedback,
) {
    private val draftStore = FeedbackDraftStore()

    val drafts: StateFlow<Map<String, FeedbackDraft>> get() = draftStore.drafts

    /** Отправленные отзывы. */
    val history: StateFlow<List<Feedback>> get() = outbox.history

    /** То, о чём оставляют отзыв, по ключу черновика — всё, что показывали с кнопкой отзыва. */
    val subjects: StateFlow<Map<String, FeedbackSubject>>
        field = MutableStateFlow<Map<String, FeedbackSubject>>(emptyMap())

    /** На экране появилась кнопка отзыва о [subject]. */
    fun show(subject: FeedbackSubject) = subjects.update { it + (subject.key to subject) }

    /** Ушли с карточки или экрана — её черновик отправляется. */
    fun leave(key: String) {
        draftStore.take(key)?.let { send(key, it) }
    }

    /** Приложение ушло в фон — отправляем все черновики: процесс могут выгрузить, а живут они в памяти. */
    fun sendAll() = draftStore.takeAll().forEach { (key, draft) -> send(key, draft) }

    /** С чем открыть шторку. */
    fun initialFor(key: String, history: List<Feedback>): FeedbackDraft = draftStore.initialFor(key, history)

    /** Шторку закрыли с [draft], а открыли с [initial]. */
    fun close(key: String, initial: FeedbackDraft, draft: FeedbackDraft) = draftStore.close(key, initial, draft)

    /** Сброс прогресса: забыть отзывы с ключами [keys] ([FeedbackSubject.key]) и их черновики. */
    fun forget(keys: Set<String>) {
        draftStore.forget(keys)
        scope.launch { outbox.forget(keys) }
    }

    /** Скрытый сброс всего прогресса: забыть все оценки и черновики. */
    fun forgetAll() = forget(history.value.map { it.key }.toSet() + drafts.value.keys)

    private fun send(key: String, draft: FeedbackDraft) {
        val subject = subjects.value[key] ?: return
        val feedback = toFeedback(subject, draft)
        scope.launch { outbox.submit(feedback) }
    }
}
