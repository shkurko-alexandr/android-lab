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
 * ---
 * ### Features
 * - что нового — раздел CHANGELOG этой версии
 * ```
 * [buildTime] — секунды с 1970 года: по нему решаем, новее ли сборка ([UpdatePolicy.isNewer]).
 * [buildNumber] — номер сборки (число коммитов) для показа; в старых файлах его нет — 0.
 * [notes] — всё после строки `---`: что нового в версии (разметка CHANGELOG), показывает [notesText].
 */
data class UpdateMeta(
    val version: String,
    val buildTime: Long,
    val commit: String,
    val sha256: String,
    val apk: String,
    val buildNumber: Int = 0,
    val notes: String = "",
) {
    companion object {
        /** Разобрать текст файла; чего-то не хватает или время не число — null (проверка просто не найдёт обновление). */
        fun parse(text: String): UpdateMeta? {
            val lines = text.lines()
            val split = lines.indexOfFirst { it.trim() == "---" }.takeIf { it >= 0 } ?: lines.size
            val values = lines.take(split)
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
                notes = lines.drop(split + 1).joinToString("\n").trim(),
            )
        }
    }
}

/**
 * Что нового — для экрана: заголовки CHANGELOG по-русски, пункты с «•», перенос внутри пункта склеен в строку.
 * ```
 * ### Features            Новое
 * - Автообновление:   →   • Автообновление: при запуске
 *   при запуске
 * ```
 */
fun notesText(notes: String): String {
    val titles = mapOf("Features" to "Новое", "Changes" to "Изменения", "Fixes" to "Исправления")
    val out = mutableListOf<String>()
    notes.lines().forEach { line ->
        when {
            line.startsWith("### ") -> {
                if (out.isNotEmpty() && out.last().isNotEmpty()) out += ""
                val title = line.removePrefix("### ").trim()
                out += titles[title] ?: title
            }

            line.startsWith("- ") -> out += "• " + line.removePrefix("- ").trim()

            line.startsWith(" ") && line.isNotBlank() && out.isNotEmpty() -> out[out.lastIndex] += " " + line.trim()

            line.isNotBlank() -> out += line.trim()
        }
    }
    return out.joinToString("\n")
}

/** Контрольная сумма файла — сверяем скачанный APK с [UpdateMeta.sha256]. */
fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
