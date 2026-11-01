package shkurko.lab.kit.shell

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackKind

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
    val hasCode: Boolean = true,
    val hasAnalogy: Boolean = false,
    val subject: String = "этом опыте",
    val textLabel: String = "Описание",
    val hasTrace: Boolean = true,
) {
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
 * Звезда отзыва в шапке экрана курса (внизу у опыта места нет — там кнопка действия). Как у карточки:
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
