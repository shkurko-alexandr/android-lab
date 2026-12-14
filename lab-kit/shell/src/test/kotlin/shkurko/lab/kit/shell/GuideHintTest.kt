package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GuideHintTest {
    private var saved = 0

    @Test
    fun newcomerSeesHintUntilHidden() {
        val hint = GuideHint(seen = false) { saved++ }
        assertTrue(hint.visible.value)

        hint.hide()

        assertFalse(hint.visible.value)
        assertEquals(1, saved, "закрытую плашку надо запомнить")
    }

    @Test
    fun hintStaysHiddenAfterRestart() {
        val hint = GuideHint(seen = true) { saved++ }

        hint.hide()

        assertFalse(hint.visible.value)
        assertEquals(0, saved, "запоминать второй раз нечего")
    }
}
