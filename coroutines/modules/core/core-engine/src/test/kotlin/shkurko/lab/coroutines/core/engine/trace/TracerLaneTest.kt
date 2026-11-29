package shkurko.lab.coroutines.core.engine.trace

import java.io.IOException
import java.util.concurrent.Executors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Как дорожка отражает жизнь корутины: отмену, ожидание детей. */
class TracerLaneTest {

    private var clock = 0L
    private val tracer = Tracer { clock }

    private fun lane(name: String? = null) = tracer.snapshot.value.lanes.first { name == null || it.name == name }

    @Test
    fun cancelRequestReachesSnapshotWhileCoroutineIgnoresIt() = runTest {
        val callback = CompletableDeferred<Unit>()
        val job = launch {
            tracer.watch()
            // как suspendCoroutine: отмену не слышит, ждёт колбэка
            withContext(NonCancellable) { callback.await() }
        }
        testScheduler.runCurrent()
        clock = 1_000
        job.cancel()
        testScheduler.runCurrent()

        val lane = lane()
        callback.complete(Unit)
        assertEquals(LaneStatus.ACTIVE, lane.status, "ещё ждёт колбэка")
        assertEquals(1_000L, lane.cancelMs, "без поля в снапшоте экран не узнает про отмену и не нарисует ⊘")
        assertTrue(lane.isCancelling)
    }

    @Test
    fun pauseOfUnwatchedChildDoesNotWakeLaneThatWaits() = runTest {
        // как источник внутри flatMapLatest или combine: работает в корутине оператора без своей дорожки
        launch(CoroutineName("screen")) {
            tracer.watch()
            tracer.suspended("collect") {
                coroutineScope {
                    launch { tracer.pause(500) }
                    clock = 500
                    tracer.pause(800)
                }
            }
        }
        testScheduler.advanceTimeBy(600)
        testScheduler.runCurrent()

        val last = lane("screen").segments.last()
        assertEquals(SegmentKind.SUSPENDED, last.kind, "пауза чужой корутины кончилась — screen всё ещё ждёт")
    }

    @Test
    fun waitingForChildrenEndsWhenCoroutineScopeReturnsSoFinalWorkIsVisible() = runTest {
        val hold = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            coroutineScope {
                launch {
                    tracer.watch()
                    tracer.pause(1_000)
                }
                tracer.bodyFinished()
            }
            clock = 1_000
            tracer.log("после coroutineScope")
            hold.await()
        }
        testScheduler.advanceTimeBy(2_000)
        testScheduler.runCurrent()

        val last = tracer.snapshot.value.lanes.first().segments.last()
        hold.complete(Unit)
        assertEquals(SegmentKind.RUNNING, last.kind, "после coroutineScope корутина снова работает, а не «ждёт детей»")
        assertEquals(1_000L, last.startMs)
    }

    @Test
    fun parentWithFinishedBodyIsCompletingAndEndsOnThreadOfLastChild() = runTest {
        // parent-waits: родитель ждал пунктиром, как приостановленный, и кончался без засечки — а его Job
        // завершает последний ребёнок на своём потоке
        val childThread = Executors.newSingleThreadExecutor { Thread(it, "child-thread") }.asCoroutineDispatcher()
        val gate = CompletableDeferred<Unit>()
        val parent = launch(CoroutineName("parent")) {
            tracer.watch()
            launch(childThread + CoroutineName("child")) {
                tracer.watch()
                gate.await()
            }
            tracer.bodyFinished()
        }
        testScheduler.runCurrent() // тело родителя кончилось — ребёнок закончит последним
        clock = 1_000
        gate.complete(Unit)
        parent.join()
        childThread.close()

        val segments = lane("parent").segments
        assertEquals(SegmentKind.COMPLETING, segments[segments.lastIndex - 1].kind, "тело кончилось — Completing")
        val end = segments.last()
        assertEquals(SegmentKind.RUNNING to "child-thread", end.kind to end.thread)
        assertEquals(1_000L, end.startMs)
    }

    @Test
    fun bodyFinishedInsideCoroutineScopeStaysSuspendedNotCompleting() = runTest {
        // в coroutineScope ждёт приостановленная внешняя корутина — это пунктир, а не Completing
        val hold = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            coroutineScope {
                launch { hold.await() }
                tracer.bodyFinished()
            }
        }
        testScheduler.runCurrent()

        val last = lane().segments.last()
        hold.complete(Unit)
        assertEquals(SegmentKind.SUSPENDED, last.kind)
    }

    @Test
    fun experimentWithLogEndsWritesHowEachCoroutineEndedInOrder() = runTest {
        tracer.logEnds = true
        val parent = launch(CoroutineName("parent")) {
            tracer.watch()
            launch(CoroutineName("child")) {
                tracer.watch()
                tracer.pause(5_000)
            }
            tracer.bodyFinished()
        }
        testScheduler.runCurrent()
        parent.cancel()
        testScheduler.runCurrent()

        assertEquals(
            listOf("child: ✕ отменена", "parent: ✕ отменена"),
            tracer.snapshot.value.log.map { "${it.coroutine}: ${it.text}" },
            "родитель кончается после детей",
        )
    }

    @Test
    fun failedChildComesBeforeSiblingsItCancelledAndUncaughtComesAfterRoot() = runTest {
        tracer.logEnds = true
        val screen = CoroutineScope(SupervisorJob() + StandardTestDispatcher(testScheduler) + tracer.crashHandler())
        screen.launch(CoroutineName("editor")) {
            tracer.watch()
            launch(CoroutineName("upload")) {
                tracer.watch()
                tracer.pause(1_000)
                throw IOException("сеть пропала")
            }
            launch(CoroutineName("draft")) {
                tracer.watch()
                tracer.pause(2_000)
            }
            tracer.bodyFinished()
        }
        testScheduler.advanceUntilIdle()

        assertEquals(
            listOf(
                "upload: 💥 упала",
                "draft: ✕ отменена",
                "editor: 💥 упала",
                "editor: КРАШ приложения (FATAL EXCEPTION: IOException: сеть пропала)",
            ),
            tracer.snapshot.value.log.map { "${it.coroutine}: ${it.text}" },
            "причина раньше следствия: библиотека отменяет братьев раньше, чем зовёт обработчик конца упавшего",
        )
        assertEquals(
            listOf(false, false, false, true),
            tracer.snapshot.value.log.map { it.isError },
            "текст ошибки и красная строка — один раз, там, где ошибка уронила приложение",
        )
        assertEquals(
            listOf(true, true, true, false),
            tracer.snapshot.value.log.map { it.isEvent },
            "чем кончилась корутина — отметка движка, а не запись приложения",
        )
    }

    @Test
    fun withoutLogEndsCoroutineEndsAreNotLogged() = runTest {
        launch { tracer.watch() }.join()

        assertTrue(tracer.snapshot.value.log.isEmpty())
    }

    @Test
    fun plainThreadWorkIsRecordedWithItsThreadAndEnd() = runTest {
        launch { tracer.watch() }.join() // ось начинает корутина опыта
        tracer.threadBusy("ждёт сервер") { clock = 2_000 }

        val work = tracer.snapshot.value.threadWork.single()
        assertEquals("ждёт сервер", work.label)
        assertEquals(currentThreadName(), work.thread)
        assertEquals(2_000L, work.endMs)
    }

    @Test
    fun logInsideSuspendedBlockKeepsCoroutineSuspended() = runTest {
        // collect { log() } внутри suspended("collect"): пунктир не должен становиться сплошным
        val hold = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            tracer.suspended("collect") {
                tracer.log("элемент")
                hold.await()
            }
        }
        testScheduler.runCurrent()

        val kind = lane().segments.last().kind
        hold.complete(Unit)
        assertEquals(SegmentKind.SUSPENDED, kind)
    }

    @Test
    fun logInsideSuspendedBlockMarksShortWorkSoCollectorShowsEachValue() = runTest {
        // flow-on: collect обёрнут в suspended("collect"), и дорожка коллектора была одним отрезком «ждёт» —
        // будто показал все строки разом в конце
        val hold = CompletableDeferred<Unit>()
        launch {
            tracer.watch()
            tracer.suspended("collect") {
                clock = 500
                tracer.log("показываю строку 1")
                clock = 1_000
                tracer.log("показываю строку 2")
                hold.await()
            }
        }
        testScheduler.runCurrent()

        val segments = lane().segments
        hold.complete(Unit)
        val work = segments.drop(1).filter { it.kind == SegmentKind.RUNNING }.map { it.startMs }
        assertEquals(listOf(500L, 1_000L), work, "у каждой строки лога — отметка «работает»")
        assertEquals(SegmentKind.SUSPENDED, segments.last().kind, "после строки снова ждёт")
        assertEquals("collect", segments.last().note)
    }
}
