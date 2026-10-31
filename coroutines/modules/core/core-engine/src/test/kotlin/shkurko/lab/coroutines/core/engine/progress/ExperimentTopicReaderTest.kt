package shkurko.lab.coroutines.core.engine.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineMode
import shkurko.lab.coroutines.core.engine.progress.ExperimentTopicReader.Tab
import shkurko.lab.kit.designsystem.component.PageTap

class ExperimentTopicReaderTest {

    private val ids = listOf("a", "b", "c")
    private val reader = ExperimentTopicReader(topic = 2, ids = ids)
    private fun ran(vararg indexes: Int) = indexes.map { ExperimentProgress.key(2, ids[it]) }.toSet()

    @Test
    fun startButtonIsStartThenContinueFromFirstNotRunThenRepeat() {
        assertEquals("Начать", reader.startLabel(ran()))
        assertEquals(1, reader.startPage(ran()))
        assertEquals("Продолжить: опыт 2", reader.startLabel(ran(0, 2)))
        assertEquals(2, reader.startPage(ran(0, 2)))
        assertEquals("Повторить", reader.startLabel(ran(0, 1, 2)))
        assertEquals(1, reader.startPage(ran(0, 1, 2)))
    }

    @Test
    fun runsOfAnotherTopicDoNotCount() {
        val other = setOf(ExperimentProgress.key(3, "a"))
        assertEquals(0, reader.ranCount(other))
        assertEquals("Начать", reader.startLabel(other))
    }

    @Test
    fun cardLinkOpensExperimentAndUnknownIndexOpensIntro() {
        assertEquals(0, reader.initialPage(null))
        assertEquals(2, reader.initialPage(1))
        assertEquals(0, reader.initialPage(7))
    }

    @Test
    fun experimentWithoutTimelineHasNoTimelineTabAndRunOpensLog() {
        val reader = ExperimentTopicReader(topic = 2, ids = ids, withoutTimeline = setOf("b"))

        assertEquals(listOf(Tab.Code, Tab.Timeline, Tab.Log), reader.tabs(page = 1))
        assertEquals(Tab.Timeline, reader.tabAfterRun(page = 1))
        assertEquals(listOf(Tab.Code, Tab.Log), reader.tabs(page = 2))
        assertEquals(Tab.Log, reader.tabAfterRun(page = 2))
        // таймлайн был открыт на соседнем опыте — здесь его нет, показываем лог
        assertEquals(Tab.Log, reader.shownTab(Tab.Timeline, page = 2))
        assertEquals(Tab.Code, reader.shownTab(Tab.Code, page = 2))
    }

    @Test
    fun traceOfAnotherExperimentIsHidden() {
        assertTrue(reader.showsTrace(page = 2, lastRun = 2))
        assertFalse(reader.showsTrace(page = 3, lastRun = 2))
        assertFalse(reader.showsTrace(page = 0, lastRun = 0))
    }

    @Test
    fun buttonOffersStepsInOrderThenStartsOver() {
        assertEquals(1, reader.nextStep(done = 0, steps = 2))
        assertEquals(0, reader.nextStep(done = 1, steps = 2))
        assertEquals(0, reader.nextStep(done = 0, steps = 1))
    }

    @Test
    fun runMarksItsExperimentOffersNextStepAndOpensWhereResultIsSeen() {
        val reader = ExperimentTopicReader(topic = 2, ids = ids, withoutTimeline = setOf("b"))

        assertEquals(ExperimentTopicReader.Run(id = "a", step = 1, next = 0, tab = Tab.Timeline), reader.run(1, 1, 2))
        assertEquals(ExperimentTopicReader.Run(id = "b", step = 0, next = 0, tab = Tab.Log), reader.run(2, 0, 1))
    }

    @Test
    fun leftThirdGoesBackRestForwardLikeTheory() {
        assertEquals(PageTap.None, reader.tapAction(x = 0.1f, page = 0))
        assertEquals(PageTap.Start, reader.tapAction(x = 0.5f, page = 0))
        assertEquals(PageTap.Back, reader.tapAction(x = 0.2f, page = 2))
        assertEquals(PageTap.Next, reader.tapAction(x = 0.4f, page = 2))
        assertEquals(PageTap.Finish, reader.tapAction(x = 0.9f, page = 3))
    }

    @Test
    fun progressLabelShowsRanAndPercentAndWidestKeepsPlaceFor100() {
        assertEquals("0 / 3 · 0 %", reader.progressLabel(emptySet()))
        assertEquals("2 / 3 · 66 %", reader.progressLabel(ran(0, 2)))
        assertEquals("3 / 3 · 100 %", reader.widestProgressLabel)
    }

    @Test
    fun allRanOnlyWhenEveryExperimentRan() {
        assertFalse(reader.allRan(ran(0, 2)))
        assertTrue(reader.allRan(ran(0, 1, 2)))
    }

    @Test
    fun progressMarksRunAndResetsOnlyItsTopic() {
        var saved = emptySet<String>()
        val progress = ExperimentProgress(load = { setOf("3/a") }, save = { saved = it })
        progress.markRan(2, "b")
        assertEquals(setOf("3/a", "2/b#0", "2/b"), saved)
        progress.reset(2)
        assertEquals(setOf("3/a"), progress.ran.value)
    }

    @Test
    fun experimentWithSomeStepsDoneIsStartedButNotRan() {
        val started = setOf(ExperimentProgress.stepKey(2, "a", 0))
        assertTrue(reader.isStarted(0, started))
        assertFalse(reader.isRan(0, started))
        assertEquals("Начать", reader.startLabel(started), "недоделанный опыт — ещё не пройден")
        assertFalse(reader.isStarted(0, started + ran(0)), "пройденный — уже не «начат»")
        assertEquals(0, reader.ranCount(started))
    }

    @Test
    fun buttonIsOffWhileExperimentRunsExceptNextStepOfChronology() {
        assertTrue(reader.stepEnabled(running = false, next = 0, TimelineMode.SEPARATE))
        assertFalse(reader.stepEnabled(running = true, next = 1, TimelineMode.SEPARATE), "не протыкивать бегом")
        assertFalse(reader.stepEnabled(running = true, next = 1, TimelineMode.COMPARE))
        assertTrue(reader.stepEnabled(running = true, next = 1, TimelineMode.CHRONOLOGY), "«Позвонить», пока ждёт")
        assertFalse(
            reader.stepEnabled(running = true, next = 0, TimelineMode.CHRONOLOGY),
            "цикл пройден — ждём конца",
        )
    }

    @Test
    fun secondStepLooksDifferentAndCancelIsRed() {
        assertEquals(ExperimentTopicReader.StepStyle.Primary, reader.stepStyle(step = 0, cancels = false))
        assertEquals(ExperimentTopicReader.StepStyle.Alternative, reader.stepStyle(step = 1, cancels = false))
        assertEquals(ExperimentTopicReader.StepStyle.Cancel, reader.stepStyle(step = 1, cancels = true))
    }
}
