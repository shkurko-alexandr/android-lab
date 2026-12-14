package shkurko.lab.coroutines.lessons.content

import java.io.File
import shkurko.lab.coroutines.core.codeextractor.ExperimentCode
import shkurko.lab.coroutines.lessons.model.LessonStep

/** docs/EXPERIMENT_TOPICS.md — папки `:experiments` и уроки, где стоят их опыты; сверяет `ExperimentTopicsDocTest`. */
object ExperimentTopicsDoc {
    private val root = File("../experiments/src/main/kotlin/shkurko/lab/coroutines/experiments")

    /** Опыт урока: номер урока и id опыта. */
    private class Use(val lesson: Int, val experiment: String)

    fun render(): String = buildString {
        val uses = lessons.flatMap { lesson ->
            lesson.steps.filterIsInstance<LessonStep.Experiment>().map { it.topic.id to Use(lesson.number, it.id) }
        }.groupBy({ it.first }, { it.second })
        // порядок — по первому уроку; темы, которых в уроках нет, — в конце
        val topics = root.listFiles { f -> f.isDirectory }.orEmpty().sortedBy { it.name }
            .sortedBy { uses[it.name]?.first()?.lesson ?: Int.MAX_VALUE }

        appendLine("# Темы опытов Coroutines Lab")
        appendLine()
        appendLine("Генерирует `ExperimentTopicsDocTest` из уроков и папок `:experiments` — руками не править.")
        appendLine(
            "Обновить: `UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*ExperimentTopicsDocTest*' --rerun`.",
        )
        appendLine("Порядок — по первому уроку, где встречается опыт темы.")
        appendLine()
        appendLine("| Папка | О чём | Уроки | Опытов в уроках |")
        appendLine("|---|---|---|---|")
        topics.forEach { topic ->
            val used = uses[topic.name].orEmpty()
            val where = used.map { it.lesson }.distinct().joinToString().ifEmpty { "—" }
            val shown = used.map { it.experiment }.distinct().size
            appendLine("| `${topic.name}` | ${title(topic)} | $where | $shown из ${experimentsIn(topic)} |")
        }
    }

    private fun title(topic: File): String = File(topic, "README.md").useLines { it.first() }.removePrefix("# ")

    private fun experimentsIn(topic: File): Int =
        topic.listFiles { f -> f.name.endsWith("Experiments.kt") }.orEmpty().sumOf { file ->
            ExperimentCode.extract(file.readText()).size
        }
}
