package shkurko.lab.kit.designsystem.code

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import shkurko.lab.kit.designsystem.theme.CodeColors

/*
 * Простая подсветка Kotlin для коротких примеров: не парсер, а несколько регулярных выражений.
 * Ошибается на экзотике (вложенные шаблоны строк и т.п.), но для учебных сниппетов этого хватает.
 */

internal enum class TokenKind { Keyword, String, Comment, Number, Annotation, Function }

internal data class Token(val start: Int, val end: Int, val kind: TokenKind)

private val keywords = setOf(
    "fun", "val", "var", "class", "data", "object", "interface", "enum", "sealed", "open", "abstract",
    "override", "private", "protected", "internal", "public", "companion", "const", "lateinit",
    "suspend", "inline", "return", "if", "else", "when", "while", "for", "do", "in", "is", "as",
    "try", "catch", "finally", "throw", "null", "true", "false", "this", "super", "by", "import", "package",
)

// Порядок важен: комментарий и строка «съедают» всё внутри себя раньше, чем слова и числа.
private val tokenRegex = Regex(
    """(?<comment>//.*)""" +
        """|(?<string>"(?:\\.|[^"\\])*")""" +
        """|(?<annotation>@[A-Za-z_][\w:]*)""" +
        """|(?<number>\b\d[\d_]*(?:\.\d+)?[Lf]?\b)""" +
        """|(?<word>\b[A-Za-z_]\w*\b)""",
)

/** Разбивает код на подсвечиваемые фрагменты. Всё, что не попало в список, рисуется обычным цветом. */
internal fun tokenizeKotlin(code: String): List<Token> = tokenRegex.findAll(code).mapNotNull { match ->
    val groups = match.groups
    val range = match.range
    val kind = when {
        groups["comment"] != null -> TokenKind.Comment

        groups["string"] != null -> TokenKind.String

        groups["annotation"] != null -> TokenKind.Annotation

        groups["number"] != null -> TokenKind.Number

        match.value in keywords -> TokenKind.Keyword

        // вызов функции: слово с маленькой буквы, за которым идёт ( или {  — launch { }, delay(1000)
        match.value[0].isLowerCase() && code.nextNonSpace(range.last + 1) in "({" -> TokenKind.Function

        else -> null
    }
    kind?.let { Token(range.first, range.last + 1, it) }
}.toList()

private fun String.nextNonSpace(from: Int): Char = drop(from).firstOrNull { it != ' ' } ?: ' '

/** Код → AnnotatedString с цветами из темы. */
fun highlightKotlin(code: String, colors: CodeColors): AnnotatedString = buildAnnotatedString {
    var position = 0
    for (token in tokenizeKotlin(code)) {
        append(code, position, token.start)
        val style = when (token.kind) {
            TokenKind.Keyword -> SpanStyle(color = colors.keyword)
            TokenKind.String -> SpanStyle(color = colors.string)
            TokenKind.Comment -> SpanStyle(color = colors.comment, fontStyle = FontStyle.Italic)
            TokenKind.Number -> SpanStyle(color = colors.number)
            TokenKind.Annotation -> SpanStyle(color = colors.annotation)
            TokenKind.Function -> SpanStyle(color = colors.function)
        }
        withStyle(style) { append(code, token.start, token.end) }
        position = token.end
    }
    append(code, position, code.length)
}
