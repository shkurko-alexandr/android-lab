package shkurko.lab.coroutines.lessons.content

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import shkurko.lab.coroutines.core.engine.model.ExperimentEnv
import shkurko.lab.coroutines.core.engine.model.GOAL_LABEL
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.kit.designsystem.component.SectionIntro
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theorytesting.StartPageText
import shkurko.lab.kit.theorytesting.TheoryContentRules

/**
 * Свои карточки уроков — по тем же правилам, что карточки теории (влезает в экран, код ≤ 40 символов…), кроме
 * «аналогия у каждой»: в уроке она одна на утверждение.
 * Правила считают «теорию»: собираем её из карточек уроков — обычные в один раздел, «проверь себя» (с вопросом) —
 * в раздел вопросов.
 */
class LessonCardsContentTest : TheoryContentRules() {
    override val lastLesson = 45
    override val questionsPartId = "lesson-checks"
    override val analogyOnEveryCard = false

    // labkit-047: что с ними делать, решает владелец
    override val knownTallCards = setOf(
        "is-it-race-check",
        "state-or-shared-check",
        "channel-first-look",
        "state-or-channel-check",
        "blocking-not-on-default",
        "exception-handler-first-look",
        "own-scope-first-look",
        "flow-first-look",
        "flow-operators-first-look",
        "sample-first-look",
        "state-in-share-in-first-look",
        "one-off-events-channel",
        "produce-first-look",
        "select-first-look",
        "repeat-on-lifecycle-first-look",
        "turbine-first-look",
        "parallel-with-fallback-check",
        "count-suspension-points-check",
    )

    override val theory: Theory = Theory(
        listOf(
            part("lessons") { it.question == null },
            part(questionsPartId) { it.question != null },
        ),
    )

    override val startPages = lessons.map { lesson ->
        val module = moduleOf(lesson)
        val experiments = lesson.topic.experiments(ExperimentEnv(CoroutineScope(Job()), Tracer()))
            .associate { it.id to it.title }
        StartPageText(
            name = "Урок ${lesson.number} «${lesson.title}»",
            section = SectionIntro(module.label, module.title, module.subtitle)
                .takeIf { module.lessons.first() == lesson },
            title = lesson.title,
            about = listOf(lesson.question, "$GOAL_LABEL: ${lesson.goal}"),
            steps = lesson.steps.map { step ->
                when (step) {
                    is LessonStep.Card -> step.card.title
                    is LessonStep.Experiment -> experiments.getValue(step.id)
                }
            },
            stepIcons = true,
        )
    }

    private fun part(id: String, take: (shkurko.lab.kit.theory.TheoryCard) -> Boolean) = TheoryPart(
        id = id,
        title = "Уроки",
        subtitle = "свои карточки уроков",
        topics = lessons.map { lesson ->
            val own = lesson.cardSteps.filterIsInstance<LessonStep.Card>().map { it.card }.filter(take)
            TheoryTopic(id = "${lesson.id}-$id", title = "Урок ${lesson.number}", subtitle = lesson.title, cards = own)
        },
    )
}
