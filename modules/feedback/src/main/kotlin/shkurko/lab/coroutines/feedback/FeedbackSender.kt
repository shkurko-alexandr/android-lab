package shkurko.lab.coroutines.feedback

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
 * Отправка в Google-таблицу через веб-приложение Apps Script (docs/FEEDBACK.md).
 * Поля уходят обычной HTML-формой: в скрипте их видно как e.parameter.cardId и т.д.
 *
 * Без библиотек — HttpURLConnection. Он блокирующий, поэтому вызов обёрнут в runInterruptible на IO:
 * поток не занимает main, а отмена корутины прерывает и сам запрос.
 */
class SheetsFeedbackSender(private val url: String, private val io: CoroutineDispatcher = Dispatchers.IO) :
    FeedbackSender {

    override suspend fun send(feedback: Feedback): Boolean = runInterruptible(io) {
        val body = Feedback.COLUMNS.zip(feedback.values()).joinToString("&") { (key, value) ->
            key + "=" + URLEncoder.encode(value, "UTF-8")
        }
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
        } catch (e: java.io.IOException) {
            false // нет сети, Google недоступен — отзыв остаётся в очереди
        } finally {
            connection.disconnect()
        }
    }
}
