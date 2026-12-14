package shkurko.lab.coroutines.core.engine.progress

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import shkurko.lab.coroutines.core.engine.model.StepKind

/**
 * Какие опыты прошли — [Progress] всех тем, сохраняется на телефоне. Один экземпляр на приложение, вызовы — с главного
 * потока. Хранилище передаётся функциями, чтобы в тестах обойтись без SharedPreferences.
 */
class ExperimentProgress(load: () -> Set<String>, private val save: (Set<String>) -> Unit) {
    val progress: StateFlow<Progress>
        field = MutableStateFlow(decode(load()))

    /** Сделан шаг [step] из [steps] опыта [key]. */
    fun markRan(key: ExperimentKey, step: Int = 0, steps: Int = 1): Unit = change { it.withStep(key, step, steps) }

    /**
     * Открыли шаг [stepId] темы [topic] — место для «Продолжить»; null — её стартовый экран. Шаг вида [kind], который
     * проходят чтением ([StepKind.doneOnOpen]), заодно пройден.
     */
    fun markOpened(topic: Int, stepId: String?, kind: StepKind?) {
        val key = ExperimentKey(topic, stepId ?: INTRO_STEP)
        change { it.copy(last = key) }
        if (kind?.doneOnOpen == true) markRan(key)
    }

    /** Сброс со списка: урок, где остановился, тоже забыт. */
    fun reset(topics: Set<Int>): Unit = change { it.withoutTopics(topics) }

    /** Сброс со стартового экрана темы [topic]: человек на нём и остался — это и есть место для «Продолжить». */
    fun restart(topic: Int): Unit = change {
        it.withoutTopics(setOf(topic)).copy(last = ExperimentKey(topic, INTRO_STEP))
    }

    fun resetAll(): Unit = change { Progress() }

    private fun change(transform: (Progress) -> Progress) {
        val before = progress.value
        progress.update(transform)
        if (progress.value != before) save(encode(progress.value))
    }

    companion object {
        private const val PREFS = "experiments_progress"
        private const val KEY = "ran"
        private const val LAST = "last:"

        /** [name] — файл на телефоне: у уроков свой, чтобы не смешивать их прогресс с «Опытами». */
        fun of(context: Context, name: String = PREFS): ExperimentProgress {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            return ExperimentProgress(
                load = { prefs.getStringSet(KEY, null).orEmpty() },
                save = { prefs.edit { putStringSet(KEY, it) } },
            )
        }

        // На телефоне — строки «тема/id» (пройден), «тема/id#шаг» (сделан шаг) и «last:тема/id» (открыт последним)
        private fun encode(progress: Progress): Set<String> =
            progress.ran.mapTo(mutableSetOf()) { it.text() } +
                progress.steps.flatMap { (key, steps) -> steps.map { "${key.text()}#$it" } } +
                listOfNotNull(progress.last).map { LAST + it.text() }

        private fun ExperimentKey.text() = "$topic/$id"

        private fun key(text: String): ExperimentKey? =
            text.substringBefore('/').toIntOrNull()?.let { topic -> ExperimentKey(topic, text.substringAfter('/')) }

        private fun decode(lines: Set<String>): Progress {
            val ran = mutableSetOf<ExperimentKey>()
            val steps = mutableMapOf<ExperimentKey, Set<Int>>()
            val (last, done) = lines.partition { it.startsWith(LAST) }
            for (line in done) {
                val key = key(line.substringBefore('#')) ?: continue
                val step = line.substringAfter('#', missingDelimiterValue = "").toIntOrNull()
                if (step == null) ran += key else steps[key] = steps[key].orEmpty() + step
            }
            return Progress(ran, steps, last.firstOrNull()?.let { key(it.removePrefix(LAST)) })
        }
    }
}
