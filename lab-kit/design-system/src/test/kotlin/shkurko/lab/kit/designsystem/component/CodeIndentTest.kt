package shkurko.lab.kit.designsystem.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CodeIndentTest {
    @Test
    fun everyLevelBecomesTwoSpaces() {
        val code = "launch {\n    repeat(3) {\n        log(\"x\")\n    }\n}"
        assertEquals("launch {\n  repeat(3) {\n    log(\"x\")\n  }\n}", compactIndent(code))
    }

    @Test
    fun oddIndentKeepsItsRemainder() {
        // выравнивание по символу (не кратное 4) не ломается: лишние пробелы остаются как были
        assertEquals("  * a\n   b", compactIndent("    * a\n     b"))
    }
}
