package shkurko.lab.coroutines.core.engine.progress

/** Опыт [id] темы [topic] — ключ прогресса. */
data class ExperimentKey(val topic: Int, val id: String)

/**
 * Что сделано: [ran] — пройденные опыты (сделаны все шаги), [steps] — сделанные шаги каждого опыта.
 * Неизменяемый снимок: [ExperimentProgress] выдаёт новый на каждый шаг, экран читает его целиком.
 */
data class Progress(val ran: Set<ExperimentKey> = emptySet(), val steps: Map<ExperimentKey, Set<Int>> = emptyMap()) {
    val isEmpty: Boolean get() = ran.isEmpty() && steps.isEmpty()

    fun isRan(key: ExperimentKey): Boolean = key in ran

    /** Часть шагов сделана, но не все — на полосе шагов наполовину зелёный. */
    fun isStarted(key: ExperimentKey): Boolean = key !in ran && !steps[key].isNullOrEmpty()

    /** Сделан шаг [step] из [total]; сделаны все — опыт пройден. */
    fun withStep(key: ExperimentKey, step: Int, total: Int): Progress {
        val done = steps[key].orEmpty() + step
        val allDone = (0 until total).all { it in done }
        return Progress(if (allDone) ran + key else ran, steps + (key to done))
    }

    fun withoutTopic(topic: Int): Progress =
        Progress(ran.filterTo(mutableSetOf()) { it.topic != topic }, steps.filterKeys { it.topic != topic })
}
