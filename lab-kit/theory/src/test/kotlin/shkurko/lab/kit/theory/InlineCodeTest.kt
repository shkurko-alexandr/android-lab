package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Короткий `код` в тексте карточки не рвётся переносом: `count++` и `val config` — целиком на одной строке. */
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
}
