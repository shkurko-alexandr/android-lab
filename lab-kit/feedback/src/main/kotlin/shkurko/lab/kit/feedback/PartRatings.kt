package shkurko.lab.kit.feedback

/**
 * Что оценивают в отзыве — единственный список частей: из него шторка, колонки таблицы и CSV.
 * Порядок — порядок шкал и колонок.
 *
 * @param column колонка с оценкой.
 * @param label подпись над шкалой.
 */
enum class RatedPart(internal val column: String, internal val label: String) {
    Text("textRating", "Текст"),
    Analogy("analogyRating", "Аналогия"),
    Code("codeRating", "Код"),

    /** Есть только у опыта CRL. */
    Trace("traceRating", "Таймлайн и лог"),
}

/** Оценки частей 1–5; части нет в [ratings] — её не оценили. */
data class PartRatings(private val ratings: Map<RatedPart, Int> = emptyMap()) {
    val isEmpty: Boolean get() = ratings.isEmpty()

    operator fun get(part: RatedPart): Int? = ratings[part]

    /** Шкалу [part] поставили на [step]: 0 — оценку сняли. */
    internal fun withStep(part: RatedPart, step: Int): PartRatings =
        PartRatings(if (step == 0) ratings - part else ratings + (part to step))

    /** Только оценки [parts]: чего в шторке не показали, того человек не оценивал. */
    internal fun only(parts: Set<RatedPart>): PartRatings = PartRatings(ratings.filterKeys { it in parts })
}
