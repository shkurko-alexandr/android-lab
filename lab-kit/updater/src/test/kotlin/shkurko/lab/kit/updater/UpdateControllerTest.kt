package shkurko.lab.kit.updater

import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class UpdateControllerTest {

    private val available = UpdateState.Available(UpdateMeta("0.3.0", 200, "abc", "00", "x.apk"), apkId = "apk1")
    private val ready = UpdateState.Ready(File("update.apk"))
    private val failed = UpdateState.Failed("нет сети")

    private val lastCheck = object : LastCheck {
        override var ms = 0L
    }
    private val startMs = 1_000_000_000L

    /** Начатые проверки и загрузка: ответ приходит, когда решит тест. */
    private val checks = mutableListOf<CompletableDeferred<UpdateState>>()
    private val downloaded = CompletableDeferred<UpdateState>()
    private var downloads = 0

    private val controller = UpdateController(
        latest = { CompletableDeferred<UpdateState>().also { checks += it }.await() },
        fetch = { _, onProgress ->
            downloads++
            onProgress(40)
            downloaded.await()
        },
        lastCheck = lastCheck,
        now = { startMs },
    )
    private val state get() = controller.state.value

    private fun TestScope.startCheck(manual: Boolean): Job =
        launch { controller.check(manual) }.also { runCurrent() }

    private fun TestScope.startDownload(): Job =
        launch { controller.download(available) }.also { runCurrent() }

    private fun TestScope.answer(check: Int, result: UpdateState) {
        checks[check].complete(result)
        runCurrent()
    }

    /** На старте нашлось обновление: открыт диалог «Доступна версия». */
    private fun TestScope.offerUpdate() {
        startCheck(manual = false)
        answer(0, available)
    }

    @Test
    fun manualCheckShowsProgressThenAnswer() = runTest {
        startCheck(manual = true)
        assertEquals(UpdateState.Checking, state)

        answer(0, UpdateState.UpToDate)
        assertEquals(UpdateState.UpToDate, state)
        assertEquals(startMs, lastCheck.ms)
    }

    @Test
    fun failedCheckOnStartIsSilentAndDoesNotPostponeNext() = runTest {
        startCheck(manual = false)
        answer(0, failed)
        assertEquals(UpdateState.Idle, state)
        assertEquals(0L, lastCheck.ms)
    }

    @Test
    fun checkOnStartOffersFoundUpdate() = runTest {
        offerUpdate()
        assertEquals(available, state)
    }

    @Test
    fun checkOnStartIsSkippedWithinAnHour() = runTest {
        lastCheck.ms = startMs - 1
        startCheck(manual = false)
        assertEquals(0, checks.size)
    }

    @Test
    fun silentCheckDoesNotHideRunningManualCheck() = runTest {
        startCheck(manual = false)
        val manual = startCheck(manual = true)
        answer(0, failed)
        assertEquals(UpdateState.Checking, state)
        manual.cancel()
    }

    @Test
    fun cancelledManualCheckDoesNotStayChecking() = runTest {
        startCheck(manual = true).cancelAndJoin()
        assertEquals(UpdateState.Idle, state)
    }

    @Test
    fun checkFinishedDuringDownloadDoesNotHideIt() = runTest {
        startCheck(manual = false)
        startCheck(manual = true)
        answer(1, available)
        val download = startDownload()
        answer(0, failed)
        assertEquals(UpdateState.Downloading(40), state)
        download.cancel()
    }

    @Test
    fun checkIsSkippedWhileDownloadingOrReady() = runTest {
        offerUpdate()
        startDownload()
        val duringDownload = startCheck(manual = true)
        assertEquals(UpdateState.Downloading(40), state)

        downloaded.complete(ready)
        runCurrent()
        val whenReady = startCheck(manual = true)
        assertEquals(ready, state)
        duringDownload.cancel()
        whenReady.cancel()
    }

    @Test
    fun secondTapOnDownloadDoesNotDownloadTwice() = runTest {
        offerUpdate()
        startDownload()
        startDownload()
        assertEquals(1, downloads)

        downloaded.complete(ready)
        runCurrent()
        assertEquals(ready, state)
    }

    @Test
    fun dismissReturnsToIdle() = runTest {
        offerUpdate()
        controller.dismiss()
        assertEquals(UpdateState.Idle, state)
    }
}
