package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import androidx.lifecycle.ViewModel
import shkurko.lab.coroutines.core.engine.model.LessonTopic

/**
 * Окружение темы на время жизни её экрана в стеке: поворот пересоздаёт экран, а опыты, их корутины и таймлайн живут
 * дальше. Экран сняли со стека — Navigation 3 очищает его ViewModel, и корутины темы отменяются.
 */
internal class ExperimentsViewModel(topic: LessonTopic, appContext: Context) : ViewModel() {
    val runner = ExperimentRunner(topic, appContext)

    override fun onCleared() = runner.close()
}
