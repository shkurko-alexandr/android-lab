package shkurko.lab.kit.config

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Настоящий HTTP-сервер на localhost: проверяем, как ведёт себя HttpURLConnection, а не свою подмену. */
class HttpGetTest {

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply { start() }
    private val root = "http://${server.address.address.hostAddress}:${server.address.port}"

    // больше буфера чтения: проценты приходят несколько раз
    private val file = ByteArray(300_000) { it.toByte() }

    @AfterEach
    fun stopServer() = server.stop(0)

    private fun on(path: String, answer: (HttpExchange) -> Unit) {
        server.createContext(path) { exchange -> exchange.use(answer) }
    }

    private fun HttpExchange.send(bytes: ByteArray, length: Long = bytes.size.toLong()) {
        sendResponseHeaders(200, length)
        responseBody.write(bytes)
    }

    @Test
    fun followsRedirectToFile() = runTest {
        on("/file") { it.send(file) }
        on("/download") {
            it.responseHeaders.add("Location", "$root/file")
            it.sendResponseHeaders(302, -1)
        }
        assertEquals(file.toList(), httpGet("$root/download", Dispatchers.IO).toList())
    }

    @Test
    fun progressGrowsToHundredPercent() = runTest {
        on("/file") { it.send(file) }
        val progress = mutableListOf<Int>()
        httpGet("$root/file", ByteArrayOutputStream(), Dispatchers.IO) { progress += it }

        assertEquals(progress.sorted(), progress)
        assertEquals(100, progress.last())
        assertTrue(progress.first() < 100, "проценты пришли только в конце: $progress")
    }

    @Test
    fun withoutSizeFromServerFileIsReadWithoutProgress() = runTest {
        on("/file") { it.send(file, length = 0) } // 0 — размер не объявлен (chunked)
        val progress = mutableListOf<Int>()
        val out = ByteArrayOutputStream()
        httpGet("$root/file", out, Dispatchers.IO) { progress += it }

        assertEquals(file.size, out.size())
        assertEquals(emptyList<Int>(), progress)
    }

    @Test
    fun asksForUncompressedFileOtherwiseSizeIsUnknown() = runTest {
        var encoding: String? = null
        on("/file") {
            encoding = it.requestHeaders.getFirst("Accept-Encoding")
            it.send(file)
        }
        httpGet("$root/file", Dispatchers.IO)
        assertEquals("identity", encoding)
    }

    @Test
    fun cancelledDownloadStopsReading() = runTest {
        on("/file") { it.send(file) }
        val out = ByteArrayOutputStream()
        launch { httpGet("$root/file", out, Dispatchers.IO) { cancel() } }.join()

        assertTrue(out.size() < file.size, "загрузку отменили на первом куске, а файл скачан целиком")
    }

    @Test
    fun notFoundIsIoException() = runTest {
        on("/missing") { it.sendResponseHeaders(404, -1) }
        val error = runCatching { httpGet("$root/missing", Dispatchers.IO) }.exceptionOrNull()
        assertTrue(error is IOException, "ждали IOException, а пришло $error")
    }
}
