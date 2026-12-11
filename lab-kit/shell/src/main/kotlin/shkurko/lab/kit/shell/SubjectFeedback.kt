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
 * Отзыв не о карточке теории, а о другом экране курса — например, об опыте CRL: что показать в шторке
 * и что записать в строку таблицы. Шторка, черновики и очередь — те же, что у карточек.
 *
 * @param topic код темы (у опыта — номер темы опытов); @param id код опыта.
 * @param title заголовок шторки в одну строку («Оцените опыт 1.1»); @param subject — о чём отзыв, в предложном
 * падеже («этом опыте»): для подсказки в комментарии.
 * @param text снимок того, что видел человек (заголовок и код): опыт могут переписать, а отзыв останется понятным.
 */
data class FeedbackSubject(
    val kind: FeedbackKind,
    val part: String,
    val topic: String,
    val id: String,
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
         * Отзыв об опыте CRL — `kind = experiments` под номером его темы [topic]. В снимок — заголовок, описание и код опыта:
         * так отзыв понятен, даже когда опыт перепишут.
         */
        fun experiment(
            topic: Int,
            id: String,
            title: String,
            experimentTitle: String,
            description: String,
            code: String,
        ) = FeedbackSubject(
            kind = FeedbackKind.Experiments,
            part = "experiments",
            topic = "$topic",
            id = id,
            title = title,
            text = listOf(experimentTitle, description, code).joinToString("\n\n"),
            hasCode = true,
            hasAnalogy = false,
            subject = "этом опыте",
            textLabel = "Описание",
            hasTrace = true,
        )

        /** Отзыв о карточке вне экрана теории (лента урока): что оценивать — по самой карточке. */
        fun card(card: TheoryCard, part: String, topic: String, title: String) = FeedbackSubject(
            kind = FeedbackKind.Theory,
            part = part,
            topic = topic,
            id = card.id,
            title = title,
            text = card.asText(),
            hasCode = card.hasCode,
            hasAnalogy = card.hasAnalogy,
            subject = "этой карточке",
            textLabel = "Текст",
            hasTrace = false,
        )
    }

    /** Ключ черновика и оценки — как [Feedback.key] у отправленного отзыва. */
    val key: String get() = Feedback.key(kind, topic, id)

    fun feedback(draft: FeedbackDraft, author: FeedbackAuthor, appVersion: String, timestamp: String) = Feedback(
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
    )
}

/**
 * Звезда отзыва об экране курса (у опыта — в нижней панели, слева от кнопки шага). Как у карточки:
 * контур — черновик ещё не отправлен или отзыва нет, заливка — отзыв отправлен.
 */
@Composable
internal fun FeedbackIconButton(draft: Double?, sent: Double?, onClick: () -> Unit) {
    val description = when {
        draft != null -> "Отзыв сохранён, ещё не отправлен"
        sent != null -> "Отзыв отправлен — изменить"
        else -> "Оценить"
    }
    IconButton(onClick = onClick) {
        Icon(
            if (draft == null && sent != null) LabIcons.Star else LabIcons.StarOutline,
            contentDescription = description,
            tint = if (draft != null || sent != null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
