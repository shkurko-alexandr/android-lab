package shkurko.lab.coroutines.lessons.model

import java.io.File
import java.nio.file.Files
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LessonTimerTest {

    private var now = 0L
    private val visits = mutableListOf<StepVisit>()
    private val timer =
        LessonTimer(session = 7, lesson = "first-coroutine", stepIds = listOf("card:a", "x", "card:b"), { now }) {
            visits += it
        }

    private fun after(millis: Long) {
        now += millis
    }

    @Test
    fun visitLastsFromEnteringStepToLeavingIt() {
        timer.onPage(0)
        after(30_000)
        timer.onPage(1)
        after(45_000)
        timer.onClose()
        assertEquals(
            listOf(
                StepVisit(7, "first-coroutine", 3, 0, "card:a", 0, 30_000),
                StepVisit(7, "first-coroutine", 3, 1, "x", 30_000, 45_000),
            ),
            visits,
        )
    }

    @Test
    fun introIsNotStep() {
        timer.onPage(null)
        after(5_000)
        timer.onPage(0)
        after(1_000)
        timer.onClose()
        assertEquals(listOf("card:a"), visits.map { it.stepId })
        assertEquals(1_000, visits.single().millis)
    }

    @Test
    fun timeInBackgroundDoesNotCount() {
        timer.onPage(2)
        after(10_000)
        timer.onBackground()
        after(600_000)
        timer.onForeground()
        after(5_000)
        timer.onClose()
        assertEquals(listOf(10_000L, 5_000L), visits.map { it.millis })
    }

    @Test
    fun closeInBackgroundDoesNotRecordTwice() {
        timer.onPage(0)
        after(10_000)
        timer.onBackground()
        timer.onClose()
        assertEquals(1, visits.size)
    }

    @Test
    fun logWritesHeaderOnceThenOneLinePerVisit() {
        val file = File(Files.createTempDirectory("times").toFile(), LessonTimeLog.FILE)
        val log = LessonTimeLog(file, "0.41.0")
        log.append(StepVisit(7, "first-coroutine", 3, 0, "card:a", 100, 30_000))
        log.append(StepVisit(7, "first-coroutine", 3, 1, "x", 30_100, 45_000))
        assertEquals(
            listOf(
                LessonTimeLog.HEADER,
                "7,first-coroutine,3,0,card:a,100,30000,0.41.0",
                "7,first-coroutine,3,1,x,30100,45000,0.41.0",
            ),
            file.readLines(),
        )
    }
}
