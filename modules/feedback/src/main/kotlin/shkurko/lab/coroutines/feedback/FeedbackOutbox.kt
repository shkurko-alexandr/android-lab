package shkurko.lab.coroutines.feedback

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Отзывы: сохранить локально и отправить очередь.
 * [sender] = null — адрес таблицы не настроен, работает только экспорт в CSV.
 *
 * flush() может прийти одновременно (старт приложения + новый отзыв).
 * Mutex не даёт двум отправкам взять одну и ту же очередь — иначе отзыв ушёл бы дважды.
 */
class FeedbackOutbox(private val store: FeedbackStore, private val sender: FeedbackSender?) {
    private val mutex = Mutex()

    val history get() = store.history
    val outbox get() = store.outbox

    suspend fun submit(feedback: Feedback) {
        mutex.withLock { store.add(feedback) }
        flush()
    }

    /** Отправить очередь по порядку. Первая неудача — стоп: сети нет, попробуем в следующий раз. */
    suspend fun flush() {
        val sender = sender ?: return
        mutex.withLock {
            for (feedback in store.outbox.value) {
                if (!sender.send(feedback)) break
                store.markSent(feedback)
            }
        }
    }
}
