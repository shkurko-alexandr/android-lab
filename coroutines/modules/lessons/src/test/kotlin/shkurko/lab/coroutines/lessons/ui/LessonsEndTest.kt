package shkurko.lab.coroutines.lessons.ui

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LessonsEndTest {

    @Test
    fun finaleCongratulatesOnlyAtFullProgressAndAlwaysPointsToPractice() {
        val done = lessonsEndText(100)
        val partly = lessonsEndText(87)

        assertTrue(done.startsWith("Поздравляю!"), done)
        assertTrue(partly.startsWith("Пройдено 87 %"), partly)
        listOf(done, partly).forEach { assertTrue("«На практике»" in it, it) }
    }
}
