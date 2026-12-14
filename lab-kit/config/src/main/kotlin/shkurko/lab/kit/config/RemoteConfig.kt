package shkurko.lab.kit.config

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Конфиг курса с Диска — `config.json` из папки [folderId]. Последний удачный хранится в [cacheFile]: без сети берём его.
 * Папка, а не id файла: при новой загрузке файла id меняется. Файл читается и пишется на [io], в конструкторе — ничего:
 * его вызывает Application.onCreate.
 *
 * @param folderId id папки `data/<курс>/config` (`config.folder` в local.properties курса); null — конфига нет.
 * @param fetch GET по адресу; не 200 и нет сети — [IOException].
 */
class RemoteConfig(
    private val cacheFile: File,
    private val folderId: String?,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val fetch: suspend (String) -> ByteArray = { httpGet(it, io) },
) {
    /** Свежий конфиг; нет сети, нет файла или он битый — последний удачный; null — такого ещё не было. */
    suspend fun load(): CourseConfig? {
        val folder = folderId?.takeIf { it.isNotBlank() } ?: return null
        val text = download(folder)
        val fresh = text?.let(CourseConfig::parse)
        return withContext(io) {
            if (fresh == null) {
                readCache()
            } else {
                saveCache(text)
                fresh
            }
        }
    }

    private suspend fun download(folder: String): String? = try {
        val files = DriveFolder.parseListing(String(fetch(DriveFolder.listingUrl(folder))))
        files[FILE_NAME]?.let { id -> String(fetch(DriveFolder.downloadUrl(id))) }
    } catch (ignored: IOException) {
        null
    }

    private fun readCache(): CourseConfig? = try {
        cacheFile.takeIf { it.exists() }?.readText()?.let(CourseConfig::parse)
    } catch (ignored: IOException) {
        null
    }

    /** Пишем рядом и подменяем: убьют процесс посреди записи — прежний файл цел. */
    private fun saveCache(text: String) {
        try {
            cacheFile.parentFile?.mkdirs()
            val next = File(cacheFile.path + ".tmp")
            next.writeText(text)
            Files.move(next.toPath(), cacheFile.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } catch (ignored: IOException) {
            // нет места: свежий конфиг уже прочитан, без кэша обойдёмся до следующей проверки
        }
    }

    private companion object {
        const val FILE_NAME = "config.json"
    }
}
