package shkurko.lab.kit.feedback

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Настоящий HTTP на локальном сервере: поля формы и ответ-редирект, как у Apps Script. */
class SheetsFeedbackSenderTest {

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val received = mutableListOf<Map<String, String>>()

    private val feedback = Feedback(
        "2026-10-19T12:00:00Z", "0.11.0", "Аня", "abc", "Pixel", "15", "Основы", "Корутины", "Job",
        PartRatings(
            text = 4,
        ),
        "Пример бы & побольше = лучше",
    )

    private fun start(status: Int): String {
        server.createContext("/exec") { exchange ->
            val body = exchange.requestBody.readBytes().decodeToString()
            received += body.split("&").associate { pair ->
                val (k, v) = pair.split("=", limit = 2)
                k to URLDecoder.decode(v, "UTF-8")
            }
            if (status == 302) exchange.responseHeaders.add("Location", "https://example.com/done")
            exchange.sendResponseHeaders(status, -1)
            exchange.close()
        }
        server.start()
        return "http://127.0.0.1:${server.address.port}/exec"
    }

    @AfterEach
    fun stop() = server.stop(0)

    @Test
    fun fieldsArePostedAsFormAndAppsScriptRedirectIsSuccess() = runBlocking {
        val sender = SheetsFeedbackSender(start(302))
        assertTrue(sender.send(feedback))
        assertEquals(1, received.size) // по редиректу не пошли — запрос один
        assertEquals("Пример бы & побольше = лучше", received[0]["comment"])
        assertEquals("4", received[0]["textRating"])
        assertEquals(Feedback.COLUMNS.toSet() + "_columns" + "_sheet", received[0].keys)
        // лист выбирает приложение: вид отзыва и минорная версия
        assertEquals("theory-0.11.X", received[0]["_sheet"])
        // порядок колонок для заголовков нового листа
        assertEquals(Feedback.COLUMNS.joinToString(","), received[0]["_columns"])
    }

    @Test
    fun serverErrorKeepsFeedbackQueued() = runBlocking {
        assertFalse(SheetsFeedbackSender(start(500)).send(feedback))
    }

    @Test
    fun noServerReturnsFalseWithoutException() = runBlocking {
        assertFalse(SheetsFeedbackSender("http://127.0.0.1:1/exec").send(feedback))
    }
}
