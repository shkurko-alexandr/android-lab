package shkurko.lab.coroutines.lessons.content

import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import shkurko.lab.coroutines.core.codeextractor.ExperimentCode
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.lessons.model.Concept
import shkurko.lab.coroutines.lessons.model.Form
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.coroutines.theory.coroutinesTheory
import shkurko.lab.kit.theory.asText

/** Кусок урока на экране: [where] — где он, для сообщения теста. */
class Piece(val where: String, val text: String)

/** Что урок показывает: стартовый экран, карточки, а у опытов — заголовок, описание и код вкладки «Код». */
fun pieces(lesson: Lesson): List<Piece> = buildList {
    add(Piece("стартовый экран", "${lesson.title}\n${lesson.topic.fullSummary}"))
    val env = ExperimentEnv(CoroutineScope(Job()), Tracer())
    val experiments = lesson.topic.experiments(env).associateBy { it.id }
    lesson.steps.forEach { step ->
        when (step) {
            is LessonStep.CardStep -> add(Piece("карточка ${step.cardId}", step.shown(coroutinesTheory).asText()))

            is LessonStep.Experiment -> {
                val experiment = experiments.getValue(step.id)
                val text = "${experiment.title}\n${experiment.description}\n${experimentCode(step.topic, step.id)}"
                add(Piece("опыт ${step.topic}/${step.id}", text))
            }
        }
    }
}

/** Понятия, чьи метки нашлись в тексте. */
fun found(text: String): List<Concept> =
    allConcepts.filter { concept -> concept.markers.any { it.containsMatchIn(text) } }

/** Все понятия: готовых уроков и плана. */
val allConcepts: List<Concept> = Concepts.all + PlannedConcepts.all

/** Код опытов по темам — как на вкладке «Код»: из исходников `*Experiments.kt` и изучаемого `Xxx.kt` рядом. */
private val codes: Map<Int, Map<String, String>> by lazy {
    File("../experiments/src/main/kotlin").walk().filter { it.name.endsWith("Experiments.kt") }
        .associate { file ->
            val text = file.readText()
            val number = Regex("""\bnumber = (\d+)""").find(text)!!.groupValues[1].toInt()
            val studied = File(file.parentFile, file.name.removeSuffix("Experiments.kt") + ".kt")
            number to ExperimentCode.forTopic(text, studied.takeIf { it.exists() }?.readText().orEmpty())
        }
}

/** Код опыта, как на вкладке «Код». */
fun experimentCode(topic: Int, id: String): String = codes.getValue(topic).getValue(id)

/** Где в тексте встречается понятие: участки, на которых сработали его метки. */
fun occurrences(concept: Concept, text: String): List<IntRange> =
    concept.markers.flatMap { marker -> marker.findAll(text).map { it.range } }

/** Форма прикрывает вхождение понятия: знакома по имени или её шаблон накрывает участок целиком. */
fun Form.covers(concept: Concept, at: IntRange, text: String): Boolean = concept in concepts &&
    (pattern == null || pattern.findAll(text).any { at.first >= it.range.first && at.last <= it.range.last })

/** Форма есть в тексте. */
fun Form.isIn(text: String): Boolean =
    pattern?.containsMatchIn(text) ?: concepts.any { occurrences(it, text).isNotEmpty() }

/** Участок с соседними словами — для сообщения теста. */
fun snippet(text: String, at: IntRange): String =
    text.substring((at.first - 20).coerceAtLeast(0), (at.last + 21).coerceAtMost(text.length)).replace('\n', ' ')
