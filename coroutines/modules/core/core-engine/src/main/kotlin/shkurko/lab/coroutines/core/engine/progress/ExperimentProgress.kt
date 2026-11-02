package shkurko.lab.coroutines.core.engine.progress

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие опыты прошли — [Progress] всех тем, сохраняется на телефоне. Один экземпляр на приложение, вызовы — с главного
 * потока. Хранилище передаётся функциями, чтобы в тестах обойтись без SharedPreferences.
 */
class ExperimentProgress(load: () -> Set<String>, private val save: (Set<String>) -> Unit) {
    private val _progress = MutableStateFlow(decode(load()))
    val progress: StateFlow<Progress> = _progress.asStateFlow()

    /** Сделан шаг [step] из [steps] опыта [key]. */
    fun markRan(key: ExperimentKey, step: Int = 0, steps: Int = 1): Unit = change { it.withStep(key, step, steps) }

    fun reset(topic: Int): Unit = change { it.withoutTopic(topic) }

    fun resetAll(): Unit = change { Progress() }

    private fun change(transform: (Progress) -> Progress) {
        val before = _progress.value
        _progress.update(transform)
        if (_progress.value != before) save(encode(_progress.value))
    }

    companion object {
        private const val PREFS = "experiments_progress"
        private const val KEY = "ran"

        /** [name] — файл на телефоне: у уроков свой, чтобы не смешивать их прогресс с «Опытами». */
        fun of(context: Context, name: String = PREFS): ExperimentProgress {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            return ExperimentProgress(
                load = { prefs.getStringSet(KEY, null).orEmpty() },
                save = { prefs.edit { putStringSet(KEY, it) } },
            )
        }

        // На телефоне — строки «тема/id» (пройден) и «тема/id#шаг» (сделан шаг): так хранили всегда
        private fun encode(progress: Progress): Set<String> =
            progress.ran.mapTo(mutableSetOf()) { it.text() } +
                progress.steps.flatMap { (key, steps) -> steps.map { "${key.text()}#$it" } }

        private fun ExperimentKey.text() = "$topic/$id"

        private fun decode(lines: Set<String>): Progress {
            val ran = mutableSetOf<ExperimentKey>()
            val steps = mutableMapOf<ExperimentKey, Set<Int>>()
            for (line in lines) {
                val key = line.substringBefore('#').let { text ->
                    val topic = text.substringBefore('/').toIntOrNull() ?: continue
                    ExperimentKey(topic, text.substringAfter('/'))
                }
                val step = line.substringAfter('#', missingDelimiterValue = "").toIntOrNull()
                if (step == null) ran += key else steps[key] = steps[key].orEmpty() + step
            }
            return Progress(ran, steps)
        }
    }
}
