package shkurko.lab.kit.feedback

/**
 * CSV по RFC 4180: поле в кавычках, если в нём есть запятая, кавычка или перенос строки;
 * кавычка внутри удваивается. Тот же формат читают Google Sheets и Excel.
 */
internal object FeedbackCsv {
    /** Символы, из-за которых поле берут в кавычки (RFC 4180). */
    private const val SPECIAL = ",\"\n\r"

    fun header(): String = row(Feedback.COLUMNS)

    fun row(feedback: Feedback): String = row(feedback.values())

    /** Файл целиком: заголовок и по строке на отзыв. */
    fun document(items: List<Feedback>): String =
        (listOf(header()) + items.map(::row)).joinToString("\n", postfix = "\n")

    /** Разбирает файл, записанный [document]: первая строка — заголовок, по нему поля и находятся. */
    fun parse(text: String): List<Feedback> {
        val records = records(text).filter { it.any(String::isNotEmpty) }
        val header = records.firstOrNull() ?: return emptyList()
        return records.drop(1).map { values -> Feedback.fromColumns(header.zip(values).toMap()) }
    }

    private fun row(values: List<String>) = values.joinToString(",") { escape(it) }

    private fun escape(value: String): String = if (value.any { it in SPECIAL }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

    /** Посимвольный разбор: переносы строк внутри кавычек — часть поля, а не конец записи. */
    private fun records(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> {
                    field.append('"')
                    i++
                }

                c == '"' -> quoted = !quoted

                !quoted && c == ',' -> {
                    fields += field.toString()
                    field.clear()
                }

                !quoted && c == '\n' -> {
                    fields += field.toString()
                    field.clear()
                    records += fields.toList()
                    fields.clear()
                }

                !quoted && c == '\r' -> Unit

                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || fields.isNotEmpty()) records += (fields + field.toString())
        return records
    }
}
