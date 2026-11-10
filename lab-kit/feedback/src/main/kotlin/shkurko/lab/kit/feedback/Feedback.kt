package shkurko.lab.kit.feedback

/**
 * Один отзыв: о карточке теории или об опыте ([kind]). Одна строка в таблице и в CSV — порядок полей задаёт
 * [Feedback.COLUMNS]. Лист таблицы выбирает приложение ([sheet]), скрипт только пишет.
 *
 * @param timestamp время отзыва, ISO-8601 (UTC).
 * @param user имя, которое человек ввёл при первом запуске; пусто — анонимно, тогда смотрим на [installId].
 * @param installId случайный id установки — отличает анонимных пользователей друг от друга.
 * @param kind о чём отзыв — от него зависит лист таблицы.
 * @param part код раздела теории (`basics`); у опыта — `experiments`.
 * @param topic код темы (`cancellation`); у опыта — номер темы опытов.
 * @param cardId код карточки (`launch-vs-async`) или опыта (`doorbell`).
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
    val kind: FeedbackKind = FeedbackKind.Theory,
) {
    /** Значения в порядке [COLUMNS]. Нет оценки части — пустая ячейка. */
    fun values(): List<String> =
        listOf(timestamp, appVersion, user, installId, device, android, kind.id, part, topic, cardId) +
            listOf(parts.text, parts.analogy, parts.code, parts.trace).map { it?.toString().orEmpty() } +
            listOf(comment, cardText)

    /** Лист таблицы: вид отзыва и минорная версия — `theory-0.18.X`; все патчи версии — на одном листе. */
    fun sheet(): String = kind.id + "-" + appVersion.split('.').let { v ->
        if (v.size >= 2) v[0] + "." + v[1] + ".X" else "без версии"
    }

    /** Чей это отзыв на экране: у карточки — её код, у опыта — «тема/опыт» (коды опытов разных тем могут совпасть). */
    val key: String get() = key(kind, topic, cardId)

    companion object {
        fun key(kind: FeedbackKind, topic: String, id: String): String =
            if (kind == FeedbackKind.Theory) id else "${kind.id}:$topic/$id"

        /** Названия колонок: Apps Script пишет по ним, новых колонок он добавляет сам (docs/setup/FEEDBACK.md). */
        val COLUMNS = listOf(
            "timestamp", "appVersion", "user", "installId", "device", "android", "kind", "part", "topic", "cardId",
            "textRating", "analogyRating", "codeRating", "traceRating", "comment", "cardText",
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
                parts = PartRatings(
                    rating("textRating"),
                    rating("analogyRating"),
                    rating("codeRating"),
                    rating("traceRating"),
                ),
                comment = get("comment"),
                cardText = get("cardText"),
                kind = FeedbackKind.entries.firstOrNull { it.id == get("kind") } ?: FeedbackKind.Theory,
            )
        }
    }
}

/**
 * Оценки частей карточки 1–5; `null` — эту часть не оценили (или её нет: у карточки без кода нет [code]).
 * [trace] — таймлайн и лог, есть только у опыта CRL.
 */
data class PartRatings(val text: Int? = null, val analogy: Int? = null, val code: Int? = null, val trace: Int? = null) {
    private val given get() = listOfNotNull(text, analogy, code, trace)

    val isEmpty: Boolean get() = given.isEmpty()

    /** Средняя по оценённым частям — для кнопки «Ваша оценка» под карточкой; ничего не оценено — `null`. */
    fun average(): Double? = given.takeIf { it.isNotEmpty() }?.average()
}

/** О чём отзыв: [id] — начало имени листа в таблице и значение колонки `kind`. */
enum class FeedbackKind(val id: String) {
    Theory("theory"),
    Experiments("experiments"),
}
