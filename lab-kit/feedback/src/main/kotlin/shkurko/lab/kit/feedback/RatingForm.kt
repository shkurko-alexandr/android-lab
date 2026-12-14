package shkurko.lab.kit.feedback

/**
 * Что спросить в шторке отзыва.
 *
 * @param title заголовок в одну строку («Оцените опыт Т.7.3»): название и так видно в шапке экрана.
 * @param about о чём отзыв, в предложном падеже («этом опыте») — для подсказки в комментарии.
 * @param parts что оценивать: у карточки без кода нет и шкалы кода.
 * @param textLabel как назвать оценку текста (у опыта текст — его описание).
 */
data class RatingForm(
    val title: String,
    val about: String,
    val parts: Set<RatedPart>,
    val textLabel: String = RatedPart.Text.label,
) {
    internal fun label(part: RatedPart): String = if (part == RatedPart.Text) textLabel else part.label
}
