package shkurko.lab.coroutines.lessons

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.coroutines.core.trace.Tracer

/** Опыты запускаются, как на экране, — в виртуальном времени; проверяем, чем кончились дорожки. */
class ExperimentRunOfLessonsTest {

    private fun run(lessonNumber: Int, experimentId: String): Map<String, LaneStatus> {
        val test = TestScope(StandardTestDispatcher())
        val scope = CoroutineScope(test.coroutineContext + SupervisorJob() + CoroutineExceptionHandler { _, _ -> })
        val tracer = Tracer()
        val lesson = allLessons.first { it.number == lessonNumber }
        lesson.scenarios(scope, tracer).first { it.id == experimentId }.actions.forEach { it.run() }
        test.advanceUntilIdle()
        return tracer.snapshot.value.lanes.associate { it.name to it.status }
    }

    @Test
    fun errorUpReallyThrowsSoChildFailsAndSiblingsAreCancelled() {
        val lanes = run(5, "error-up")

        assertEquals(LaneStatus.FAILED, lanes["child B"])
        assertEquals(LaneStatus.CANCELLED, lanes["child A"])
        assertEquals(LaneStatus.FAILED, lanes["parent"])
    }

    @Test
    fun supervisorJobChildReallyFailsAndNeighboursFinish() {
        val lanes = run(5, "supervisor-job")

        assertEquals(LaneStatus.FAILED, lanes["child B"])
        assertEquals(LaneStatus.COMPLETED, lanes["child A"])
        assertEquals(LaneStatus.COMPLETED, lanes["child C"])
    }
}
