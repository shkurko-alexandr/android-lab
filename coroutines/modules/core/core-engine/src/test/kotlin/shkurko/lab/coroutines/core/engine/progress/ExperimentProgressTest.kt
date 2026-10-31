package shkurko.lab.coroutines.core.engine.progress

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExperimentProgressTest {

    private var saved = setOf<String>()
    private val progress = ExperimentProgress(load = { setOf("1/a", "1/b", "2/a") }, save = { saved = it })

    @Test
    fun resetTopicForgetsOnlyItsExperiments() {
        progress.reset(1)

        assertEquals(setOf("2/a"), progress.ran.value)
        assertEquals(setOf("2/a"), saved)
    }

    @Test
    fun resetAllForgetsEveryTopicAndSaves() {
        progress.resetAll()

        assertEquals(emptySet<String>(), progress.ran.value)
        assertEquals(emptySet<String>(), saved)
    }

    @Test
    fun experimentWithSeveralActionsIsRanOnlyWhenEveryActionWasDone() {
        val fresh = ExperimentProgress(load = { emptySet() }, save = { saved = it })

        fresh.markRan(3, "x", action = 1, actions = 2)
        assertFalse(ExperimentProgress.key(3, "x") in fresh.ran.value, "сделан один шаг из двух")
        fresh.markRan(3, "x", action = 1, actions = 2)
        assertFalse(ExperimentProgress.key(3, "x") in fresh.ran.value, "тот же шаг ещё раз не считается")

        fresh.markRan(3, "x", action = 0, actions = 2)
        assertTrue(ExperimentProgress.key(3, "x") in fresh.ran.value)
        assertEquals(fresh.ran.value, saved)
    }

    @Test
    fun singleActionExperimentIsRanAtOnce() {
        val fresh = ExperimentProgress(load = { emptySet() }, save = { saved = it })
        fresh.markRan(3, "x", action = 0, actions = 1)
        assertTrue(ExperimentProgress.key(3, "x") in fresh.ran.value)
    }

    @Test
    fun resetTopicForgetsItsStartedActionsToo() {
        val fresh = ExperimentProgress(load = { emptySet() }, save = { saved = it })
        fresh.markRan(3, "x", action = 0, actions = 2)
        fresh.reset(3)
        assertEquals(emptySet<String>(), fresh.ran.value)
    }
}
