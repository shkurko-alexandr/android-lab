package shkurko.lab.coroutines.core.engine.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StepKindTest {

    @Test
    fun experimentAndQuestionAreNotDoneJustByOpening() {
        assertEquals(listOf(StepKind.Situation, StepKind.Theory), StepKind.entries.filter { it.doneOnOpen })
    }
}
