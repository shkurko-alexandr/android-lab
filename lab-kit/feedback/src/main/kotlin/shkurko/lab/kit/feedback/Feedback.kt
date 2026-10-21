package shkurko.lab.kit.feedback

/**
 * Один отзыв о карточке. Одна строка в таблице и в CSV — порядок полей задаёт [Feedback.COLUMNS].
 *
 * @param timestamp время отзыва, ISO-8601 (UTC).
 * @param user имя, которое человек ввёл при первом запуске; пусто — анонимно, тогда смотрим на [installId].
 * @param installId случайный id установки — отличает анонимных пользователей друг от друга.
 * @param part код раздела теории (`basics`).
 * @param topic код темы (`cancellation`).
 * @param cardId код карточки (`launch-vs-async`).
 * @param parts оценки текста, аналогии и кода: 1 — «непонятно» … 5 — «отлично», каждая по желанию.
 * @param cardText текст карточки в момент отзыва: карточки правятся, а отзыв должен остаться понятным.
 */
data class Feedback(
    val timestamp: String,
    val appVersion: String,
    val user: String,
    val installId: String,
    val device: String,
    val android: String,
    val part: String,
    val topic: String,
    val cardId: String,
    val parts: PartRatings,
    val comment: String,
    val cardText: String = "",
) {
    /** Значения в порядке [COLUMNS]. Нет оценки части — пустая ячейка. */
    fun values(): List<String> = listOf(timestamp, appVersion, user, installId, device, android, part, topic, cardId) +
        listOf(parts.text, parts.analogy, parts.code).map { it?.toString().orEmpty() } +
        listOf(comment, cardText)

    companion object {
        /** Названия колонок: Apps Script пишет по ним, новых колонок он добавляет сам (docs/FEEDBACK.md). */
        val COLUMNS = listOf(
            "timestamp", "appVersion", "user", "installId", "device", "android", "part", "topic", "cardId",
            "textRating", "analogyRating", "codeRating", "comment", "cardText",
        )

        /** Строка CSV по названиям колонок → отзыв: порядок столбцов в файле не важен. */
        fun fromColumns(row: Map<String, String>): Feedback {
            fun get(name: String) = row[name].orEmpty()
            fun rating(name: String) = row[name]?.toIntOrNull()
            return Feedback(
                timestamp = get("timestamp"),
                appVersion = get("appVersion"),
                user = get("user"),
                installId = get("installId"),
                device = get("device"),
                android = get("android"),
                part = get("part"),
                topic = get("topic"),
                cardId = get("cardId"),
                parts = PartRatings(rating("textRating"), rating("analogyRating"), rating("codeRating")),
                comment = get("comment"),
                cardText = get("cardText"),
            )
        }
    }
}

/** Оценки частей карточки 1–5; `null` — эту часть не оценили (или её нет: у карточки без кода нет [code]). */
data class PartRatings(val text: Int? = null, val analogy: Int? = null, val code: Int? = null) {
    private val given get() = listOfNotNull(text, analogy, code)

    val isEmpty: Boolean get() = given.isEmpty()

    /** Средняя по оценённым частям — для кнопки «Ваша оценка» под карточкой; ничего не оценено — `null`. */
    fun average(): Double? = given.takeIf { it.isNotEmpty() }?.average()
}
