package shkurko.lab.kit.feedback

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Отзывы: сохранить локально и отправить очередь.
 * [sender] = null — адрес таблицы не настроен, работает только экспорт в CSV.
 *
 * flush() может прийти одновременно (старт приложения + новый отзыв).
 * Mutex не даёт двум отправкам взять одну и ту же очередь — иначе отзыв ушёл бы дважды.
 * Файлы [FeedbackStore] читаются и пишутся на IO: вызывать можно откуда угодно, в том числе с main.
 */
class FeedbackOutbox(
    private val store: FeedbackStore,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val sender: FeedbackSender?,
) {
    private val mutex = Mutex()

    val history get() = store.history
    val outbox get() = store.outbox

    /** Прочитать сохранённые отзывы — на старте приложения, до первого показа истории. */
    suspend fun load() {
        mutex.withLock { withContext(io) { store.load() } }
    }

    suspend fun submit(feedback: Feedback) {
        mutex.withLock { withContext(io) { store.add(feedback) } }
        flush()
    }

    /** Забыть отзывы темы в истории — [FeedbackStore.forget]. */
    suspend fun forget(kind: FeedbackKind, topic: String?) {
        mutex.withLock { withContext(io) { store.forget(kind, topic) } }
    }

    /** Отправить очередь по порядку. Первая неудача — стоп: сети нет, попробуем в следующий раз. */
    suspend fun flush() {
        val sender = sender ?: return
        mutex.withLock {
            withContext(io) { store.load() }
            for (feedback in store.outbox.value) {
                if (!sender.send(feedback)) break
                withContext(io) { store.markSent(feedback) }
            }
        }
    }
}
