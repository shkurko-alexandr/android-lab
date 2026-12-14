package shkurko.lab.kit.updater

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class UpdateNotesTest {

    @Test
    fun screenNotesHaveNoMarkupBulletsAndJoinedLines() {
        assertEquals(
            "Новое\n• Автообновление: при запуске и по тапу на версию.\n\nИзменения\n• Без тоста.",
            notesText(
                "### Features\n- Автообновление: при запуске\n  и по тапу на версию.\n\n### Changes\n- Без тоста.",
            ),
        )
    }
}
