package shkurko.lab.coroutines.lessons.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.coroutines.lessons.testutil.testLesson

class ConceptEntryTest {

    @Test
    fun apiNamesKeepTheirCaseAndTermsStartCapitalized() {
        fun title(
            concept: String,
        ) = ConceptEntry(Concept(concept, emptyList(), emptyList(), emptyList()), testLesson(1), null, null).title

        assertEquals("callbackFlow", title("callbackFlow"))
        assertEquals("Главный поток", title("главный поток"))
    }
}
