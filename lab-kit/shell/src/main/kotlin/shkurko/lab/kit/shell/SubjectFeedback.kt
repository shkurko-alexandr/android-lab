package shkurko.lab.kit.shell

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.RatedPart
import shkurko.lab.kit.feedback.RatingForm
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.asText

/**
 * Отзыв не о карточке теории, а о другом экране курса — например, о шаге урока: что показать в шторке
 * и что записать в строку таблицы. Шторка, черновики и очередь — те же, что у карточек.
 *
 * @param topic код темы или урока; @param id код шага: карточки, опыта, `intro`.
 * @param form что спросить в шторке: заголовок, какие части оценить.
 * @param number номер на экране с буквой раздела: «Т.7.3».
 * @param text снимок того, что видел человек (заголовок и код): опыт могут переписать, а отзыв останется понятным.
 */
data class FeedbackSubject(
    val kind: FeedbackKind,
    val part: String,
    val topic: String,
    val id: String,
    val number: String,
    val text: String,
    val form: RatingForm,
) {
    companion object {
        /**
         * Отзыв об опыте урока [lesson] — шаг [step], как и его карточки. В снимок — заголовок, описание и код опыта:
         * так отзыв понятен, даже когда опыт перепишут.
         */
        fun experiment(
            lesson: String,
            step: String,
            number: String,
            experimentTitle: String,
            description: String,
            code: String,
        ) = FeedbackSubject(
            kind = FeedbackKind.Lessons,
            part = LESSONS_PART,
            topic = lesson,
            id = step,
            number = number,
            text = listOf(experimentTitle, description, code).joinToString("\n\n"),
            form = RatingForm(
                title = "Оцените опыт $number",
                about = "этом опыте",
                parts = setOf(RatedPart.Text, RatedPart.Code, RatedPart.Trace),
                textLabel = "Описание",
            ),
        )

        /** Отзыв о карточке урока [lesson], шаг [step]: что оценивать — по самой карточке. */
        fun lessonCard(card: TheoryCard, lesson: String, step: String, number: String) = FeedbackSubject(
            kind = FeedbackKind.Lessons,
            part = LESSONS_PART,
            topic = lesson,
            id = step,
            number = number,
            text = card.asText(),
            form = RatingForm("Оцените карточку $number", about = "этой карточке", parts = card.ratedParts),
        )

        /**
         * Отзыв о стартовом экране урока [lesson]. [text] — снимок: название, вопрос и цель — урок могут переписать,
         * а отзыв останется понятным.
         */
        fun lessonIntro(lesson: String, number: String, text: String) = FeedbackSubject(
            kind = FeedbackKind.Lessons,
            part = LESSONS_PART,
            topic = lesson,
            id = LESSON_INTRO,
            number = number,
            text = text,
            form = RatingForm("Оцените урок $number", about = "этом уроке", parts = setOf(RatedPart.Text)),
        )

        /** Код отзыва о стартовом экране урока — среди кодов его шагов. */
        const val LESSON_INTRO = "intro"

        private const val LESSONS_PART = "lessons"
    }

    /** Ключ черновика и оценки — как [Feedback.key] у отправленного отзыва. */
    val key: String get() = Feedback.key(kind, topic, id)

    internal fun feedback(
        draft: FeedbackDraft,
        author: FeedbackAuthor,
        appVersion: String,
        timestamp: String,
    ) = Feedback(
        timestamp = timestamp,
        appVersion = appVersion,
        user = author.name,
        installId = author.installId,
        device = author.device,
        android = author.android,
        part = part,
        topic = topic,
        cardId = id,
        parts = draft.parts,
        comment = draft.comment.trim(),
        cardText = text,
        kind = kind,
        number = number,
    )
}

/**
 * Звезда отзыва — одна на карточке, опыте и стартовом экране: контур — отзыва нет или черновик ещё не отправлен
 * (тогда цветной), заливка — отзыв отправлен.
 */
@Composable
internal fun FeedbackIconButton(draft: Boolean, sent: Boolean, onClick: () -> Unit) {
    val description = when {
        draft -> "Отзыв сохранён, ещё не отправлен"
        sent -> "Отзыв отправлен — изменить"
        else -> "Оценить"
    }
    IconButton(onClick = onClick) {
        Icon(
            if (!draft && sent) LabIcons.Star else LabIcons.StarOutline,
            contentDescription = description,
            tint = if (draft || sent) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
