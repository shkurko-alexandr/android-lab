package shkurko.lab.kit.designsystem.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KotlinHighlighterTest {

    private fun kinds(code: String) = tokenizeKotlin(code).map { code.substring(it.start, it.end) to it.kind }

    @Test
    fun keywordsCallsNumbers() {
        assertEquals(
            listOf(
                "val" to TokenKind.Keyword,
                "launch" to TokenKind.Function,
                "delay" to TokenKind.Function,
                "1000" to TokenKind.Number,
            ),
            kinds("val job = launch { delay(1000) }"),
        )
    }

    @Test
    fun wordsInsideStringsAndCommentsAreNotHighlightedSeparately() {
        assertEquals(
            listOf(
                "println" to TokenKind.Function,
                "\"fun val\"" to TokenKind.String,
                "// fun if" to TokenKind.Comment,
            ),
            kinds("println(\"fun val\") // fun if"),
        )
    }

    @Test
    fun annotationsAndTypes() {
        assertEquals(
            listOf("@Volatile" to TokenKind.Annotation, "var" to TokenKind.Keyword, "true" to TokenKind.Keyword),
            kinds("@Volatile var running = true"),
        )
        // класс с большой буквы перед { — это не вызов функции
        assertEquals(listOf("class" to TokenKind.Keyword), kinds("class Player {"))
    }
}
