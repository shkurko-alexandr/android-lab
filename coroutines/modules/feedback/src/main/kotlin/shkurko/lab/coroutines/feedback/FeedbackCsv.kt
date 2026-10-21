package shkurko.lab.coroutines.feedback

/**
 * CSV по RFC 4180: поле в кавычках, если в нём есть запятая, кавычка или перенос строки;
 * кавычка внутри удваивается. Тот же формат читают Google Sheets и Excel.
 */
object FeedbackCsv {

    fun header(): String = row(Feedback.COLUMNS)

    fun row(feedback: Feedback): String = row(feedback.values())

    /** Файл целиком: заголовок и по строке на отзыв. */
    fun document(items: List<Feedback>): String =
        (listOf(header()) + items.map(::row)).joinToString("\n", postfix = "\n")

    /** Разбирает файл, записанный [document] или построчно через [row]. Заголовок пропускает. */
    fun parse(text: String): List<Feedback> = records(text)
        // заголовок пропускаем, даже если в нём меньше колонок (файл прошлой версии)
        .filter { it.firstOrNull() != Feedback.COLUMNS.first() && it.any(String::isNotEmpty) }
        .map(Feedback::fromValues)

    private fun row(values: List<String>) = values.joinToString(",") { escape(it) }

    private fun escape(value: String): String = if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }

    /** Посимвольный разбор: переносы строк внутри кавычек — часть поля, а не конец записи. */
    private fun records(text: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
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
                    records += fields
                    fields = mutableListOf()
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
