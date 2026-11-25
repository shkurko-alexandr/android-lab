package shkurko.lab.coroutines.lessons.model

/**
 * Сокращение курса — свой код, чтобы примеры и опыты были короче; в настоящем проекте его нет.
 * [code] — как оно выглядит в уроке, [real] — как то же пишут без него. [lessons] — уроки, где оно встречается;
 * null — во многих. [usage] — как его найти в коде уроков; по умолчанию — вызов `имя(` из [code]
 * (`name("A")` — `name(`).
 */
class Shortcut(
    val code: String,
    val what: String,
    val real: String,
    val group: ShortcutGroup,
    val lessons: List<Int>?,
    val usage: Regex = Regex("""(?<![\w.])""" + Regex.escape(code.substringBefore('(')) + """\("""),
) {
    /** «в уроках: 1, 5, 23» — под раскрытой строкой. */
    val where: String get() = lessons?.joinToString(prefix = "в уроках: ") ?: "во многих уроках"
}

/** Группы раздела — по смыслу, в этом порядке. */
enum class ShortcutGroup(val title: String) {
    NamesAndLog("Имена и лог"),
    Errors("Ошибки"),
    Threads("Потоки"),
    FakeWork("Имитация работы"),
    LaunchAndResult("Запуск и итог"),
    Screen("Экран"),
    Measures("Замеры"),
}
