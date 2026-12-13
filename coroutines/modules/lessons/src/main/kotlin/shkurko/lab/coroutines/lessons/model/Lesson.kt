package shkurko.lab.coroutines.lessons.model

import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.progress.stepIds
import shkurko.lab.coroutines.experiments.experimentTopic
import shkurko.lab.kit.feedback.Feedback
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.shell.FeedbackSubject
import shkurko.lab.kit.theory.TheoryCard

/**
 * Урок (эксперимент): лента из карточек и опытов — ответ на один вопрос [question], 5–7 шагов.
 * [id] — постоянный код урока латиницей (отзывы, время на шагах). [goal] — «После урока сможешь: …».
 * [introduces] — понятия, механику которых урок объясняет (словарь — `content.Concepts`); опирается он на то, что нашлось в его тексте
 * и коде опытов, — это должно быть введено раньше. [magic] — формы понятий из уроков дальше, которые урок впервые
 * показывает с пояснением «зачем» на месте ([Form]); дальше они знакомы. Правила — docs/product/content/LESSONS.md, проверяет
 * `LessonConceptsTest`; план курса — docs/LESSONS_PLAN.md. [claims] — утверждения, на которые урок отвечает, по
 * порядку: строки его таблицы «утверждение × роль» (docs/LESSON_CLAIMS.md).
 */
class Lesson(
    val number: Int,
    val id: String,
    val title: String,
    val question: String,
    val goal: String,
    val introduces: List<Concept>,
    val steps: List<LessonStep>,
    val magic: List<Form> = emptyList(),
    val claims: List<Claim> = emptyList(),
) {
    private val experimentSteps = steps.filterIsInstance<LessonStep.Experiment>()

    val cardSteps: List<LessonStep.Card> = steps.filterIsInstance<LessonStep.Card>()

    /** Порядок страниц ленты: номер карточки — среди карточек урока, опыта — среди его опытов. */
    val pages: List<TopicPage> = run {
        var card = 0
        var experiment = 0
        steps.map { step ->
            when (step) {
                is LessonStep.Card -> TopicPage.Card(card++)
                is LessonStep.Experiment -> TopicPage.Experiment(experiment++)
            }
        }
    }

    /**
     * Ключи прогресса шагов — те же, что считает экран урока. Они же — код шага в отзыве: у карточки и опыта код
     * может совпасть, ключ — нет.
     */
    val stepIds: List<String> get() = stepIds(pages, experimentSteps.map { it.id }, cardSteps.map { it.id })

    fun stepId(step: LessonStep): String = stepIds[steps.indexOf(step)]

    /**
     * Ключи отзывов о стартовом экране и шагах — те же, что у кнопок отзыва: урок и код шага. Сброс прогресса уроков
     * их забывает.
     */
    val feedbackKeys: Set<String>
        get() = (stepIds + FeedbackSubject.LESSON_INTRO).map { step ->
            Feedback.key(FeedbackKind.Lessons, id, step)
        }.toSet()

    /** Номер шага — «7.4», как в углу страницы; в отзыве перед ним буква раздела. */
    fun stepNumber(step: LessonStep): String = "$number.${steps.indexOf(step) + 1}"

    /**
     * Тема для экрана: опыты урока в порядке ленты — из своих тем опытов, с описанием урока, где оно своё.
     * Код опыта для вкладки «Код» ищется по номеру его темы ([ExperimentTopic.codeTopic]).
     */
    val topic: ExperimentTopic = ExperimentTopic(
        number,
        title,
        summary = question,
        goal = goal,
        needsDevice = experimentSteps.any { experimentTopic(it.topic).needsDevice },
        codeTopic = { id -> experimentSteps.first { it.id == id }.topic },
    ) {
        val byTopic = experimentSteps.map { it.topic }.distinct()
            .associateWith { number -> experimentTopic(number).experiments(this).associateBy { it.id } }
        experimentSteps.map { step -> byTopic.getValue(step.topic).getValue(step.id).withDescription(step.description) }
    }
}

/** Шаг урока: карточка или опыт; [serves] — утверждения, которым шаг служит ([role]). */
sealed interface LessonStep {
    val serves: List<Claim>

    /** Карточка урока: ситуация, понятие под словарь уроков, «проверь себя» (с `question`). */
    data class Card(val card: TheoryCard, override val serves: List<Claim> = emptyList()) : LessonStep {
        val id: String get() = card.id
    }

    /**
     * Опыт [id] темы опытов [topic]; [description] — своё, для урока: карточка перед опытом уже объяснила суть,
     * а термины, попавшие в код мимоходом (имя дорожки, свой поток), надо назвать.
     */
    data class Experiment(
        val topic: Int,
        val id: String,
        val description: String? = null,
        override val serves: List<Claim> = emptyList(),
    ) : LessonStep
}

private fun Experiment.withDescription(text: String?): Experiment =
    if (text == null) this else Experiment(id, title, text, steps, timeline, logThreads, plainThreads, logGap)
