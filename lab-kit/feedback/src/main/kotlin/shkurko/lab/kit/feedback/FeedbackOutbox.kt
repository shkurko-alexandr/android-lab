package shkurko.lab.kit.feedback

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    /** Можно ли отправлять: адрес таблицы задан. Нет — очередь копится, уходит только файлом. */
    val canSend: Boolean get() = sender != null

    private val _status = MutableStateFlow(SendStatus.Idle)

    /** Чем кончилась последняя отправка — для строки очереди на главном. */
    val status: StateFlow<SendStatus> = _status.asStateFlow()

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

    /**
     * Отправить очередь по порядку. Первая неудача — стоп: сети нет, попробуем в следующий раз
     * (новый отзыв, запуск, появилась сеть, «Отправить сейчас»).
     */
    suspend fun flush() {
        val sender = sender ?: return
        mutex.withLock {
            withContext(io) { store.load() }
            if (store.outbox.value.isEmpty()) return
            _status.value = SendStatus.Sending
            var failed = false
            try {
                for (feedback in store.outbox.value) {
                    if (!sender.send(feedback)) {
                        failed = true
                        break
                    }
                    withContext(io) { store.markSent(feedback) }
                }
            } finally {
                _status.value = if (failed) SendStatus.Failed else SendStatus.Idle
            }
        }
    }
}

/** Последняя отправка очереди: [Failed] — что-то не ушло, остаток ждёт следующей попытки. */
enum class SendStatus { Idle, Sending, Failed }
