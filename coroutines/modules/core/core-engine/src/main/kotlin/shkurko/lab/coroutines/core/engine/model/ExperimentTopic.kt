package shkurko.lab.coroutines.core.engine.model

import android.content.Context
import kotlin.coroutines.CoroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import shkurko.lab.coroutines.core.engine.trace.Tracer
import shkurko.lab.coroutines.core.engine.trace.name

/** Подпись перед [ExperimentTopic.goal]. */
const val GOAL_LABEL = "После урока сможешь"

/**
 * Тема опытов = набор опытов, по опыту на страницу; номер — номер урока (папки `lNN_*`), чьи это опыты.
 * Опыты создаёт [create] в окружении темы ([ExperimentEnv]: scope, tracer, экран) — один раз при открытии экрана,
 * поэтому её локальные переменные живут, пока открыт экран (удобно хранить, например, Job между нажатиями).
 *
 * @param summary одна-две фразы: о чём тема (у урока — его вопрос).
 * @param goal у урока — что ученик сможет после него: на стартовом экране отдельным абзацем, а не хвостом [summary].
 * @param needsDevice опытам нужен телефон (WorkManager): JVM-тесты прогона опытов их пропускают.
 * @param codeTopic номер темы, из чьих исходников вырезан код опыта (по `id`): у темы опытов — она сама,
 *   у урока, собранного из опытов разных тем, — тема, откуда опыт.
 */
class ExperimentTopic(
    val number: Int,
    val title: String,
    val summary: String,
    val goal: String? = null,
    val needsDevice: Boolean = false,
    val codeTopic: (experimentId: String) -> Int = { number },
    private val create: ExperimentEnv.() -> List<Experiment>,
) {
    fun experiments(env: ExperimentEnv): List<Experiment> = env.create()

    /** О чём тема одним текстом — для карточки в списке тем. */
    val fullSummary: String get() = goal?.let { "$summary\n$GOAL_LABEL: $it" } ?: summary

    /** id опытов темы — для списка тем и прогресса; сами опыты с их корутинами создаёт только экран темы. */
    val experimentIds: List<String> by lazy { heads.map { it.first } }

    /** Заголовки опытов в том же порядке — для справочника. */
    val experimentTitles: List<String> by lazy { heads.map { it.second } }

    // опыты создаются на пустом scope и сразу забываются: нужны только id и заголовки
    private val heads: List<Pair<String, String>> by lazy {
        val scope = CoroutineScope(Job())
        experiments(ExperimentEnv(scope, Tracer())).map { it.id to it.title }.also { scope.cancel() }
    }
}

/** Где в assets код опыта [experiment] для вкладки «Код» — его кладёт туда `:code-extractor` при сборке. */
fun ExperimentTopic.codeAsset(experiment: Experiment): String = "code/${codeTopic(experiment.id)}/${experiment.id}.kt"

/**
 * Что получают опыты темы: [scope] живёт, пока открыта тема (переживает поворот), [tracer],
 * [screen] — экран, который пересоздаётся при повороте, и [appContext] — для WorkManager.
 */
class ExperimentEnv(
    val scope: CoroutineScope,
    val tracer: Tracer,
    val screen: Screen = Screen(),
    val appContext: Context? = null,
) {
    /** [scope] под именем из Android: поворот переживает, как scope ViewModel. */
    val viewModelScope: CoroutineScope get() = scope

    private var currentScreenScope: CoroutineScope? = null

    /**
     * Scope «экрана», который опыт отменяет целиком, не трогая сам опыт. Дочерний к [scope] — сброс опыта
     * останавливает и его; отменённый при следующем обращении заменяется новым — для следующего запуска.
     */
    val screenScope: CoroutineScope
        get() = currentScreenScope?.takeIf { it.isActive }
            ?: CoroutineScope(scope.coroutineContext + Job(scope.coroutineContext[Job])).also {
                currentScreenScope = it
            }

    /** [count] корутин «C-1», «C-2»… в [context] с одной и той же работой [work] — для стресс-тестов. */
    fun CoroutineScope.launchMany(count: Int, context: CoroutineContext, work: suspend () -> Unit): List<Job> =
        List(count) { i ->
            launch(context + name("C", i)) {
                tracer.watch()
                work()
            }
        }

    /** Когда все корутины закончат — строка [message] в лог: итог опыта. */
    fun List<Job>.logOnComplete(message: () -> String): Job = scope.launch {
        joinAll()
        tracer.logPlain(message())
    }

    /** Отменить корутину через [delay] — например, подписчика: горячий collect сам не кончается. */
    fun Job.cancelAfter(delay: Duration): Job = listOf(this).cancelAfter(delay)

    /** Запустить [block] в [context] и записать в лог, сколько он шёл на самом деле, — рядом с виртуальным временем. */
    fun CoroutineScope.launchTimed(context: CoroutineContext, block: () -> Unit): Job = launch(context) {
        val start = System.currentTimeMillis()
        block()
        tracer.logPlain("на самом деле: ${System.currentTimeMillis() - start}ms")
    }

    /**
     * Отменить все корутины через [delay]. В лог — кого отписали и почему: «collector-1: отписан (экран закрыли)».
     * Имя берётся из контекста: `launch` возвращает корутину, она же — свой [CoroutineScope].
     */
    fun List<Job>.cancelAfter(delay: Duration): Job = scope.launch {
        tracer.pause(delay.inWholeMilliseconds)
        forEach { job ->
            val name = (job as? CoroutineScope)?.coroutineContext?.get(CoroutineName)?.name
            tracer.logPlain(if (name != null) "$name: отписан (экран закрыли)" else "отписан (экран закрыли)")
            job.cancel()
        }
    }
}

/**
 * Опыт — страница темы. Шаги выполняются по очереди одной кнопкой: «Ждать звонка», потом «Позвонить».
 * Первый шаг очищает таймлайн, следующие дописывают в него.
 */
class Experiment(
    /** Код опыта для прогресса и отзывов (`doorbell`): не меняется при правке заголовка и порядка опытов. */
    val id: String,
    /** Влезает в шапку экрана — не длиннее [TITLE_MAX] символов. */
    val title: String,
    /** Что произойдёт и на что смотреть — на вкладке «Код» над кодом; не длиннее [DESCRIPTION_MAX], чтобы код был виден. */
    val description: String,
    val steps: List<ExperimentStep>,
    /** Как опыт рисует таймлайн; null — показывать нечего, кроме лога (без корутин или без смены потоков): вкладки нет. */
    val timeline: Timeline? = Timeline(),
    /**
     * Поток в строках лога — только в опытах про потоки. В остальных корутина на main лишь ждёт, и «[main]»
     * в каждой строке читалось бы как работа на main.
     */
    val logThreads: Boolean = false,
    /**
     * Опыт на обычных потоках, без корутин (уроки до корутин): scope их не видит, поэтому «идёт» — пока поток
     * занят в `threadBusy` или `threadComputes` ([shkurko.lab.coroutines.core.engine.trace.isThreadWorkBusy]).
     */
    val plainThreads: Boolean = false,
    /**
     * Пауза между строками лога, после которой строка отбита пустой строкой: тики раз в секунду читаются по одному,
     * а промежуток, когда ничего не шло, виден сразу. null — лог сплошной.
     */
    val logGap: Duration? = null,
    /**
     * Подпись над логом к колонке времени. Нужна, где в опыте двое часов: в тестах (`runTest`) время в строках —
     * виртуальное, а колонка — настоящее. null — подписи нет.
     */
    val logTimeLabel: String? = null,
) {
    /** Как шаги делят таймлайн; без таймлайна — как отдельные опыты. Умолчание — здесь, а не у каждого вызова. */
    val mode: TimelineMode get() = timeline?.mode ?: TimelineMode.SEPARATE

    constructor(
        id: String,
        title: String,
        description: String,
        timeline: Timeline? = Timeline(),
        logThreads: Boolean = false,
        plainThreads: Boolean = false,
        logGap: Duration? = null,
        logTimeLabel: String? = null,
        run: () -> Unit,
    ) : this(
        id,
        title,
        description,
        listOf(ExperimentStep("Запустить", run = run)),
        timeline,
        logThreads,
        plainThreads,
        logGap,
        logTimeLabel,
    )

    companion object {
        const val TITLE_MAX = 20
        const val DESCRIPTION_MAX = 300

        /** Пара «плохо → хорошо» или «запустить → вмешаться»; третий шаг — уже отдельный опыт. */
        const val STEPS_MAX = 2
    }
}

/** Таймлайн опыта — правила в docs/product/specs/experiments.md (правила 6, 8, 14). */
data class Timeline(
    /** Как шаги опыта делят таймлайн; у опыта с одним шагом не важно. */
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

/** Дорожки таймлайна — `docs/product/specs/experiments.md`, правило 14. */
enum class TimelineLanes {
    /** Дорожка — корутина: как она живёт, приостанавливается, кончается. */
    COROUTINES,

    /** Дорожка — поток: кто и когда его занимал. Для опытов про число потоков. */
    THREADS,

    /** Потоки сверху, корутины снизу на общей оси: куда корутина уходит и где спит. */
    BOTH,
}

/** Как шаги опыта делят таймлайн — правила в docs/product/specs/experiments.md. Первый шаг всегда начинает его заново. */
enum class TimelineMode {
    /** Шаги можно было бы сделать отдельными опытами: каждое начинает таймлайн заново. */
    SEPARATE,

    /** Смысл — в разнице длительности: следующий запуск тоже от нуля, под прошлым. */
    COMPARE,

    /** Момент шага выбирает пользователь: одна ось реального времени. */
    CHRONOLOGY,
}

/**
 * Шаг опыта — одно нажатие кнопки. [label] влезает в кнопку одной строкой — не длиннее [LABEL_MAX] символов;
 * [cancels] — шаг отменяет запущенное: кнопка красная.
 */
class ExperimentStep(val label: String, val cancels: Boolean = false, val run: () -> Unit) {
    companion object {
        const val LABEL_MAX = 20
    }
}
