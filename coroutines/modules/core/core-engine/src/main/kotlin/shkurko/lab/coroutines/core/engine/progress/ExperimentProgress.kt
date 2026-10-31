package shkurko.lab.coroutines.core.engine.progress

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие опыты прошли: опыт пройден, когда сделаны все его действия. Ключ пройденного — «тема/id опыта» ([key]),
 * сделанного действия — «тема/id#номер» ([actionKey]).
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

    /** Сделано действие [action] из [actions]; сделаны все — опыт пройден. */
    fun markRan(lesson: Int, experiment: String, action: Int = 0, actions: Int = 1) {
        val before = _ran.value
        _ran.update { ids ->
            val withAction = ids + actionKey(lesson, experiment, action)
            val allDone = (0 until actions).all { actionKey(lesson, experiment, it) in withAction }
            if (allDone) withAction + key(lesson, experiment) else withAction
        }
        if (_ran.value != before) save(_ran.value)
    }

    fun reset(lesson: Int) {
        _ran.update { ids -> ids.filterNot { it.startsWith("$lesson/") }.toSet() }
        save(_ran.value)
    }

    fun resetAll() {
        _ran.value = emptySet()
        save(_ran.value)
    }

    companion object {
        private const val KEY = "ran"

        fun key(lesson: Int, experiment: String) = "$lesson/$experiment"

        fun actionKey(lesson: Int, experiment: String, action: Int) = "${key(lesson, experiment)}#$action"
    }
}
