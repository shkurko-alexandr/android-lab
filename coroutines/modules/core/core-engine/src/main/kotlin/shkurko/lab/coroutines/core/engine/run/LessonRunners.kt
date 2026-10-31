package shkurko.lab.coroutines.core.engine.run

import android.content.Context
import androidx.lifecycle.ViewModel
import shkurko.lab.coroutines.core.engine.model.Lesson

/**
 * Окружения открытых тем — во ViewModel Activity: поворот пересоздаёт экран, а опыты, их корутины и таймлайн живут
 * дальше. Тему закрывают ([release]) — её корутины отменяются.
 */
class LessonRunners : ViewModel() {
    private val runners = mutableMapOf<Int, LessonRunner>()

    fun runner(lesson: Lesson, context: Context): LessonRunner =
        runners.getOrPut(lesson.number) { LessonRunner(lesson, context.applicationContext) }

    fun release(lesson: Lesson) {
        runners.remove(lesson.number)?.close()
    }

    override fun onCleared() {
        runners.values.forEach { it.close() }
        runners.clear()
    }
}
