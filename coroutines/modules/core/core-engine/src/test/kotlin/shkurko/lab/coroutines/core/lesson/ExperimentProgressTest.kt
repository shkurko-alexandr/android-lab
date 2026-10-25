package shkurko.lab.coroutines.core.lesson

import org.junit.jupiter.api.Assertions.assertEquals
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
}
