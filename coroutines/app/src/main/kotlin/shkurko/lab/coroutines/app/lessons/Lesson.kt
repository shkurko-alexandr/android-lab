package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.TopicPage
import shkurko.lab.coroutines.core.engine.ui.stepIds
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard

/**
 * Урок (эксперимент): лента из карточек теории и опытов темы опытов [source]. Номер — как у темы: по нему
 * вкладка «Код» находит код опытов. Шаги ссылаются на карточки и опыты по коду; если в ленте нужно иначе
 * (без кода, описание короче) — правка копии, разделы «Теория» и «Опыты» не меняются. План — docs/LESSONS_PLAN.md.
 */
class Lesson(val source: ExperimentTopic, val title: String, val summary: String, val steps: List<LessonStep>) {
    val number: Int get() = source.number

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

    /** Ключи прогресса шагов — те же, что считает экран урока. */
    val stepIds: List<String> get() = stepIds(pages, experimentSteps.map { it.id }, cardSteps.map { it.id })

    /** Тема для экрана: опыты темы [source] в порядке ленты, с описанием урока, где оно своё. */
    val topic: ExperimentTopic = ExperimentTopic(number, title, summary, source.needsDevice) {
        val byId = source.experiments(this).associateBy { it.id }
        experimentSteps.map { step -> byId.getValue(step.id).withDescription(step.description) }
    }
}

/** Шаг урока: карточка теории или опыт. */
sealed interface LessonStep {
    /** Карточка теории по коду; [withoutCode] — тот же код покажет опыт рядом, на вкладке «Код». */
    data class Card(val id: String, val withoutCode: Boolean = false) : LessonStep

    /** Опыт темы урока по коду; [description] — своё, короче: карточка перед опытом уже объяснила суть. */
    data class Experiment(val id: String, val description: String? = null) : LessonStep
}

/** Карточка в ленте: без ссылок на опыты (они и так рядом) и, если просили, без кода. */
fun LessonStep.Card.shown(theory: Theory): TheoryCard {
    val card = checkNotNull(theory.findCard(id)) { "нет карточки $id" }.second
    return card.copy(experiments = emptyList(), code = card.code.takeUnless { withoutCode })
}

private fun Experiment.withDescription(text: String?): Experiment =
    if (text == null) this else Experiment(id, title, text, steps, timeline, logThreads)
