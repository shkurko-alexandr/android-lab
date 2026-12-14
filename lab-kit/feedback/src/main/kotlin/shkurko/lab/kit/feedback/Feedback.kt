package shkurko.lab.kit.feedback

/**
 * Один отзыв: о карточке теории или о шаге урока ([kind]). Одна строка в таблице и в CSV — порядок полей задаёт
 * [Feedback.COLUMNS]. Все отзывы — на один лист таблицы, вид отзыва — колонка `kind`.
 *
 * @param timestamp время отзыва, ISO-8601 (UTC).
 * @param user имя, которое человек ввёл при первом запуске; пусто — анонимно, тогда смотрим на [installId].
 * @param installId случайный id установки — отличает анонимных пользователей друг от друга.
 * @param kind о чём отзыв: карточка теории или шаг урока.
 * @param part код раздела теории (`basics`); у урока — `lessons`.
 * @param topic код темы (`cancellation`) или урока.
 * @param cardId код карточки (`launch-vs-async`), опыта урока (`doorbell`) или `intro` — стартовый экран урока.
 * @param parts оценки частей ([RatedPart]): 1 — «непонятно» … 5 — «отлично», каждая по желанию.
 * @param number номер на экране в момент отзыва: «П.4.3», «Т.7.4» — найти глазами; ключ — [cardId], номер сдвигается.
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
    val kind: FeedbackKind = FeedbackKind.Theory,
    val number: String = "",
) {
    /** Значения в порядке [COLUMNS]. Нет оценки части — пустая ячейка. */
    internal fun values(): List<String> = CELLS.map { (_, cell) -> cell(this) }

    /** Чей это отзыв на экране: у карточки теории — её код, у шага урока — «урок/шаг» (шаги разных уроков могут совпасть). */
    val key: String get() = key(kind, topic, cardId)

    companion object {
        fun key(kind: FeedbackKind, topic: String, id: String): String =
            if (kind == FeedbackKind.Theory) id else "${kind.id}:$topic/$id"

        /** Колонка и что в неё писать — в порядке таблицы. */
        private val CELLS: List<Pair<String, (Feedback) -> String>> = buildList {
            add("timestamp" to Feedback::timestamp)
            add("appVersion" to Feedback::appVersion)
            add("user" to Feedback::user)
            add("installId" to Feedback::installId)
            add("device" to Feedback::device)
            add("android" to Feedback::android)
            add("kind" to { it.kind.id })
            add("part" to Feedback::part)
            add("topic" to Feedback::topic)
            add("cardId" to Feedback::cardId)
            add("number" to Feedback::number)
            RatedPart.entries.forEach { part -> add(part.column to { it.parts[part]?.toString().orEmpty() }) }
            add("comment" to Feedback::comment)
            add("cardText" to Feedback::cardText)
        }

        /** Названия колонок: Apps Script пишет по ним, новые колонки он добавляет сам (docs/setup/FEEDBACK.md). */
        internal val COLUMNS = CELLS.map { (column, _) -> column }

        /** Строка CSV по названиям колонок → отзыв: порядок столбцов в файле не важен. */
        internal fun fromColumns(row: Map<String, String>): Feedback {
            fun get(name: String) = row[name].orEmpty()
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
                parts = PartRatings(
                    buildMap {
                        RatedPart.entries.forEach { part -> get(part.column).toIntOrNull()?.let { put(part, it) } }
                    },
                ),
                comment = get("comment"),
                cardText = get("cardText"),
                kind = FeedbackKind.entries.firstOrNull { it.id == get("kind") } ?: FeedbackKind.Theory,
                number = get("number"),
            )
        }
    }
}

/** О чём отзыв: [id] — значение колонки `kind`. */
enum class FeedbackKind(val id: String) {
    Theory("theory"),
    Lessons("lessons"),
}
