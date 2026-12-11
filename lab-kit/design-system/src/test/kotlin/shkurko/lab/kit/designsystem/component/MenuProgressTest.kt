package shkurko.lab.kit.designsystem.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.designsystem.text.plural

class MenuProgressTest {
    private val cards = ProgressWords(
        partial = "Прочитано",
        complete = "Прочитаны все",
        of = { plural(it, "карточки", "карточек", "карточек") },
        all = { plural(it, "карточка", "карточки", "карточек") },
    )

    @Test
    fun partialShowsDoneOfTotalWithoutPercent() {
        val progress = MenuProgress.of(done = 64, total = 102, percent = 62, words = cards)
        assertEquals("Прочитано 64 из 102 карточек", progress.text)
        assertFalse(progress.complete)
    }

    @Test
    fun completeIsShortAndMarked() {
        val progress = MenuProgress.of(done = 102, total = 102, percent = 100, words = cards)
        assertEquals("Прочитаны все 102 карточки", progress.text)
        assertTrue(progress.complete)
    }

    @Test
    fun emptySectionIsNotComplete() {
        assertFalse(MenuProgress.of(done = 0, total = 0, percent = 0, words = cards).complete)
    }
}
