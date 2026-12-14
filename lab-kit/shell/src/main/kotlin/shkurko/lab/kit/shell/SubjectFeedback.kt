package shkurko.lab.kit.shell

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.asText
import shkurko.lab.kit.theory.hasAnalogy
import shkurko.lab.kit.theory.hasCode

/**
 * Отзыв не о карточке теории, а о другом экране курса — например, о шаге урока: что показать в шторке
 * и что записать в строку таблицы. Шторка, черновики и очередь — те же, что у карточек.
 *
 * @param topic код темы или урока; @param id код шага: карточки, опыта, `intro`.
 * @param title заголовок шторки в одну строку («Оцените опыт Т.7.3»); @param subject — о чём отзыв, в предложном
 * падеже («этом опыте»): для подсказки в комментарии.
 * @param number номер на экране с буквой раздела: «Т.7.3».
 * @param text снимок того, что видел человек (заголовок и код): опыт могут переписать, а отзыв останется понятным.
 */
data class FeedbackSubject(
    val kind: FeedbackKind,
    val part: String,
    val topic: String,
    val id: String,
    val number: String,
    val title: String,
    val text: String,
    val hasCode: Boolean,
    val hasAnalogy: Boolean,
    val subject: String,
    val textLabel: String,
    val hasTrace: Boolean,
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
            title = "Оцените опыт $number",
            text = listOf(experimentTitle, description, code).joinToString("\n\n"),
            hasCode = true,
            hasAnalogy = false,
            subject = "этом опыте",
            textLabel = "Описание",
            hasTrace = true,
        )

        /** Отзыв о карточке урока [lesson], шаг [step]: что оценивать — по самой карточке. */
        fun lessonCard(card: TheoryCard, lesson: String, step: String, number: String) = FeedbackSubject(
            kind = FeedbackKind.Lessons,
            part = LESSONS_PART,
            topic = lesson,
            id = step,
            number = number,
            title = "Оцените карточку $number",
            text = card.asText(),
            hasCode = card.hasCode,
            hasAnalogy = card.hasAnalogy,
            subject = "этой карточке",
            textLabel = "Текст",
            hasTrace = false,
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
            title = "Оцените урок $number",
            text = text,
            hasCode = false,
            hasAnalogy = false,
            subject = "этом уроке",
            textLabel = "Текст",
            hasTrace = false,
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
