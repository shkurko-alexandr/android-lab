package shkurko.lab.kit.feedback

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URLDecoder
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Настоящий HTTP на локальном сервере: поля формы и ответ через редирект, как у Apps Script. */
class SheetsFeedbackSenderTest {

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    private val posts = mutableListOf<Map<String, String>>()

    private fun feedback(comment: String) = Feedback(
        "2026-10-19T12:00:00Z", "0.11.0", "Аня", "abc", "Pixel", "15", "Основы", "Корутины", "Job",
        PartRatings(mapOf(RatedPart.Text to 4)),
        comment,
    )

    private val batch = listOf(feedback("Пример бы & побольше = \"лучше\""), feedback("второй"))

    /** Скрипт: POST → редирект на /answer, там его ответ [answer]. [postStatus] не 302 — ошибка без редиректа. */
    private fun start(answer: (rows: Int) -> String, postStatus: Int = 302): String {
        server.createContext("/exec") { exchange ->
            val body = exchange.requestBody.readBytes().decodeToString()
            val fields = body.split("&").associate { pair ->
                val (k, v) = pair.split("=", limit = 2)
                k to URLDecoder.decode(v, "UTF-8")
            }
            posts += fields
            val rows = Json.parseToJsonElement(fields["_rows"] ?: "[]").jsonArray.size
            exchange.responseHeaders.add("Location", "http://127.0.0.1:${server.address.port}/answer?rows=$rows")
            exchange.sendResponseHeaders(postStatus, -1)
            exchange.close()
        }
        server.createContext("/answer") { exchange ->
            val rows = exchange.requestURI.query.substringAfter("rows=").toInt()
            val bytes = answer(rows).toByteArray()
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        return "http://127.0.0.1:${server.address.port}/exec"
    }

    @AfterEach
    fun stop() = server.stop(0)

    @Test
    fun batchIsOnePostWithRowsInColumnOrder() = runTest {
        val sender = SheetsFeedbackSender(start({ "batch:$it" }))
        assertTrue(sender.send(batch))
        assertEquals(1, posts.size) // POST не повторили, ответ забрали GET-ом
        val post = posts.single()
        assertEquals("batch", post["_action"])
        assertEquals(Feedback.COLUMNS.joinToString(","), post["_columns"])
        val rows = Json.parseToJsonElement(post.getValue("_rows")).jsonArray
        assertEquals(2, rows.size)
        val first = rows[0].jsonArray.map { it.jsonPrimitive.content }
        assertEquals(batch[0].values(), first)
        assertEquals("Пример бы & побольше = \"лучше\"", first[Feedback.COLUMNS.indexOf("comment")])
    }

    @Test
    fun oldScriptAnswerKeepsFeedbackQueued() = runTest {
        // старый скрипт пачку не понимает: пишет пустую строку и отвечает «ok»
        assertFalse(SheetsFeedbackSender(start({ "ok" })).send(batch))
    }

    @Test
    fun partialAnswerKeepsFeedbackQueued() = runTest {
        assertFalse(SheetsFeedbackSender(start({ "batch:${it - 1}" })).send(batch))
    }

    @Test
    fun serverErrorKeepsFeedbackQueued() = runTest {
        assertFalse(SheetsFeedbackSender(start({ "batch:$it" }, postStatus = 500)).send(batch))
    }

    @Test
    fun noServerReturnsFalseWithoutException() = runTest {
        assertFalse(SheetsFeedbackSender("http://127.0.0.1:1/exec").send(batch))
    }
}
