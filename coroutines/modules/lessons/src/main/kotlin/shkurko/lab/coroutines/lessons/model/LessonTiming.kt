package shkurko.lab.coroutines.lessons.model

import java.io.File

/**
 * Посещение шага урока [lesson] (код урока): [millis] — сколько шаг [step] (`id` — [stepId]) был на экране, начиная с [start].
 * [session] — заход в урок (время открытия экрана): шаги одного прохождения складываются в время урока.
 * [steps] — сколько шагов в уроке: по нему видно, пройден ли урок целиком.
 */
data class StepVisit(
    val session: Long,
    val lesson: String,
    val steps: Int,
    val step: Int,
    val stepId: String,
    val start: Long,
    val millis: Long,
)

/**
 * Время на шагах урока: от входа на страницу до ухода с неё. Пока приложение в фоне, время не идёт: уход в фон
 * закрывает посещение, возврат открывает новое. Стартовый экран — не шаг, его время не пишем.
 * Готовое посещение уходит в [record]; [clock] — миллисекунды (в тестах — свои).
 */
class LessonTimer(
    private val session: Long,
    private val lesson: String,
    private val stepIds: List<String>,
    private val clock: () -> Long,
    private val record: (StepVisit) -> Unit,
) {
    private var step: Int? = null
    private var since = 0L
    private var foreground = true

    /** Открыт шаг [step] (с нуля); null — стартовый экран. */
    fun onPage(step: Int?) {
        close()
        this.step = step
        since = clock()
    }

    fun onBackground() {
        close()
        foreground = false
    }

    fun onForeground() {
        foreground = true
        since = clock()
    }

    /** Ушли с экрана урока (назад, поворот): последнее посещение — тоже в счёт. */
    fun onClose() {
        close()
        step = null
    }

    private fun close() {
        val current = step ?: return
        if (!foreground) return
        record(StepVisit(session, lesson, stepIds.size, current, stepIds[current], since, clock() - since))
    }
}

/**
 * Время уроков на телефоне — строки CSV в `files/lesson_times.csv`; снимает `tools/lesson_times.py` через `run-as`.
 * [version] — версия приложения: состав уроков меняется, и время сравнивают по версиям.
 */
class LessonTimeLog(private val file: File, private val version: String) {
    fun append(visit: StepVisit) {
        if (!file.exists()) file.writeText(HEADER + "\n")
        with(visit) { file.appendText("$session,$lesson,$steps,$step,$stepId,$start,$millis,$version\n") }
    }

    companion object {
        const val FILE = "lesson_times.csv"
        const val HEADER = "session,lesson,steps,step,stepId,start,millis,version"
    }
}
