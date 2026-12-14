package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.RatedPart
import shkurko.lab.kit.feedback.RatingForm
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.asText

/** Отзыв о шаге урока — опыте, карточке — собирается в одном месте: урок и код шага. */
class FeedbackSubjectTest {

    @Test
    fun experimentIsLessonStepWithTitleDescriptionAndCode() {
        val subject = FeedbackSubject.experiment(
            lesson = "io-pool-lesson",
            step = "io-pool",
            number = "Т.4.2",
            experimentTitle = "Пул IO",
            description = "64 потока",
            code = "withContext(IO) { }",
        )
        val before = FeedbackSubject(
            kind = FeedbackKind.Lessons,
            part = "lessons",
            topic = "io-pool-lesson",
            id = "io-pool",
            number = "Т.4.2",
            text = "Пул IO\n\n64 потока\n\nwithContext(IO) { }",
            form = RatingForm(
                title = "Оцените опыт Т.4.2",
                about = "этом опыте",
                parts = setOf(RatedPart.Text, RatedPart.Code, RatedPart.Trace),
                textLabel = "Описание",
            ),
        )
        assertEquals(before, subject)
    }

    @Test
    fun cardKnowsCodeAndAnalogyFromTheCardItself() {
        val card = TheoryCard("own-1", "Ситуация", null, "Экран замер", analogy = "Очередь", bad = "sleep()")
        val subject = FeedbackSubject.lessonCard(
            card,
            lesson = "why-freeze",
            step = "card:own-1",
            number = "Т.1.2",
        )
        val before = FeedbackSubject(
            kind = FeedbackKind.Lessons,
            part = "lessons",
            topic = "why-freeze",
            id = "card:own-1",
            number = "Т.1.2",
            text = card.asText(),
            form = RatingForm(
                title = "Оцените карточку Т.1.2",
                about = "этой карточке",
                parts = setOf(RatedPart.Text, RatedPart.Analogy, RatedPart.Code),
                textLabel = "Текст",
            ),
        )
        assertEquals(before, subject)
    }

    @Test
    fun cardWithoutCodeAndAnalogyDoesNotAskToRateThem() {
        val card = TheoryCard("own-2", "Проверь себя", null, "Что будет?", question = "Что выведет лог?")
        val subject = FeedbackSubject.lessonCard(
            card,
            lesson = "why-freeze",
            step = "card:own-2",
            number = "Т.1.3",
        )
        assertEquals(setOf(RatedPart.Text), subject.form.parts)
    }
}
