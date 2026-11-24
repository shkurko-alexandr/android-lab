package shkurko.lab.kit.designsystem.component

/**
 * Код на экране — с отступом 2 пробела на уровень вместо 4: телефон узкий, и на 2–3 уровнях вложенности строка
 * иначе переносится. Исходники остаются по правилам ktlint (4), ужимается только показ. Ширину строк тесты
 * меряют по этому же тексту.
 */
fun compactIndent(code: String): String = code.lines().joinToString("\n") { line ->
    val indent = line.length - line.trimStart(' ').length
    " ".repeat(indent / SOURCE_INDENT * SHOWN_INDENT + indent % SOURCE_INDENT) + line.substring(indent)
}

private const val SOURCE_INDENT = 4
private const val SHOWN_INDENT = 2
