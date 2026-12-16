package shkurko.lab.kit.feedback

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Хранилище отзывов — два CSV-файла в [dir]:
 * - history.csv — все отзывы (для отметки «карточка оценена»);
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

    val history: StateFlow<List<Feedback>>
        field = MutableStateFlow<List<Feedback>>(emptyList())

    val outbox: StateFlow<List<Feedback>>
        field = MutableStateFlow<List<Feedback>>(emptyList())

    private var loaded = false

    /** Прочитать файлы — один раз; повторный вызов ничего не делает. */
    internal fun load() {
        if (loaded) return
        history.value = read(historyFile)
        outbox.value = read(outboxFile)
        loaded = true
    }

    internal fun add(feedback: Feedback) {
        load()
        history.update { it + feedback }
        outbox.update { it + feedback }
        write(historyFile, history.value)
        write(outboxFile, outbox.value)
    }

    /** Убрать из очереди то, что дошло до таблицы. */
    internal fun markSent(sent: List<Feedback>) {
        load()
        outbox.update { it - sent.toSet() }
        write(outboxFile, outbox.value)
    }

    /**
     * Забыть отзывы с ключами [keys] ([Feedback.key]) — при сбросе прогресса: оценки к прошлому прохождению
     * больше не подставляются. Очередь не трогаем — неотправленное всё равно уйдёт в таблицу.
     */
    internal fun forget(keys: Set<String>) {
        load()
        history.update { all -> all.filterNot { it.key in keys } }
        write(historyFile, history.value)
    }

    private fun read(file: File): List<Feedback> =
        if (file.exists()) FeedbackCsv.parse(file.readText()) else emptyList()

    /** Пишем рядом и подменяем: убьют процесс посреди записи — прежний файл цел, неотправленное не пропадёт. */
    private fun write(file: File, items: List<Feedback>) {
        val next = File(file.path + ".tmp")
        next.writeText(FeedbackCsv.document(items))
        Files.move(next.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }
}
