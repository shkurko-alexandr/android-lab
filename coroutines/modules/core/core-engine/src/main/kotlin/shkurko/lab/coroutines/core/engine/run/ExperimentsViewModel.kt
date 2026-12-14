package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import androidx.lifecycle.ViewModel
import shkurko.lab.coroutines.core.engine.model.LessonTopic

/**
 * Окружения открытых тем — во ViewModel Activity: поворот пересоздаёт экран, а опыты, их корутины и таймлайн живут
 * дальше. Тему закрывают ([release]) — её корутины отменяются.
 */
internal class ExperimentsViewModel : ViewModel() {
    private val runners = mutableMapOf<LessonTopic, ExperimentRunner>()

    fun runner(topic: LessonTopic, context: Context): ExperimentRunner =
        runners.getOrPut(topic) { ExperimentRunner(topic, context.applicationContext) }

    fun release(topic: LessonTopic) {
        runners.remove(topic)?.close()
    }

    override fun onCleared() {
        runners.values.forEach { it.close() }
        runners.clear()
    }
}
