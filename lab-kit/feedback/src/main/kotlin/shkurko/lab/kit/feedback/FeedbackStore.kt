package shkurko.lab.kit.feedback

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
 * Вызовы методов не потокобезопасны: снаружи их сериализует FeedbackOutbox (Mutex) и уводит с main —
 * история только растёт, и чтение на старте подвешивало бы первый экран.
 * Файлы читаются не в конструкторе, а в [load] (или при первой записи); до этого списки пустые.
 */
class FeedbackStore(dir: File) {
    private val historyFile = File(dir, "feedback_history.csv")
    private val outboxFile = File(dir, "feedback_outbox.csv")

    private val _history = MutableStateFlow<List<Feedback>>(emptyList())
    val history: StateFlow<List<Feedback>> = _history.asStateFlow()

    private val _outbox = MutableStateFlow<List<Feedback>>(emptyList())
    val outbox: StateFlow<List<Feedback>> = _outbox.asStateFlow()

    private var loaded = false

    /** Прочитать файлы — один раз; повторный вызов ничего не делает. */
    fun load() {
        if (loaded) return
        _history.value = read(historyFile)
        _outbox.value = read(outboxFile)
        loaded = true
    }

    fun add(feedback: Feedback) {
        load()
        _history.update { it + feedback }
        _outbox.update { it + feedback }
        write(historyFile, _history.value)
        write(outboxFile, _outbox.value)
    }

    /** Убрать из очереди то, что дошло до таблицы. */
    fun markSent(sent: Feedback) {
        load()
        _outbox.update { it - sent }
        write(outboxFile, _outbox.value)
    }

    /**
     * Забыть отзывы вида [kind] темы [topic] (null — всех тем) — при сбросе прогресса: оценки к прошлому прохождению
     * больше не подставляются. Очередь не трогаем — неотправленное всё равно уйдёт в таблицу.
     */
    fun forget(kind: FeedbackKind, topic: String?) {
        load()
        _history.update { all -> all.filterNot { it.kind == kind && (topic == null || it.topic == topic) } }
        write(historyFile, _history.value)
    }

    private fun read(file: File): List<Feedback> =
        if (file.exists()) FeedbackCsv.parse(file.readText()) else emptyList()

    private fun write(file: File, items: List<Feedback>) = file.writeText(FeedbackCsv.document(items))
}
