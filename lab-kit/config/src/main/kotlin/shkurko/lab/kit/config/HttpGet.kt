package shkurko.lab.kit.config

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Небольшой ответ целиком в память — страница папки, конфиг. Большой файл — сразу на диск, [httpGet] с `out`. */
suspend fun httpGet(url: String, io: CoroutineDispatcher): ByteArray =
    ByteArrayOutputStream().also { httpGet(url, it, io) }.toByteArray()

/**
 * GET с переходами по редиректам (Диск отдаёт файлы через них), ответ — в [out]; не 200 — [IOException].
 * [onProgress] — проценты, если сервер сказал размер. Отмена корутины прерывает загрузку.
 */
suspend fun httpGet(url: String, out: OutputStream, io: CoroutineDispatcher, onProgress: (Int) -> Unit = {}): Unit =
    withContext(io) {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        // без сжатия: со сжатием сервер не сообщает размер, и шкала загрузки стоит на 0 %
        connection.setRequestProperty("Accept-Encoding", "identity")
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            var loaded = 0L
            connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var read = input.read(buffer)
                while (read >= 0) {
                    ensureActive() // чтение блокирующее, само отмену не заметит
                    out.write(buffer, 0, read)
                    loaded += read
                    if (total > 0) onProgress((loaded * 100 / total).toInt())
                    read = input.read(buffer)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

private const val TIMEOUT_MS = 20_000
