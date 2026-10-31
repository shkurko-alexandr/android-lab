package shkurko.lab.coroutines.core.engine.progress

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие опыты прошли: опыт пройден, когда сделаны все его шаги. Ключ пройденного — «тема/id опыта» ([key]),
 * сделанного шага — «тема/id#номер» ([stepKey]).
 * Один экземпляр на приложение; все вызовы — с главного потока. Хранилище передаётся функциями,
 * чтобы в тестах обойтись без SharedPreferences.
 */
class ExperimentProgress(private val load: () -> Set<String>, private val save: (Set<String>) -> Unit) {
    constructor(context: Context) : this(context.getSharedPreferences("experiments_progress", 0))

    private constructor(prefs: SharedPreferences) : this(
        load = { prefs.getStringSet(KEY, null).orEmpty() },
        save = { prefs.edit().putStringSet(KEY, it).apply() },
    )

    private val _ran = MutableStateFlow(load())
    val ran: StateFlow<Set<String>> = _ran.asStateFlow()

    /** Сделан шаг [step] из [steps]; сделаны все — опыт пройден. */
    fun markRan(topic: Int, experiment: String, step: Int = 0, steps: Int = 1) {
        val before = _ran.value
        _ran.update { ids ->
            val withStep = ids + stepKey(topic, experiment, step)
            val allDone = (0 until steps).all { stepKey(topic, experiment, it) in withStep }
            if (allDone) withStep + key(topic, experiment) else withStep
        }
        if (_ran.value != before) save(_ran.value)
    }

    fun reset(topic: Int) {
        _ran.update { ids -> ids.filterNot { it.startsWith("$topic/") }.toSet() }
        save(_ran.value)
    }

    fun resetAll() {
        _ran.value = emptySet()
        save(_ran.value)
    }

    companion object {
        private const val KEY = "ran"

        fun key(topic: Int, experiment: String) = "$topic/$experiment"

        fun stepKey(topic: Int, experiment: String, step: Int) = "${key(topic, experiment)}#$step"
    }
}
