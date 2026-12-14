package shkurko.lab.coroutines.core.engine.model

/** Подпись перед [LessonTopic.goal]. */
const val GOAL_LABEL = "После урока сможешь"

/** Опыт урока: [id] в теме [topic]; [description] — своё для урока, `null` — как в теме. */
class LessonExperiment(val topic: ExperimentTopic, val id: String, val description: String? = null)

/**
 * Урок, каким его показывает движок: номер, вопрос, цель и опыты разных тем в порядке ленты. Карточки урока рисует
 * приложение ([shkurko.lab.coroutines.core.engine.ui.LessonFeed]).
 *
 * @param goal что ученик сможет после урока: на стартовом экране отдельным абзацем, а не хвостом [question].
 */
class LessonTopic(
    val number: Int,
    val title: String,
    val question: String,
    val goal: String,
    private val experiments: List<LessonExperiment>,
) {
    /** О чём урок одним текстом — для карточки в списке уроков. */
    val summary: String get() = "$question\n$GOAL_LABEL: $goal"

    val experimentIds: List<String> get() = experiments.map { it.id }

    /** Заголовки опытов в том же порядке — для справочника. */
    val experimentTitles: List<String> get() = experiments.map { it.topic.experimentTitles.getValue(it.id) }

    /** Опыты одной темы создаются вместе: у них общие локальные переменные. */
    fun experiments(env: ExperimentEnv): List<Experiment> {
        val byTopic = experiments.map { it.topic }.distinct()
            .associateWith { topic -> topic.experiments(env).associateBy { it.id } }
        return experiments.map { shown ->
            val experiment = byTopic.getValue(shown.topic).getValue(shown.id)
            shown.description?.let { experiment.copy(description = it) } ?: experiment
        }
    }

    fun codeAsset(experiment: Experiment): String =
        experiments.first { it.id == experiment.id }.topic.codeAsset(experiment.id)
}
