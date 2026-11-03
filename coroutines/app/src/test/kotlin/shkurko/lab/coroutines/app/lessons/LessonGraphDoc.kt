package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.app.lessons.Course.lessonOf

/** docs/LESSON_GRAPH.md — граф курса из словаря понятий и уроков; сверяет `LessonGraphDocTest`. */
object LessonGraphDoc {
    const val CONTEXT_MODULE = 4

    fun render(): String = buildString {
        appendLine("# Граф уроков Coroutines Lab")
        appendLine()
        appendLine(
            "Генерирует `LessonGraphDocTest` из `Concepts.kt`, `PlannedConcepts.kt` и уроков — руками не править.",
        )
        appendLine("Обновить: `UPDATE_DOCS=1 ./gradlew :app:testDebugUnitTest --tests '*LessonGraphDocTest*' --rerun`.")
        appendLine("Правила — `docs/LESSONS_PLAN.md`, принцип 7.")
        appendLine()
        lessonsSection()
        mentionsSection()
        contextSection()
        tableSection()
    }

    /** Урок → урок: B опирается на понятие из A. Стрелки, которые следуют из других, убраны. */
    private fun StringBuilder.lessonsSection() {
        appendLine("## Уроки")
        appendLine()
        appendLine(
            "Стрелка A → B: урок B опирается на понятие, введённое в A; стрелки, которые следуют из других, убраны.",
        )
        appendLine("Пунктирная рамка — урок из плана, ещё не сделан.")
        appendLine()
        appendLine("```mermaid")
        appendLine("flowchart TD")
        Course.lessons.groupBy { it.module }.forEach { (module, inModule) ->
            appendLine("  subgraph m$module[\"$module. ${inModule.first().moduleTitle}\"]")
            inModule.forEach { appendLine("    L${it.number}[\"${it.number}. ${it.title}\"]") }
            appendLine("  end")
        }
        lessonEdges().forEach { (from, to) -> appendLine("  L$from --> L$to") }
        appendLine("  classDef planned stroke-dasharray: 5 5")
        appendLine("  class ${Course.lessons.filter { it.planned }.joinToString(",") { "L${it.number}" }} planned")
        appendLine("```")
        appendLine()
    }

    private fun lessonEdges(): List<Pair<Int, Int>> {
        val direct: Map<Int, Set<Int>> = Course.lessons.associate { lesson ->
            lesson.number to Course.reliesOn(lesson).map { lessonOf(it) }.filter { it != lesson.number }.toSet()
        }
        val reach = mutableMapOf<Int, Set<Int>>()
        fun reachable(n: Int): Set<Int> = reach.getOrPut(n) {
            direct.getValue(n).flatMap { reachable(it) + it }.toSet()
        }
        return Course.lessons.flatMap { lesson ->
            val from = direct.getValue(lesson.number)
            from.filter { a -> from.none { b -> b != a && a in reachable(b) } }.sorted().map { it to lesson.number }
        }
    }

    private fun StringBuilder.mentionsSection() {
        appendLine("## Упоминания наперёд")
        appendLine()
        appendLine("Понятие названо раньше своего урока, с пояснением на месте (`mentions` урока).")
        appendLine()
        appendLine("| Урок | Упоминает | Вводит урок |")
        appendLine("|---|---|---|")
        Course.lessons.forEach { lesson ->
            lesson.mentions.forEach { appendLine("| ${lesson.number} | $it | ${Course.introducedIn[it] ?: "—"} |") }
        }
        appendLine()
    }

    /** Понятия модуля «Контекст», кто на них опирается напрямую и кто упоминает их раньше. */
    private fun StringBuilder.contextSection() {
        val module = Course.lessons.filter { it.module == CONTEXT_MODULE }
        val own = module.flatMap { it.introduces }.toSet()
        val dependents = allConcepts.filter { c -> c !in own && c.needs.any { it in own } }
        appendLine("## Модуль ${CONTEXT_MODULE}. ${module.first().moduleTitle}")
        appendLine()
        appendLine("Понятия модуля (рамка) и понятия курса, которым они нужны напрямую; в скобках — урок.")
        appendLine("Пунктир — упоминание до урока модуля.")
        appendLine()
        appendLine("```mermaid")
        appendLine("flowchart LR")
        appendLine("  subgraph ctx[\"модуль $CONTEXT_MODULE\"]")
        own.forEach { appendLine("    ${node(it)}") }
        appendLine("  end")
        dependents.forEach { appendLine("  ${node(it)}") }
        (own + dependents).forEach { c ->
            c.needs.filter { it in own }.forEach { appendLine("  ${id(it)} --> ${id(c)}") }
        }
        Course.lessons.forEach { lesson ->
            lesson.mentions.filter {
                it in own
            }.forEach { appendLine("  U${lesson.number}([\"урок ${lesson.number}\"]) -.-> ${id(it)}") }
        }
        appendLine("```")
        appendLine()
    }

    private fun id(concept: Concept) = "C${allConcepts.indexOf(concept)}"

    private fun node(concept: Concept) = "${id(concept)}[\"$concept (${Course.introducedIn[concept]})\"]"

    private fun StringBuilder.tableSection() {
        appendLine("## Уроки по понятиям")
        appendLine()
        appendLine("«Опирается» — предпосылки вводимых понятий и найденное в карточках, описаниях и коде опытов.")
        appendLine()
        appendLine("| № | Урок | Вводит | Опирается на |")
        appendLine("|---|---|---|---|")
        Course.lessons.forEach { lesson ->
            val relies = Course.reliesOn(lesson).sortedBy { lessonOf(it) }.joinToString { "$it (${lessonOf(it)})" }
            val title = if (lesson.planned) "${lesson.title} *(план)*" else lesson.title
            appendLine("| ${lesson.number} | $title | ${lesson.introduces.joinToString()} | $relies |")
        }
    }
}
