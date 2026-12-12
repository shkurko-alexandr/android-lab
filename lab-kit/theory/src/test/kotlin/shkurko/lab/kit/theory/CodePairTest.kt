package shkurko.lab.kit.theory

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CodePairTest {

    private val card = TheoryCard(
        id = "offer",
        title = "offer",
        subtitle = null,
        definition = "Суть",
        bad = "offer(1)",
        good = "trySend(1)",
    )

    @Test
    fun mistakeCardSaysBadAndBetter() {
        assertEquals("offer\n\nСуть\n\nПлохо:\noffer(1)\n\nТак лучше:\ntrySend(1)", card.asText())
    }

    @Test
    fun replacementCardSaysBeforeAndAfter() {
        assertEquals(
            "offer\n\nСуть\n\nБыло:\noffer(1)\n\nСтало:\ntrySend(1)",
            card.copy(pair = CodePair.Replacement).asText(),
        )
    }
}
