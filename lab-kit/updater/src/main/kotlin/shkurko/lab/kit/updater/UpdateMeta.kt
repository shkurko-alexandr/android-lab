package shkurko.lab.kit.updater

import java.security.MessageDigest

/**
 * Метаданные выложенной сборки — файл `<курс>-lab-latest[-debug].update` рядом с APK в папке Диска.
 * Формат — строки `ключ=значение` (его пишет .claude/skills/test-deploy/deploy.py):
 * ```
 * version=0.3.0
 * buildTime=1761134400
 * buildNumber=126
 * commit=a1b2c3d
 * sha256=…
 * apk=compose-lab-latest-debug.apk
 * ```
 * [buildTime] — секунды с 1970 года: по нему решаем, новее ли сборка ([UpdatePolicy.isNewer]).
 * [buildNumber] — номер сборки (число коммитов) для показа; в старых файлах его нет — 0.
 */
data class UpdateMeta(
    val version: String,
    val buildTime: Long,
    val commit: String,
    val sha256: String,
    val apk: String,
    val buildNumber: Int = 0,
) {
    companion object {
        /** Разобрать текст файла; чего-то не хватает или время не число — null (проверка просто не найдёт обновление). */
        fun parse(text: String): UpdateMeta? {
            val values = text.lines()
                .map { it.substringBefore('#').trim() }
                .filter { '=' in it }
                .associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
            return UpdateMeta(
                version = values["version"] ?: return null,
                buildTime = values["buildTime"]?.toLongOrNull() ?: return null,
                commit = values["commit"].orEmpty(),
                sha256 = values["sha256"]?.lowercase() ?: return null,
                apk = values["apk"] ?: return null,
                buildNumber = values["buildNumber"]?.toIntOrNull() ?: 0,
            )
        }
    }
}

/** Контрольная сумма файла — сверяем скачанный APK с [UpdateMeta.sha256]. */
fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
