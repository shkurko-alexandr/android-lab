package shkurko.lab.coroutines.core.engine.model

import android.content.Context
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import shkurko.lab.coroutines.core.engine.trace.Tracer

/**
 * Тема опытов (в коде — урок) = набор сценариев; в приложении сценарий называется опытом и занимает страницу.
 *
 * [scenarios] вызывается один раз при открытии экрана, поэтому локальные переменные
 * внутри него живут, пока открыт экран (удобно, чтобы хранить, например, Job между нажатиями).
 */
abstract class Lesson(
    val number: Int,
    val title: String,
    /** Одна-две фразы: о чём урок. */
    val summary: String,
) {
    /** Опытам нужен телефон (WorkManager): JVM-тесты прогона опытов их пропускают, проверка — на эмуляторе. */
    open val needsDevice: Boolean = false

    open fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = emptyList()

    /** Опыты, которым нужен экран или Context (уроки 17, 19), переопределяют этот вариант. */
    open fun scenarios(env: LessonEnv): List<Scenario> = scenarios(env.scope, env.tracer)

    /** id опытов темы — для списка тем и прогресса; сами опыты с их корутинами создаёт только экран темы. */
    val experimentIds: List<String> by lazy { scenarios(LessonEnv(CoroutineScope(Job()), Tracer())).map { it.id } }

    /** Исходник опытов в assets (`l02_builders/BuildersLesson` → `…/l02_builders/BuildersExperiments.kt`) — для вкладки «Код». */
    val experimentsAsset: String
        get() = javaClass.name.replace('.', '/').removeSuffix("Lesson") + "Experiments.kt"

    /** Исходник изучаемой логики (`…/l02_builders/Builders.kt`): функции оттуда, которые вызывает опыт, — тоже на вкладке «Код». */
    val studiedAsset: String
        get() = javaClass.name.replace('.', '/').removeSuffix("Lesson") + ".kt"
}

/**
 * Что получают опыты темы: [scope] живёт, пока открыта тема (как viewModelScope — переживает поворот), [tracer],
 * [screen] — экран, который пересоздаётся при повороте, и [appContext] — для WorkManager.
 */
class LessonEnv(
    val scope: CoroutineScope,
    val tracer: Tracer,
    val screen: Screen = Screen(),
    val appContext: Context? = null,
)

/**
 * Опыт — страница темы. Действия выполняются по очереди одной кнопкой: «Ждать звонка», потом «Позвонить».
 * Первое действие очищает таймлайн, следующие дописывают в него.
 */
class Scenario(
    /** Код опыта для прогресса и отзывов (`doorbell`): не меняется при правке заголовка и порядка опытов. */
    val id: String,
    /** Влезает в шапку экрана — не длиннее [TITLE_MAX] символов. */
    val title: String,
    /** Что произойдёт и на что смотреть — на вкладке «Код» над кодом; не длиннее [DESCRIPTION_MAX], чтобы код был виден. */
    val description: String,
    val actions: List<ExperimentAction>,
    /** Как опыт рисует таймлайн; null — показывать нечего, кроме лога (без корутин или без смены потоков): вкладки нет. */
    val timeline: Timeline? = Timeline(),
    /**
     * Поток в строках лога — только в опытах про потоки. В остальных корутина на main лишь ждёт, и «[main]»
     * в каждой строке читалось бы как работа на main.
     */
    val logThreads: Boolean = false,
) {
    constructor(
        id: String,
        title: String,
        description: String,
        timeline: Timeline? = Timeline(),
        logThreads: Boolean = false,
        action: () -> Unit,
    ) : this(id, title, description, listOf(ExperimentAction("Запустить", run = action)), timeline, logThreads)

    companion object {
        const val TITLE_MAX = 20
        const val DESCRIPTION_MAX = 300

        /** Пара «плохо → хорошо» или «запустить → вмешаться»; третий шаг — уже отдельный опыт. */
        const val ACTIONS_MAX = 2
    }
}

/** Таймлайн опыта — правила в docs/specs/experiments.md (правила 6, 8, 14). */
class Timeline(
    /** Как действия опыта делят таймлайн; у опыта с одним действием не важно. */
    val mode: TimelineMode = TimelineMode.SEPARATE,
    /**
     * Окно с первого кадра: опыт знает, сколько идёт, и шкала не растёт на глазах. Это только начало —
     * затянется опыт, окно растёт дальше, как обычно.
     */
    val startWindow: Duration = 2.seconds,
    /** Пульс main над таймлайном — только в опытах про занятость потоков: виден фриз main или его отсутствие. */
    val mainPulse: Boolean = false,
    /** Какие дорожки рисовать: корутины (по умолчанию), потоки или потоки сверху и корутины снизу. */
    val lanes: TimelineLanes = TimelineLanes.COROUTINES,
    /** Писать в лог, чем кончилась каждая корутина, — где важны порядок и время отмены или падения. */
    val logEnds: Boolean = false,
)

/** Дорожки таймлайна — `docs/specs/experiments.md`, правило 14. */
enum class TimelineLanes {
    /** Дорожка — корутина: как она живёт, приостанавливается, кончается. */
    COROUTINES,

    /** Дорожка — поток: кто и когда его занимал. Для опытов про число потоков. */
    THREADS,

    /** Потоки сверху, корутины снизу на общей оси: куда корутина уходит и где спит. */
    BOTH,
}

/** Как действия опыта делят таймлайн — правила в docs/specs/experiments.md. Первое действие всегда начинает его заново. */
enum class TimelineMode {
    /** Действия можно было бы сделать отдельными опытами: каждое начинает таймлайн заново. */
    SEPARATE,

    /** Смысл — в разнице длительности: следующий запуск тоже от нуля, под прошлым. */
    COMPARE,

    /** Момент действия выбирает пользователь: одна ось реального времени. */
    CHRONOLOGY,
}

/**
 * Действие опыта — шаг кнопки. [label] влезает в кнопку одной строкой — не длиннее [LABEL_MAX] символов;
 * [cancels] — шаг отменяет запущенное: кнопка красная.
 */
class ExperimentAction(val label: String, val cancels: Boolean = false, val run: () -> Unit) {
    companion object {
        const val LABEL_MAX = 20
    }
}
