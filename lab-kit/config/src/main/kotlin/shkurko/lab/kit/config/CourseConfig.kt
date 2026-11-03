package shkurko.lab.kit.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Конфиг курса — `config.json` в папке `data/<курс>/config` на Диске (docs/DEPLOY.md).
 * Его читают и уже раздаваемые версии, поэтому поля только добавляются: незнакомые ключи пропускаем,
 * у каждого поля есть значение по умолчанию, переименование — новое поле рядом со старым.
 * ```json
 * { "updates": { "release": "<id папки>", "debug": "<id папки>" } }
 * ```
 */
@Serializable
data class CourseConfig(val updates: Updates = Updates()) {
    /** Папки Диска со сборками: release и debug подписаны разными ключами, следят каждая за своей. */
    @Serializable
    data class Updates(val release: String? = null, val debug: String? = null)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Разобрать текст файла; не JSON или не тот вид — null (берём прежний конфиг или зашитое в APK). */
        fun parse(text: String): CourseConfig? = try {
            json.decodeFromString<CourseConfig>(text)
        } catch (ignored: SerializationException) {
            null
        } catch (ignored: IllegalArgumentException) {
            null
        }
    }
}

/**
 * Папка обновлений для этой сборки: из конфига, а если там нет — зашитая в APK ([builtIn], `update.folder`).
 * Пустая строка — как нет значения. Ничего нет — null, автообновлению некуда смотреть.
 */
fun CourseConfig?.updateFolder(debug: Boolean, builtIn: String): String? {
    val fromConfig = this?.updates?.let { if (debug) it.debug else it.release }
    return fromConfig?.takeIf { it.isNotBlank() } ?: builtIn.takeIf { it.isNotBlank() }
}
