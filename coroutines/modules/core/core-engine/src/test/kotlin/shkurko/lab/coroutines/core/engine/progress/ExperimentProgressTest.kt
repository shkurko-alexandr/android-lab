package shkurko.lab.coroutines.core.engine.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.core.engine.model.StepKind

class ExperimentProgressTest {

    private var saved = setOf<String>()
    private val x = ExperimentKey(3, "x")

    private fun progress(vararg stored: String) = ExperimentProgress(load = { stored.toSet() }, save = { saved = it })

    @Test
    fun storedLinesOfOldVersionsAreReadAsIs() {
        // строки «тема/id» и «тема/id#шаг» на телефоне — с прошлых версий: формат не менялся
        val read = progress("1/a", "2/b#0", "мусор").progress.value
        assertEquals(setOf(ExperimentKey(1, "a")), read.ran)
        assertEquals(mapOf(ExperimentKey(2, "b") to setOf(0)), read.steps)
    }

    @Test
    fun resetTopicForgetsOnlyItsExperimentsAndSteps() {
        val progress = progress("1/a", "1/b#0", "2/a")
        progress.reset(setOf(1))

        assertEquals(setOf(ExperimentKey(2, "a")), progress.progress.value.ran)
        assertEquals(setOf("2/a"), saved)
    }

    @Test
    fun lastOpenedStepSurvivesRestartAndNewSteps() {
        val progress = progress()
        progress.markOpened(3, "x", StepKind.Experiment)
        progress.markRan(ExperimentKey(1, "a"))

        assertEquals(x, progress.progress.value.last)
        assertEquals(progress.progress.value, progress(*saved.toTypedArray()).progress.value)
    }

    @Test
    fun openingMarksOnlyStepsDoneByReading() {
        for (kind in StepKind.entries) {
            val progress = progress()
            progress.markOpened(3, "x", kind)

            assertEquals(x, progress.progress.value.last, "$kind: место для «Продолжить»")
            assertEquals(
                kind == StepKind.Situation || kind == StepKind.Theory,
                progress.progress.value.isRan(x),
                "$kind: пройден ли, как только открыли",
            )
        }
    }

    @Test
    fun openingStartScreenIsPlaceToContinueButNotProgress() {
        val progress = progress()
        progress.markOpened(3, stepId = null, kind = null)

        assertEquals(setOf("last:3/intro"), saved)
        assertTrue(progress.progress.value.isEmpty)
    }

    @Test
    fun resetForgetsLastOpenedStepOnlyOfItsTopic() {
        val progress = progress("last:3/x", "3/x")
        progress.reset(setOf(1, 2))
        assertEquals(x, progress.progress.value.last)
        progress.reset(setOf(3))
        assertEquals(null, progress.progress.value.last)
        assertEquals(emptySet<String>(), saved)
    }

    @Test
    fun lessonResetFromItsStartScreenStaysPlaceToContinue() {
        // баг владельца 2026-12-13: сбросил урок на его старте, вышел — «Продолжить» вёл в другой урок
        val progress = progress("last:3/intro", "3/x", "1/a")
        progress.restart(3)

        assertEquals(setOf(ExperimentKey(1, "a")), progress.progress.value.ran)
        assertEquals(setOf("1/a", "last:3/intro"), saved)
    }

    @Test
    fun resetAllForgetsEveryTopicAndSaves() {
        val progress = progress("1/a", "2/a")
        progress.resetAll()

        assertTrue(progress.progress.value.isEmpty)
        assertEquals(emptySet<String>(), saved)
    }

    @Test
    fun experimentWithSeveralStepsIsRanOnlyWhenEveryStepWasDone() {
        val progress = progress()

        progress.markRan(x, step = 1, steps = 2)
        assertFalse(progress.progress.value.isRan(x), "сделан один шаг из двух")
        progress.markRan(x, step = 1, steps = 2)
        assertFalse(progress.progress.value.isRan(x), "тот же шаг ещё раз не считается")

        progress.markRan(x, step = 0, steps = 2)
        assertTrue(progress.progress.value.isRan(x))
        assertEquals(setOf("3/x", "3/x#0", "3/x#1"), saved)
    }

    @Test
    fun singleStepExperimentIsRanAtOnce() {
        val progress = progress("3/a")
        progress.markRan(x)
        assertTrue(progress.progress.value.isRan(x))
        assertEquals(setOf("3/a", "3/x#0", "3/x"), saved)
    }
}
