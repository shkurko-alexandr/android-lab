package shkurko.lab.coroutines.core.lesson

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие опыты запускали: опыт пройден, если его запустили хотя бы раз. Ключ — «тема/id опыта» ([key]).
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

    fun markRan(lesson: Int, experiment: String) {
        val key = key(lesson, experiment)
        if (key in _ran.value) return
        _ran.update { it + key }
        save(_ran.value)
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
    }
}
