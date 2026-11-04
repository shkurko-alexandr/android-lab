package shkurko.lab.coroutines.experiments.l19_work

import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WorkTest {

    @Test
    fun uploadReportsProgressAfterEachStep() = runTest {
        val progress = mutableListOf<Int>()
        upload(5, 600) { progress += it }

        assertEquals(listOf(20, 40, 60, 80, 100), progress)
        assertEquals(3_000, testScheduler.currentTime)
    }

    @Test
    fun cancelledUploadStopsReportingProgress() = runTest {
        val progress = mutableListOf<Int>()
        val job = launch { upload(5, 600) { progress += it } }
        advanceTimeBy(1_300)
        runCurrent()
        job.cancel()
        advanceTimeBy(5_000)

        assertEquals(listOf(20, 40), progress, "после отмены прогресса нет — как у воркера после cancelWorkById")
    }
}
