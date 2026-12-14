package shkurko.lab.kit.designsystem.component

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Короткий `код` в тексте выделен и не рвётся переносом: `count++` и `val config` — целиком на одной строке. */
class InlineCodeTest {

    @Test
    fun codeGetsNoBreakBetweenCharsAndNonBreakingSpaces() {
        assertEquals("c⁠+⁠+", unbreakable("c++"))
        assertEquals("a⁠ ⁠b", unbreakable("a b"))
    }

    @Test
    fun codeLooksTheSameWithoutInvisibleMarks() {
        val code = "val config"
        assertEquals(code, unbreakable(code).replace("⁠", "").replace(' ', ' '))
    }

    @Test
    fun backticksBecomeStyleAndAreNotShown() {
        val style = SpanStyle(fontWeight = FontWeight.Bold)
        val text = withInlineCode("ждёт `x` и `y`", style)

        assertEquals("ждёт x и y", text.text)
        assertEquals(listOf("x", "y"), text.spanStyles.map { text.text.substring(it.start, it.end) })
        assertEquals(listOf(style, style), text.spanStyles.map { it.item })
    }
}
