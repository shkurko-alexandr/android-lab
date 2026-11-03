package shkurko.lab.kit.config

import android.content.Context
import androidx.core.content.edit
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * Конфиг курса с Диска: [refresh] читает `config.json` из папки [folderId], [current] — последний удачный.
 * Он хранится в prefs: без сети берём его. Папка, а не id файла: при новой загрузке файла id меняется.
 *
 * @param folderId id папки `data/<курс>/config` (`config.folder` в local.properties курса); null — конфига нет.
 */
class RemoteConfig(
    context: Context,
    private val folderId: String?,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val prefs = context.getSharedPreferences("config", Context.MODE_PRIVATE)

    /** Последний удачно прочитанный конфиг; null — ни разу не читали или конфига нет. */
    var current: CourseConfig? = prefs.getString(CACHED, null)?.let(CourseConfig::parse)
        private set

    /** Перечитать с Диска. Нет сети, нет файла или он битый — остаётся прежний [current]. */
    suspend fun refresh() {
        val folder = folderId?.takeIf { it.isNotBlank() } ?: return
        val text = try {
            val files = DriveFolder.parseListing(String(httpGet(DriveFolder.listingUrl(folder), io)))
            val id = files[FILE_NAME] ?: return
            String(httpGet(DriveFolder.downloadUrl(id), io))
        } catch (ignored: IOException) {
            return
        }
        val parsed = CourseConfig.parse(text) ?: return
        current = parsed
        prefs.edit { putString(CACHED, text) }
    }

    private companion object {
        const val FILE_NAME = "config.json"
        const val CACHED = "config_json"
    }
}
