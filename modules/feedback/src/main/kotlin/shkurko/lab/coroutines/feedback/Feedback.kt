package shkurko.lab.coroutines.feedback

/**
 * Один отзыв о карточке. Одна строка в таблице и в CSV — порядок полей задаёт [Feedback.COLUMNS].
 *
 * @param timestamp время отзыва, ISO-8601 (UTC).
 * @param user имя, которое человек ввёл при первом запуске; пусто — анонимно, тогда смотрим на [installId].
 * @param installId случайный id установки — отличает анонимных пользователей друг от друга.
 * @param part код раздела теории (`basics`), с 0.11.1; раньше — название.
 * @param topic код темы (`cancellation`), с 0.11.1; раньше — название.
 * @param cardId код карточки (`launch-vs-async`), с 0.12.0; раньше — заголовок.
 * @param rating 1 — «непонятно» … 5 — «отлично».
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
    val rating: Int,
    val comment: String,
) {
    /** Значения в порядке [COLUMNS]. */
    fun values(): List<String> = listOf(
        timestamp, appVersion, user, installId, device, android, part, topic, cardId, rating.toString(), comment,
    )

    companion object {
        val COLUMNS = listOf(
            "timestamp", "appVersion", "user", "installId", "device", "android",
            "part", "topic", "cardId", "rating", "comment",
        )

        fun fromValues(v: List<String>): Feedback {
            require(v.size == COLUMNS.size) { "Ожидали ${COLUMNS.size} полей, получили ${v.size}" }
            return Feedback(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9].toInt(), v[10])
        }
    }
}
