package shkurko.lab.kit.feedback

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonArray

/** Куда отправлять отзывы. Интерфейс — чтобы в тестах подставить фейк без сети. */
fun interface FeedbackSender {
    /** true — вся пачка дошла и её можно убрать из очереди. */
    suspend fun send(batch: List<Feedback>): Boolean
}

/**
 * Отправка в Google-таблицу через веб-приложение Apps Script (docs/setup/FEEDBACK.md): пачка — один запрос,
 * каждый запрос к скрипту стоит 1–4 с.
 * Поля уходят HTML-формой: `_action=batch`, `_columns` — порядок колонок, `_rows` — JSON-массив строк,
 * каждая — значения в порядке `_columns`.
 *
 * Без библиотек — HttpURLConnection. Он блокирующий, поэтому вызов обёрнут в runInterruptible на IO:
 * поток не занимает main, а отмена корутины прерывает и сам запрос.
 */
class SheetsFeedbackSender(private val url: String, private val io: CoroutineDispatcher = Dispatchers.IO) :
    FeedbackSender {

    override suspend fun send(batch: List<Feedback>): Boolean = runInterruptible(io) {
        val rows = buildJsonArray { batch.forEach { f -> addJsonArray { f.values().forEach { add(it) } } } }
        val fields = listOf(
            "_action" to "batch",
            "_columns" to Feedback.COLUMNS.joinToString(","),
            "_rows" to rows.toString(),
        )
        val body = fields.joinToString("&") { (key, value) -> key + "=" + URLEncoder.encode(value, "UTF-8") }
        try {
            // Скрипт старой версии на `_action=batch` отвечает «ok»: пачку он не записал — значит, не дошла
            post(body) == "batch:${batch.size}"
        } catch (ignored: IOException) {
            false // нет сети, Google недоступен — отзывы остаются в очереди
        }
    }

    /** Ответ скрипта или null, если сервер ответил ошибкой. */
    private fun post(body: String): String? {
        val connection = open(url)
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            // Apps Script отвечает редиректом на googleusercontent.com, ответ скрипта — там.
            // Сами идём туда GET-ом: строки к этому моменту записаны, POST повторять нельзя.
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            connection.outputStream.use { it.write(body.toByteArray()) }
            return when (connection.responseCode) {
                in 300..399 -> connection.getHeaderField("Location")?.let(::get)
                in 200..299 -> connection.answer()
                else -> null
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun get(location: String): String? {
        val connection = open(location)
        try {
            return if (connection.responseCode in 200..299) connection.answer() else null
        } finally {
            connection.disconnect()
        }
    }

    private fun open(address: String) = (URL(address).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 15_000
    }

    private fun HttpURLConnection.answer() = inputStream.use { it.readBytes().decodeToString().trim() }
}
