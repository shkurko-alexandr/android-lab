package shkurko.lab.coroutines.core.codeextractor

/**
 * Код опыта для вкладки «Код»: тело `Experiment(…) { … }`, вырезанное из исходника `*Experiments.kt` при сборке
 * ([main] пишет его в assets). Так на экране ровно тот код, что запускается. Вызовы трассировки, которые нужны
 * только таймлайну, убираются или заменяются обычными.
 */
object ExperimentCode {

    /**
     * Код вкладки «Код» для каждого опыта темы по его id — то же, что на экране и в отзыве. Описание опыта сюда
     * не входит: экран показывает его над кодом цитатой.
     *
     * @param source исходник `XxxExperiments.kt`; @param studied исходник `Xxx.kt` (может быть пустым).
     */
    fun forTopic(source: String, studied: String): Map<String, String> = extract(source).associate { experiment ->
        val calls = studied(experiment.bodies.joinToString("\n"), listOf(studied, source))
        experiment.id to render(experiment.labels, experiment.bodies, calls)
    }

    /** Опыт из исходника: [id], подписи шагов [labels] и тела шагов [bodies] (у опыта без шагов — одно). */
    data class Extracted(val id: String, val labels: List<String>, val bodies: List<String>)

    /**
     * Тела шагов (у нескольких — с заголовком `// ▶ …`) и изучаемый код [studied], который они вызывают.
     * `val` — над телами: объявление читается до того, как его используют; функции и классы — ниже.
     */
    fun render(labels: List<String>, bodies: List<String>, studied: List<String>): String {
        val (values, functions) = studied.partition { it.startsWith("val ") }
        val parts = mutableListOf<String>()
        if (values.isNotEmpty()) parts += values.joinToString("\n")
        bodies.forEachIndexed { i, body ->
            parts += if (bodies.size > 1) "// ▶ ${labels.getOrElse(i) { "" }}\n$body" else body
        }
        parts += functions
        return parts.joinToString("\n\n")
    }

    /** Опыты файла по порядку: id, подписи шагов и тела, уже очищенные. */
    fun extract(source: String): List<Extracted> = buildList {
        var from = 0
        while (true) {
            val call = EXPERIMENT.find(source, from) ?: break
            val argsEnd = matchClose(source, call.range.last)
            val args = source.substring(call.range.last, argsEnd + 1)
            val lambda = trailingLambda(source, argsEnd)
            val id = ID.find(args)?.groupValues?.get(1) ?: STRING_ARG.find(args)?.groupValues?.get(1).orEmpty()
            this += if (lambda != null) {
                Extracted(id, emptyList(), listOf(clean(source.substring(lambda.first + 1, lambda.last))))
            } else {
                val steps = steps(args)
                Extracted(id, steps.map { it.first }, steps.map { it.second })
            }
            from = lambda?.last ?: argsEnd
        }
    }

    /**
     * Объявления из [sources] (функции, классы, `val`), которые вызывает [code], — без KDoc и служебного.
     * Класс попадает, если код называет его или его функцию (`doorbell.ring(…)` → `class Doorbell`).
     */
    fun studied(code: String, sources: List<String>): List<String> {
        val bare = withoutStrings(code)
        val called = { name: String -> Regex("""\b$name\b""").containsMatchIn(bare) }
        // `val` верхнего уровня, который код объявляет у себя заново, — другая переменная: показывать его — дубль
        val local = LOCAL_VAL.findAll(bare).map { it.groupValues[1] }.toSet()
        val all = sources.flatMap(::declarations).filterNot { it.isVal && it.names.first() in local }
        // Класс, найденный по своему имени, забирает свои методы: однофамильцы в других классах не показываются.
        val byName = all.filter { called(it.names.first()) }
        val claimed = byName.flatMap { it.names.drop(1) }.toSet()
        val byMember = all.filter { decl -> decl !in byName && decl.names.drop(1).any { called(it) && it !in claimed } }
        // в порядке первого упоминания в коде опыта: читаешь код сверху — функции идут в том же порядке
        val firstUse = { decl: Declaration ->
            decl.names.mapNotNull { Regex("""\b$it\b""").find(bare)?.range?.first }.minOrNull() ?: Int.MAX_VALUE
        }
        return all.filter { it in byName || it in byMember }.sortedBy(firstUse).map { decl ->
            clean(decl.text.replace(KDOC, ""))
                .replace(PRIVATE, "")
                .replace("fun Tracer.", "fun ")
        }
    }

    private data class Declaration(val names: List<String>, val text: String, val isVal: Boolean = false)

    /** Объявления верхнего уровня, кроме самой темы опытов. */
    private fun declarations(source: String): List<Declaration> {
        val found = mutableListOf<Declaration>()
        var from = 0
        while (true) {
            val head = DECLARATION.find(source, from) ?: break
            val kind = head.groupValues[1].ifEmpty { head.groupValues[2] }
            val name = head.groupValues[3]
            val end = declarationEnd(source, head.range.last + 1)
            when {
                // сама тема (`val xxxExperiments = ExperimentTopic(…) { … }`) — это опыты, а не то, что они вызывают
                kind == "val" && name.endsWith("Experiments") -> from = end

                else -> {
                    val text = source.substring(head.range.first, end)
                    val members = if (kind == "interface") {
                        emptyList()
                    } else {
                        MEMBER.findAll(text).map { it.groupValues[1] }.toList()
                    }
                    found += Declaration(listOf(name) + members.filter { it != name }, text, isVal = kind == "val")
                    from = end
                }
            }
        }
        return found
    }

    /**
     * Конец объявления: после параметров — блок `{ … }`, если он начинается на этой строке, иначе конец строки.
     * Строка на `=`, `:` или `(` продолжается на следующей: код опытов переносится, чтобы влезть в 48 символов.
     * Выражение идёт дальше и после блока: `} catch …`, `}.flowOn(…)` или `.map { … }` на следующей строке.
     */
    private fun declarationEnd(s: String, afterName: Int): Int {
        var i = afterName
        while (i < s.length && s[i] == ' ') i++
        if (i < s.length && s[i] == '(') i = matchClose(s, i) + 1
        while (true) {
            val brace = s.indexOf('{', i)
            val eol = s.indexOf('\n', i).let { if (it < 0) s.length else it }
            val line = s.substring(i, eol).trimEnd()
            val end = when {
                brace in 0 until eol -> matchClose(s, brace) + 1
                line.endsWith("(") -> matchClose(s, i + line.length - 1) + 1
                else -> eol
            }
            i = when {
                end == eol && eol < s.length && (line.endsWith("=") || line.endsWith(":")) -> eol + 1
                else -> continuation(s, end) ?: return end
            }
        }
    }

    /** Где продолжается выражение, законченное в [end]: на той же строке или следующей; null — закончилось. */
    private fun continuation(s: String, end: Int): Int? {
        val eol = s.indexOf('\n', end).let { if (it < 0) s.length else it }
        if (CONTINUES.containsMatchIn(s.substring(end, eol))) return end
        if (eol == s.length) return null
        val nextEol = s.indexOf('\n', eol + 1).let { if (it < 0) s.length else it }
        return (eol + 1).takeIf { CHAINED.containsMatchIn(s.substring(eol + 1, nextEol)) }
    }

    /** [code] без текста строк: `"sender"` — не вызов `sender()`; шаблоны `$x` и `${…}` остаются. */
    private fun withoutStrings(code: String): String {
        val out = StringBuilder()
        var inString = false
        var i = 0
        while (i < code.length) {
            val c = code[i]
            when {
                c == '"' -> {
                    inString = !inString
                    out.append(c)
                    i++
                }

                !inString -> {
                    out.append(c)
                    i++
                }

                c == '\\' -> i += 2

                code.startsWith($$"${", i) -> {
                    val close = matchClose(code, i + 1)
                    out.append(' ').append(code, i + 2, close).append(' ')
                    i = close + 1
                }

                c == '$' -> {
                    val name = TEMPLATE_NAME.find(code, i + 1)?.takeIf { it.range.first == i + 1 }
                    out.append(' ').append(name?.value.orEmpty()).append(' ')
                    i = (name?.range?.last ?: i) + 1
                }

                else -> i++
            }
        }
        return out.toString()
    }

    /** `{ … }` сразу после `)` в [argsEnd] — диапазон от `{` до `}`; нет — null. */
    private fun trailingLambda(s: String, argsEnd: Int): IntRange? {
        val open = s.indexOfFirstNonSpace(argsEnd + 1)
        if (open < 0 || s[open] != '{') return null
        return open..matchClose(s, open)
    }

    /** Шаги `ExperimentStep("подпись") { … }` внутри аргументов опыта — по порядку: подпись и тело. */
    private fun steps(args: String): List<Pair<String, String>> = buildList {
        var call = STEP.find(args)
        while (call != null) {
            val argsEnd = matchClose(args, call.range.last)
            val lambda = trailingLambda(args, argsEnd) ?: break
            val label = STRING_ARG.find(args.substring(call.range.last, argsEnd + 1))?.groupValues?.get(1).orEmpty()
            this += label to clean(args.substring(lambda.first + 1, lambda.last))
            call = STEP.find(args, lambda.last)
        }
    }

    /** Пауза так, как её пишут в описании: целые секунды — `1.seconds`, остальное — `1500.milliseconds`. */
    private fun duration(ms: Long) = if (ms % 1000 == 0L) "${ms / 1000}.seconds" else "$ms.milliseconds"

    /** Убрать служебное, выровнять отступ. */
    fun clean(body: String): String {
        val lines = unwrapSuspended(body.trimIndent().lines())
            .filterNot { it.trim() in HIDDEN }
            .map { line ->
                line.replace(PAUSE) { "delay(${duration(it.groupValues[1].replace("_", "").toLong())})" }
                    .replace(PAUSE_VARIABLE, "delay($1)")
                    .replace(BLOCK, "Thread.sleep($1)")
                    .replace(THREAD_SLEEP, "Thread.sleep($1)")
                    .replace(SUSPENDED_INLINE, "$1")
                    .replace("logPlain(", "log(")
                    .trimEnd()
            }
        return lines.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim('\n')
    }

    /**
     * `x = suspended("…") {` (или `blocking`, `threadBusy`) + строки + `}` на том же отступе → `x = <первая строка>`,
     * остальные — на отступ левее.
     */
    private fun unwrapSuspended(lines: List<String>): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        while (i < lines.size) {
            val head = SUSPENDED_OPEN.matchEntire(lines[i])
            val indent = lines[i].takeWhile { it == ' ' }
            val end = if (head == null) -1 else (i + 1 until lines.size).firstOrNull { lines[it] == "$indent}" } ?: -1
            if (head != null && end > i + 1) {
                val inner = lines.subList(i + 1, end)
                out += head.groupValues[1] + inner.first().trim()
                out += inner.drop(1).map { it.removePrefix("    ") }
                i = end + 1
            } else {
                out += lines[i]
                i++
            }
        }
        return out
    }

    /**
     * Строка кода на вкладке не длиннее — столько помещается на телефоне шириной 393 dp (замер на 0.44.2: 46
     * влезает, 47 переносится). Меряется показанный текст — с отступом 2 (`compactIndent`).
     */
    const val WIDTH = 46

    private val EXPERIMENT = Regex("""\bExperiment\(""")
    private val STEP = Regex("""\bExperimentStep\(""")
    private val ID = Regex("""\bid = "([^"]*)"""")
    private val STRING_ARG = Regex(""""([^"]*)"""")

    /** Receiver функции-расширения: `Flow<T>.`, `List<T>?.`. */
    private const val RECEIVER = """(?:\w+(?:<[^>]*>)?\??\.)?"""

    /** `val` — только верхнего уровня, без отступа: иначе попадали бы локальные переменные функций. */
    private val DECLARATION = Regex(
        """(?m)^(?:[ \t]*(?:(?:private|internal|public|override|suspend|inline|data|abstract|open""" +
            """|fun(?= interface))\s+)*(fun|class|interface|object)|(?:(?:private|internal)\s+)?(val))""" +
            """\s+(?:<[^>]*>\s*)?$RECEIVER(\w+)""",
    )
    private val MEMBER = Regex("""\bfun\s+(?:<[^>]*>\s*)?$RECEIVER(\w+)\(""")
    private val CONTINUES = Regex("""^\s*(?:\??\.|catch\b|finally\b|else\b)""")
    private val CHAINED = Regex("""^\s*\??\.\w""")
    private val TEMPLATE_NAME = Regex("""[A-Za-z_]\w*""")
    private val KDOC = Regex("""[ \t]*/\*\*[\s\S]*?\*/\n""")
    private val PRIVATE = Regex("""\bprivate (?!set\b)""")
    private val HIDDEN = setOf("watch()", "bodyFinished()")
    private val LOCAL_VAL = Regex("""\b(?:val|var)\s+(\w+)""")
    private const val STRING = """"(?:[^"\\]|\\.)*""""
    private val PAUSE = Regex("""\bpause\((\d[\d_]*)(?:, $STRING)?\)""")
    private val PAUSE_VARIABLE = Regex("""\bpause\(([a-z]\w*)(?:, $STRING)?\)""")
    private val BLOCK = Regex("""\bblockThread\((\d[\d_]*)(?:, $STRING)?\)""")
    private val THREAD_SLEEP = Regex("""\bthreadSleep\((\d[\d_]*)(?:, $STRING)?\)""")

    // threadBusy, threadComputes — запись работы обычного потока (опыты без корутин): на вкладке виден только блок
    private val SUSPENDED_INLINE = Regex("""\b(?:suspended|blocking|threadBusy|threadComputes)\($STRING\) \{ (.*) \}""")
    private val SUSPENDED_OPEN = Regex("""(.*)\b(?:suspended|blocking|threadBusy|threadComputes)\($STRING\) \{""")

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
                s.startsWith($$"${", i) -> i = matchClose(s, i + 1) + 1
                else -> i++
            }
        }
        error("незакрытая строка с позиции $from")
    }
}
