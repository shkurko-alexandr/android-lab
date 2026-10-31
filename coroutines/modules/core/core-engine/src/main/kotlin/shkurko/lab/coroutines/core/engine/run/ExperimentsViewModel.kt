package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import androidx.lifecycle.ViewModel
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic

/**
 * Окружения открытых тем — во ViewModel Activity: поворот пересоздаёт экран, а опыты, их корутины и таймлайн живут
 * дальше. Тему закрывают ([release]) — её корутины отменяются.
 */
class ExperimentsViewModel : ViewModel() {
    private val runners = mutableMapOf<Int, ExperimentRunner>()

    fun runner(topic: ExperimentTopic, context: Context): ExperimentRunner =
        runners.getOrPut(topic.number) { ExperimentRunner(topic, context.applicationContext) }

    fun release(topic: ExperimentTopic) {
        runners.remove(topic.number)?.close()
    }

    override fun onCleared() {
        runners.values.forEach { it.close() }
        runners.clear()
    }
}
