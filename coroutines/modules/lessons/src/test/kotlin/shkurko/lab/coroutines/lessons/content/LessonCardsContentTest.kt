package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.LessonStep
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theorytesting.TheoryContentRules

/**
 * Свои карточки уроков — по тем же правилам, что карточки теории (влезает в экран, код ≤ 40 символов…), кроме
 * «аналогия у каждой»: в уроке она одна на утверждение.
 * Правила считают «теорию»: собираем её из карточек уроков — обычные в один раздел, «проверь себя» (с вопросом) —
 * в раздел вопросов.
 */
class LessonCardsContentTest : TheoryContentRules() {
    override val lastLesson = 21
    override val questionsPartId = "lesson-checks"
    override val analogyOnEveryCard = false

    override val theory: Theory = Theory(
        listOf(
            part("lessons") { it.question == null },
            part(questionsPartId) { it.question != null },
        ),
    )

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
