package shkurko.lab.coroutines.lessons.model

/**
 * Сокращение курса — свой код, чтобы примеры и опыты были короче; в настоящем проекте его нет.
 * [code] — как оно выглядит в уроке, [real] — как то же пишут без него. [lesson] — урок, где оно появляется
 * впервые; null — встречается во многих уроках.
 */
class Shortcut(val code: String, val what: String, val real: String, val lesson: Int? = null) {
    /** Имя вызова из [code]: `name("A")` — «name», `api.upload()` — «api.upload». */
    val call: String get() = code.substringBefore('(')
}
