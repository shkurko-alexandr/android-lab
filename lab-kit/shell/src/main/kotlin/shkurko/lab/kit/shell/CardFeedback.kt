package shkurko.lab.kit.shell

import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.asText

/** Кто оставил отзыв — то, что из [FeedbackUser] уходит в строку таблицы. */
data class FeedbackAuthor(val name: String, val installId: String, val device: String, val android: String)

val FeedbackUser.author: FeedbackAuthor get() = FeedbackAuthor(name.value, installId, device, android)

/**
 * Черновик отзыва о карточке [cardId] → строка для таблицы. Раздел и тема — кодами, а не названиями:
 * переименование не рвёт историю; текст карточки — снимком на момент отзыва. Нет такой карточки — null.
 */
fun Theory.feedbackFor(
    cardId: String,
    draft: FeedbackDraft,
    author: FeedbackAuthor,
    appVersion: String,
    timestamp: String,
): Feedback? {
    val (topic, card) = findCard(cardId) ?: return null
    return Feedback(
        timestamp = timestamp,
        appVersion = appVersion,
        user = author.name,
        installId = author.installId,
        device = author.device,
        android = author.android,
        part = partOf(topic).id,
        topic = topic.id,
        cardId = card.id,
        parts = draft.parts,
        comment = draft.comment.trim(),
        cardText = card.asText(),
    )
}
