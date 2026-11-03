package shkurko.lab.kit.config

import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers

/**
 * Конфиг курса с Диска: [refresh] читает `config.json` из папки [folderId], [current] — последний удачный.
 * Он хранится в [cacheFile]: без сети берём его. Папка, а не id файла: при новой загрузке файла id меняется.
 *
 * @param folderId id папки `data/<курс>/config` (`config.folder` в local.properties курса); null — конфига нет.
 * @param fetch GET по адресу; не 200 и нет сети — [IOException].
 */
class RemoteConfig(
    private val cacheFile: File,
    private val folderId: String?,
    private val fetch: suspend (String) -> ByteArray = { httpGet(it, Dispatchers.IO) },
) {
    /** Последний удачно прочитанный конфиг; null — ни разу не читали или конфига нет. */
    var current: CourseConfig? = cacheFile.takeIf { it.exists() }?.readText()?.let(CourseConfig::parse)
        private set

    /** Перечитать с Диска. Нет сети, нет файла или он битый — остаётся прежний [current]. */
    suspend fun refresh() {
        val folder = folderId?.takeIf { it.isNotBlank() } ?: return
        val text = try {
            val files = DriveFolder.parseListing(String(fetch(DriveFolder.listingUrl(folder))))
            val id = files[FILE_NAME] ?: return
            String(fetch(DriveFolder.downloadUrl(id)))
        } catch (ignored: IOException) {
            return
        }
        val parsed = CourseConfig.parse(text) ?: return
        current = parsed
        cacheFile.parentFile?.mkdirs()
        cacheFile.writeText(text)
    }

    private companion object {
        const val FILE_NAME = "config.json"
    }
}
