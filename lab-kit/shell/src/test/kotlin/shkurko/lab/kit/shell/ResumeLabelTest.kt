package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.kit.theory.ResumePlace
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic

class ResumeLabelTest {

    private fun part(id: String, title: String) = TheoryPart(
        id = id,
        title = title,
        subtitle = "",
        topics = listOf(TheoryTopic(id = "$id-coroutines", title = "Корутины", subtitle = "", cards = emptyList())),
    )

    @Test
    fun topicsWithSameTitleDifferByPart() {
        val theory = Theory(listOf(part("practices", "Лучшие практики"), part("tricky", "Каверзные вопросы")))

        assertEquals(
            listOf("Лучшие практики · Корутины", "Каверзные вопросы · Корутины"),
            theory.topics.map { theory.resumeLabel(ResumePlace(it, card = null)) },
        )
    }
}
