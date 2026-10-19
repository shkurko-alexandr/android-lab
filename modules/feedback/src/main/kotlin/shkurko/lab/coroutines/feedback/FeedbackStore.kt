package shkurko.lab.coroutines.feedback

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Хранилище отзывов — два CSV-файла в [dir]:
 * - history.csv — все отзывы (для экспорта и отметки «карточка оценена»);
 * - outbox.csv — ещё не отправленные в таблицу.
 *
 * Отзыв сначала сохраняется здесь и только потом отправляется: без сети ничего не теряется.
 * Обычный Kotlin без Android — поэтому легко тестируется во временной папке.
 * Вызовы методов не потокобезопасны: снаружи их сериализует FeedbackOutbox (Mutex) или main-поток.
 */
class FeedbackStore(dir: File) {
    private val historyFile = File(dir, "feedback_history.csv")
    private val outboxFile = File(dir, "feedback_outbox.csv")

    private val _history = MutableStateFlow(read(historyFile))
    val history: StateFlow<List<Feedback>> = _history.asStateFlow()

    private val _outbox = MutableStateFlow(read(outboxFile))
    val outbox: StateFlow<List<Feedback>> = _outbox.asStateFlow()

    fun add(feedback: Feedback) {
        _history.update { it + feedback }
        _outbox.update { it + feedback }
        write(historyFile, _history.value)
        write(outboxFile, _outbox.value)
    }

    /** Убрать из очереди то, что дошло до таблицы. */
    fun markSent(sent: Feedback) {
        _outbox.update { it - sent }
        write(outboxFile, _outbox.value)
    }

    private fun read(file: File): List<Feedback> =
        if (file.exists()) FeedbackCsv.parse(file.readText()) else emptyList()

    private fun write(file: File, items: List<Feedback>) = file.writeText(FeedbackCsv.document(items))
}
