package shkurko.lab.coroutines.app.lessons

import shkurko.lab.coroutines.app.lessons.LessonStep.Card
import shkurko.lab.coroutines.app.lessons.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.experimentTopics

/** Готовые уроки — в порядке изучения; состав и порядок ленты — docs/LESSONS_PLAN.md. */
val lessons: List<Lesson> by lazy { listOf(suspendLesson, buildersLesson, contextLesson) }

private fun source(number: Int) = experimentTopics.first { it.number == number }

/*
 * Зачем корутины → что это → suspend → как приостановка устроена → мост из колбэка → почему дёшево.
 * Карточки без кода — там, где опыт следом показывает то же самое.
 */
private val suspendLesson = Lesson(
    source(1),
    title = "suspend и Continuation",
    summary = "Что такое корутина и suspend-функция, как корутина ждёт, не занимая поток, и почему это дёшево.",
    steps = listOf(
        Card("why-coroutines"),
        Card("coroutine", withoutCode = true),
        Experiment("delay-not-blocking"),
        Experiment("thread-sleep-blocks"),
        Experiment("sleep-freezes-main"),
        Card("suspend-function", withoutCode = true),
        Experiment("suspend-not-background"),
        Card("suspension-point"),
        Card("continuation-state-machine"),
        Experiment("doorbell"),
        Card("callback-to-suspend", withoutCode = true),
        Experiment("callback-to-suspend"),
        Experiment("cancel-suspend"),
        Card("why-coroutine-is-cheap", withoutCode = true),
        Experiment("threads-1000"),
        Card("suspend-is-contagious"),
        Card("coroutine-suspended"),
    ),
)

/*
 * Зачем async → launch и Job → по очереди и параллельно → scope → когда стартовать.
 */
private val buildersLesson = Lesson(
    source(2),
    title = "Coroutine builders",
    summary = "Чем запустить корутину: launch и async, Job, coroutineScope и параметр start.",
    steps = listOf(
        Card("io-bound-work", withoutCode = true),
        Card("launch-vs-async", withoutCode = true),
        Experiment(
            "launch-job",
            description = "Родитель запускает двух детей и ждёт их через join(): его дорожка кончается последней.",
        ),
        Card("job", withoutCode = true),
        Experiment("sequential"),
        Card("coroutinescope"),
        Experiment("coroutine-scope-waits"),
        Card("coroutinestart", withoutCode = true),
        Experiment(
            "lazy-async",
            description = "Смотри: запрос начинается через 1 с — когда вызвали await(), а не при создании async.",
        ),
        Experiment("start-undispatched"),
        Card("suspend-without-leftovers"),
        Card("explicit-parallelism"),
    ),
)

/*
 * Контекст по ключам → наследование и свои элементы → имя для логов → контекст и смена потоков.
 */
private val contextLesson = Lesson(
    source(3),
    title = "CoroutineContext",
    summary = "Из чего состоит контекст корутины, как он наследуется и почему ThreadLocal теряется.",
    steps = listOf(
        Card("coroutinecontext", withoutCode = true),
        Experiment(
            "context-elements",
            description = "Достаём элементы по ключу: Job, имя, обработчик ошибок (его добавил scope экрана), " +
                "диспетчер — ключ ContinuationInterceptor. + заменяет имя A → B, minusKey убирает элемент.",
        ),
        Experiment("inheritance"),
        Experiment("custom-element"),
        Experiment("with-context-temporary"),
        Card("coroutinename"),
        Card("invisible-thread-switches", withoutCode = true),
        Experiment("thread-local"),
        Experiment("thread-local-element"),
        Card("threadlocal-and-ascontextelement"),
        Card("debug-mode"),
    ),
)
