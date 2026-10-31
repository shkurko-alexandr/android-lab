package shkurko.lab.coroutines.core.engine.trace

import java.io.IOException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShortErrorTest {

    @Test
    fun errorIsSimpleClassNameAndMessageWithoutPackage() {
        assertEquals("IOException: сеть упала", shortError(IOException("сеть упала")))
        assertEquals("IllegalStateException", shortError(IllegalStateException()))
    }

    @Test
    fun longMultilineMessageIsCutToFirstLineSoLogDoesNotFillScreen() {
        val flowInvariant = IllegalStateException(
            "Flow invariant is violated:\n\t\tEmission from another coroutine is detected.\n\t\tChild of " +
                "StandaloneCoroutine{Active}@1a2b, expected child of StandaloneCoroutine{Active}@3c4d.",
        )
        assertEquals("IllegalStateException: Flow invariant is violated:", shortError(flowInvariant))

        val long = shortError(RuntimeException("x".repeat(200)))
        assertTrue(long.length <= 80 && long.endsWith("…"), long)
    }

    @Test
    fun laneShowsOnlyMessageOfError() {
        assertEquals("сеть упала", errorMessage(IOException("сеть упала")))
        assertEquals("IllegalStateException", errorMessage(IllegalStateException()))
    }
}
