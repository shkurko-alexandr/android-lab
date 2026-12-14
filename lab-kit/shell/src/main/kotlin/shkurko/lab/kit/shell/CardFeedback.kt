package shkurko.lab.kit.shell

import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.asText
import shkurko.lab.kit.theory.hasAnalogy
import shkurko.lab.kit.theory.hasCode
import shkurko.lab.kit.theory.introCardId

/** Кто оставил отзыв — то, что из [FeedbackUser] уходит в строку таблицы. */
internal data class FeedbackAuthor(val name: String, val installId: String, val device: String, val android: String)

internal val FeedbackUser.author: FeedbackAuthor get() = FeedbackAuthor(name.value, installId, device, android)

/**
 * Отзыв о карточке теории [card] или стартовом экране её темы (`intro:<тема>`). Раздел и тема — кодами, а не
 * названиями: переименование не рвёт историю; текст карточки — снимком на момент отзыва.
 */
internal fun Theory.feedbackSubject(card: TheoryCard): FeedbackSubject {
    val (topic, _) = checkNotNull(findCard(card.id)) { "нет карточки ${card.id}" }
    val intro = card.id == topic.introCardId
    val number = "$letter.${checkNotNull(cardNumber(card.id))}"
    return FeedbackSubject(
        kind = FeedbackKind.Theory,
        part = partOf(topic).id,
        topic = topic.id,
        id = card.id,
        number = number,
        title = if (intro) "Оцените тему $number" else "Оцените карточку $number",
        text = card.asText(),
        hasCode = card.hasCode,
        hasAnalogy = card.hasAnalogy,
        subject = if (intro) "этой теме" else "этой карточке",
        textLabel = "Текст",
        hasTrace = false,
    )
}
