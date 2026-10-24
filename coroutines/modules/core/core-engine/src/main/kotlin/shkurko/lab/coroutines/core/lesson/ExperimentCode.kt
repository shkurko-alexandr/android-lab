package shkurko.lab.coroutines.core.lesson

/**
 * Код опыта для вкладки «Код»: тело `Scenario(…) { … }`, вырезанное из исходника `*Experiments.kt`
 * (файл кладётся в assets при сборке). Так на экране ровно тот код, что запускается.
 * Вызовы трассировки, которые нужны только таймлайну, убираются или заменяются обычными.
 */
object ExperimentCode {

    /** Тела всех опытов файла — по порядку, уже очищенные. */
    fun extract(source: String): List<String> {
        val bodies = mutableListOf<String>()
        var from = 0
        while (true) {
            val call = SCENARIO.find(source, from) ?: break
            val argsEnd = matchClose(source, call.range.last)
            val open = source.indexOfFirstNonSpace(argsEnd + 1)
            if (open < 0 || source[open] != '{') {
                from = argsEnd
                continue
            }
            val close = matchClose(source, open)
            bodies += clean(source.substring(open + 1, close))
            from = close
        }
        return bodies
    }

    /** Убрать служебное, выровнять отступ. */
    fun clean(body: String): String {
        val lines = unwrapSuspended(body.trimIndent().lines())
            .filterNot { it.trim() in HIDDEN }
            .map { line ->
                line.replace(PAUSE, "delay($1)")
                    .replace(BLOCK, "Thread.sleep($1)")
                    .replace(SUSPENDED_INLINE, "$1")
                    .replace("logPlain(", "log(")
            }
        return lines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim('\n')
    }

    /** `x = suspended("…") {` + одна строка + `}` → `x = <строка>`. */
    private fun unwrapSuspended(lines: List<String>): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        while (i < lines.size) {
            val head = SUSPENDED_OPEN.matchEntire(lines[i])
            val inner = lines.getOrNull(i + 1)
            val tail = lines.getOrNull(i + 2)
            if (head != null && inner != null && tail?.trim() == "}") {
                out += head.groupValues[1] + inner.trim()
                i += 3
            } else {
                out += lines[i]
                i++
            }
        }
        return out
    }

    private val SCENARIO = Regex("""\bScenario\(""")
    private val HIDDEN = setOf("watch()", "bodyFinished()")
    private const val STRING = """"(?:[^"\\]|\\.)*""""
    private val PAUSE = Regex("""\bpause\((\d[\d_]*)(?:, $STRING)?\)""")
    private val BLOCK = Regex("""\bblockThread\((\d[\d_]*)(?:, $STRING)?\)""")
    private val SUSPENDED_INLINE = Regex("""\bsuspended\($STRING\) \{ (.*) \}""")
    private val SUSPENDED_OPEN = Regex("""(.*)\bsuspended\($STRING\) \{""")

    private fun String.indexOfFirstNonSpace(from: Int): Int =
        (from until length).firstOrNull { !this[it].isWhitespace() } ?: -1

    /** Индекс парной скобки к `(` или `{` в [start]; строки, шаблоны `${…}` и комментарии пропускаются. */
    private fun matchClose(s: String, start: Int): Int {
        var depth = 0
        var i = start
        while (i < s.length) {
            when {
                s.startsWith("\"\"\"", i) -> i = skipString(s, i + 3, raw = true)

                s[i] == '"' -> i = skipString(s, i + 1, raw = false)

                s.startsWith("//", i) -> i = s.indexOf('\n', i).let { if (it < 0) s.length else it }

                s[i] == '(' || s[i] == '{' -> {
                    depth++
                    i++
                }

                s[i] == ')' || s[i] == '}' -> {
                    depth--
                    if (depth == 0) return i
                    i++
                }

                else -> i++
            }
        }
        error("нет парной скобки для позиции $start")
    }

    /** Позиция сразу после закрывающей кавычки строки, начатой перед [from]. */
    private fun skipString(s: String, from: Int, raw: Boolean): Int {
        var i = from
        while (i < s.length) {
            when {
                raw && s.startsWith("\"\"\"", i) -> return i + 3
                !raw && s[i] == '\\' -> i += 2
                !raw && s[i] == '"' -> return i + 1
                s.startsWith("\${", i) -> i = matchClose(s, i + 1) + 1
                else -> i++
            }
        }
        error("незакрытая строка с позиции $from")
    }
}
