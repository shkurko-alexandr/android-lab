package shkurko.lab.kit.updater

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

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
 * [buildNumber] — номер сборки (число коммитов) для показа; нет в файле — 0, номер не показываем.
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
    /** «Сборка 126 от 22.10, 15:40» — время в часовом поясе телефона; номера нет (старый файл) — «Сборка от …». */
    internal fun buildLabel(zone: ZoneId = ZoneId.systemDefault()): String {
        val number = if (buildNumber > 0) "$buildNumber " else ""
        val built = DateTimeFormatter.ofPattern("dd.MM, HH:mm").withZone(zone).format(Instant.ofEpochSecond(buildTime))
        return "Сборка ${number}от $built"
    }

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
