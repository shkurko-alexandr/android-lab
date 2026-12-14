package shkurko.lab.kit.shell

import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.feedback.RatedPart
import shkurko.lab.kit.feedback.RatingForm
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
        text = card.asText(),
        form = RatingForm(
            title = if (intro) "Оцените тему $number" else "Оцените карточку $number",
            about = if (intro) "этой теме" else "этой карточке",
            parts = card.ratedParts,
        ),
    )
}

/** Что оценивать у карточки — по ней самой: и у карточки теории, и у карточки урока. */
internal val TheoryCard.ratedParts: Set<RatedPart>
    get() = buildSet {
        add(RatedPart.Text)
        if (hasAnalogy) add(RatedPart.Analogy)
        if (hasCode) add(RatedPart.Code)
    }
