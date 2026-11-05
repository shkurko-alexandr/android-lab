package shkurko.lab.coroutines.experiments.l22_compose

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ComposeTest {

    private val started = mutableListOf<String>()
    private val cancelled = mutableListOf<String>()

    private fun effect(composition: CompositionModel) = LaunchedEffectModel(composition) { key ->
        started += key
        try {
            awaitCancellation()
        } finally {
            cancelled += key
        }
    }

    @Test
    fun effectRestartsOnlyWhenKeyChanges() = runTest {
        val composition = CompositionModel(backgroundScope)
        val effect = effect(composition)

        effect.enter("Москва")
        runCurrent()
        effect.recompose("Москва")
        runCurrent()
        effect.recompose("Казань")
        runCurrent()

        assertEquals(listOf("Москва", "Казань"), started)
        assertEquals(listOf("Москва"), cancelled)
    }

    @Test
    fun leavingCompositionCancelsEffect() = runTest {
        val composition = CompositionModel(backgroundScope)
        effect(composition).enter("Москва")
        runCurrent()

        composition.leave()
        runCurrent()

        assertEquals(listOf("Москва"), cancelled)
    }

    @Test
    fun leavingCompositionCancelsItsScopeButNotParent() = runTest {
        val composition = CompositionModel(backgroundScope)
        val onScreen = composition.scope.launch { awaitCancellation() }
        val inViewModel = backgroundScope.launch { awaitCancellation() }
        runCurrent()

        composition.leave()
        runCurrent()

        assertTrue(onScreen.isCancelled)
        assertFalse(inViewModel.isCancelled, "scope ViewModel уход с экрана не трогает")
    }
}
