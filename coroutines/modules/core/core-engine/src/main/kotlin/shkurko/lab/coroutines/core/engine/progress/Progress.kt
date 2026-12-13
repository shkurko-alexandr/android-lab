package shkurko.lab.coroutines.core.engine.progress

/** Опыт [id] темы [topic] — ключ прогресса. */
data class ExperimentKey(val topic: Int, val id: String)

/** Вместо кода шага в [Progress.last]: остановился на стартовом экране. */
const val INTRO_STEP: String = "intro"

/**
 * Что сделано: [ran] — пройденные опыты (сделаны все шаги), [steps] — сделанные шаги каждого опыта.
 * [last] — шаг, который открывали последним, или стартовый экран ([INTRO_STEP]): отсюда ведёт «Продолжить» на главном.
 * Неизменяемый снимок: [ExperimentProgress] выдаёт новый на каждый шаг, экран читает его целиком.
 */
data class Progress(
    val ran: Set<ExperimentKey> = emptySet(),
    val steps: Map<ExperimentKey, Set<Int>> = emptyMap(),
    val last: ExperimentKey? = null,
) {
    val isEmpty: Boolean get() = ran.isEmpty() && steps.isEmpty()

    fun isRan(key: ExperimentKey): Boolean = key in ran

    /** Часть шагов сделана, но не все — на полосе шагов наполовину зелёный. */
    fun isStarted(key: ExperimentKey): Boolean = key !in ran && !steps[key].isNullOrEmpty()

    /** Сделан шаг [step] из [total]; сделаны все — опыт пройден. */
    fun withStep(key: ExperimentKey, step: Int, total: Int): Progress {
        val done = steps[key].orEmpty() + step
        val allDone = (0 until total).all { it in done }
        return copy(ran = if (allDone) ran + key else ran, steps = steps + (key to done))
    }

    fun withoutTopics(topics: Set<Int>): Progress = Progress(
        ran.filterTo(mutableSetOf()) { it.topic !in topics },
        steps.filterKeys { it.topic !in topics },
        last?.takeIf { it.topic !in topics },
    )
}
