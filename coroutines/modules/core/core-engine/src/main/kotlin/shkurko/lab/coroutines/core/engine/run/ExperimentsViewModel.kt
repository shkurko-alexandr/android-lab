package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import androidx.lifecycle.ViewModel
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic

/**
 * Окружения открытых тем — во ViewModel Activity: поворот пересоздаёт экран, а опыты, их корутины и таймлайн живут
 * дальше. Тему закрывают ([release]) — её корутины отменяются.
 */
internal class ExperimentsViewModel : ViewModel() {
    // по самой теме, а не по номеру: у урока N свой набор опытов, а номер — как у темы опытов N
    private val runners = mutableMapOf<ExperimentTopic, ExperimentRunner>()

    fun runner(topic: ExperimentTopic, context: Context): ExperimentRunner =
        runners.getOrPut(topic) { ExperimentRunner(topic, context.applicationContext) }

    fun release(topic: ExperimentTopic) {
        runners.remove(topic)?.close()
    }

    override fun onCleared() {
        runners.values.forEach { it.close() }
        runners.clear()
    }
}
