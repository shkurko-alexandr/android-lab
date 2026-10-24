package shkurko.lab.coroutines.core.lesson

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import shkurko.lab.coroutines.core.trace.Tracer

/**
 * Урок = набор сценариев. Каждый сценарий — кнопка на экране урока.
 *
 * [scenarios] вызывается один раз при открытии экрана, поэтому локальные переменные
 * внутри него живут, пока открыт экран (удобно, чтобы хранить, например, Job между нажатиями).
 */
abstract class Lesson(
    val number: Int,
    val title: String,
    /** Одна-две фразы: о чём урок. */
    val summary: String,
    /** Где лежит код и README — чтобы было понятно, что открыть в IDE. */
    val sourcePath: String,
    /** true — таймлайн по умолчанию красит отрезки по потокам (удобно в уроке про диспетчеры). */
    val colorByThread: Boolean = false,
) {
    abstract fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario>

    /** Сколько опытов в теме — для списка тем; сами опыты с их корутинами создаёт только экран темы. */
    val experimentCount: Int by lazy { scenarios(CoroutineScope(Job()), Tracer()).size }

    /** Исходник опытов в assets (`l02_builders/BuildersLesson` → `…/l02_builders/BuildersExperiments.kt`) — для вкладки «Код». */
    val experimentsAsset: String
        get() = javaClass.name.replace('.', '/').removeSuffix("Lesson") + "Experiments.kt"
}

class Scenario(
    val title: String,
    /** Что произойдёт и на что смотреть. */
    val description: String,
    /** false — не очищать таймлайн перед запуском (например, для кнопки «resume»). */
    val clearTrace: Boolean = true,
    val action: () -> Unit,
)
