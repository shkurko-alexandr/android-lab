package shkurko.lab.kit.feedback

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** Куда отправлять отзыв. Интерфейс — чтобы в тестах подставить фейк без сети. */
fun interface FeedbackSender {
    /** true — отзыв дошёл и его можно убрать из очереди. */
    suspend fun send(feedback: Feedback): Boolean
}

/**
 * Отправка в Google-таблицу через веб-приложение Apps Script (docs/setup/FEEDBACK.md).
 * Поля уходят обычной HTML-формой: в скрипте их видно как e.parameter.cardId и т.д.
 * Служебные поля (на `_`, в таблицу не пишутся): `_columns` — порядок колонок (в e.parameter порядок теряется,
 * а по нему скрипт расставляет заголовки нового листа), `_sheet` — на какой лист писать ([Feedback.sheet]).
 *
 * Без библиотек — HttpURLConnection. Он блокирующий, поэтому вызов обёрнут в runInterruptible на IO:
 * поток не занимает main, а отмена корутины прерывает и сам запрос.
 */
class SheetsFeedbackSender(private val url: String, private val io: CoroutineDispatcher = Dispatchers.IO) :
    FeedbackSender {

    override suspend fun send(feedback: Feedback): Boolean = runInterruptible(io) {
        val fields = Feedback.COLUMNS.zip(feedback.values()) +
            ("_columns" to Feedback.COLUMNS.joinToString(",")) +
            ("_sheet" to feedback.sheet())
        val body = fields.joinToString("&") { (key, value) -> key + "=" + URLEncoder.encode(value, "UTF-8") }
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            // Apps Script отвечает редиректом на googleusercontent.com — к этому моменту строка уже записана.
            // Не идём по редиректу: иначе POST превратится в повторный запрос.
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            connection.outputStream.use { it.write(body.toByteArray()) }
            connection.responseCode in 200..399
        } catch (ignored: IOException) {
            false // нет сети, Google недоступен — отзыв остаётся в очереди
        } finally {
            connection.disconnect()
        }
    }
}
