package shkurko.lab.kit.updater

/**
 * Что нового — для экрана: заголовки CHANGELOG по-русски, пункты с «•», перенос внутри пункта склеен в строку.
 * ```
 * ### Features            Новое
 * - Автообновление:   →   • Автообновление: при запуске
 *   при запуске
 * ```
 */
internal fun notesText(notes: String): String {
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
