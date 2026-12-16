package shkurko.lab.kit.feedback

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Отзывы: сохранить локально и отправить очередь.
 * [sender] = null — адрес таблицы не настроен: отзывы копятся в очереди, достать их можно только через `run-as`.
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

    /** Можно ли отправлять: адрес таблицы задан. Нет — очередь копится и не уходит. */
    val canSend: Boolean get() = sender != null

    /** Чем кончилась последняя отправка — для строки очереди на главном. */
    val status: StateFlow<SendStatus>
        field = MutableStateFlow(SendStatus.Idle)

    /** Прочитать сохранённые отзывы — на старте приложения, до первого показа истории. */
    suspend fun load() {
        mutex.withLock { withContext(io) { store.load() } }
    }

    suspend fun submit(feedback: Feedback) {
        mutex.withLock { withContext(io) { store.add(feedback) } }
        flush()
    }

    /** Забыть отзывы в истории — [FeedbackStore.forget]. */
    suspend fun forget(keys: Set<String>) {
        mutex.withLock { withContext(io) { store.forget(keys) } }
    }

    /**
     * Отправить очередь пачками по [BATCH_SIZE], по порядку. Первая неудача — стоп: сети нет, попробуем в следующий раз
     * (новый отзыв, запуск, возврат в приложение, появилась сеть, «Отправить сейчас»).
     */
    suspend fun flush() {
        val sender = sender ?: return
        mutex.withLock {
            withContext(io) { store.load() }
            if (store.outbox.value.isEmpty()) return
            status.value = SendStatus.Sending
            var failed = false
            try {
                for (batch in store.outbox.value.chunked(BATCH_SIZE)) {
                    if (!sender.send(batch)) {
                        failed = true
                        break
                    }
                    withContext(io) { store.markSent(batch) }
                }
            } finally {
                status.value = if (failed) SendStatus.Failed else SendStatus.Idle
            }
        }
    }

    companion object {
        /** Отзывов в одном запросе: со снимками текста карточек это десятки килобайт, запрос не затягивается. */
        const val BATCH_SIZE = 20
    }
}

/** Последняя отправка очереди: [Failed] — что-то не ушло, остаток ждёт следующей попытки. */
enum class SendStatus { Idle, Sending, Failed }
