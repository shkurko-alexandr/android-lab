package shkurko.lab.kit.config

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * GET с переходами по редиректам (Диск отдаёт файлы через них); не 200 — [IOException].
 * [onProgress] — проценты, если сервер сказал размер.
 */
suspend fun httpGet(url: String, io: CoroutineDispatcher, onProgress: (Int) -> Unit = {}): ByteArray =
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
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var read = input.read(buffer)
                while (read >= 0) {
                    out.write(buffer, 0, read)
                    if (total > 0) onProgress((out.size() * 100 / total).toInt())
                    read = input.read(buffer)
                }
            }
            out.toByteArray()
        } finally {
            connection.disconnect()
        }
    }

private const val TIMEOUT_MS = 20_000
