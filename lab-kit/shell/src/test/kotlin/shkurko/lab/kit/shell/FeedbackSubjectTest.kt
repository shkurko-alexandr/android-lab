package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.asText

/** Отзыв об опыте и о карточке в ленте урока собирается в одном месте — с теми же полями, что раньше на экранах. */
class FeedbackSubjectTest {

    @Test
    fun experimentGoesToExperimentsSheetWithTitleDescriptionAndCode() {
        val subject = FeedbackSubject.experiment(
            topic = 4,
            id = "io-pool",
            title = "Оцените опыт 4.2",
            experimentTitle = "Пул IO",
            description = "64 потока",
            code = "withContext(IO) { }",
        )
        val before = FeedbackSubject(
            kind = FeedbackKind.Experiments,
            part = "experiments",
            topic = "4",
            id = "io-pool",
            title = "Оцените опыт 4.2",
            text = "Пул IO\n\n64 потока\n\nwithContext(IO) { }",
            hasCode = true,
            hasAnalogy = false,
            subject = "этом опыте",
            textLabel = "Описание",
            hasTrace = true,
        )
        assertEquals(before, subject)
    }

    @Test
    fun cardKnowsCodeAndAnalogyFromTheCardItself() {
        val card = TheoryCard("own-1", "Ситуация", null, "Экран замер", analogy = "Очередь", bad = "sleep()")
        val subject = FeedbackSubject.card(
            card,
            part = "lessons",
            topic = "why-freeze",
            title = "Оцените карточку урока 1.2",
        )
        val before = FeedbackSubject(
            kind = FeedbackKind.Theory,
            part = "lessons",
            topic = "why-freeze",
            id = "own-1",
            title = "Оцените карточку урока 1.2",
            text = card.asText(),
            hasCode = true,
            hasAnalogy = true,
            subject = "этой карточке",
            textLabel = "Текст",
            hasTrace = false,
        )
        assertEquals(before, subject)
    }

    @Test
    fun cardWithoutCodeAndAnalogyDoesNotAskToRateThem() {
        val card = TheoryCard("own-2", "Проверь себя", null, "Что будет?", question = "Что выведет лог?")
        val subject = FeedbackSubject.card(
            card,
            part = "lessons",
            topic = "why-freeze",
            title = "Оцените карточку урока 1.3",
        )
        assertEquals(false to false, subject.hasCode to subject.hasAnalogy)
    }
}
