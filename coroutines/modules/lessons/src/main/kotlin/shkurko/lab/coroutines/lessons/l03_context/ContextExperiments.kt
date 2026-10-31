package shkurko.lab.coroutines.lessons.l03_context

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 3: опыты для экрана. Что изучаем — в Context.kt.

object ContextExperiments : ExperimentTopic(
    number = 3,
    title = "CoroutineContext",
    summary = "Контекст — \"паспорт\" корутины: Job, Dispatcher, имя, обработчик ошибок и ваши элементы. " +
        "Как он складывается (+), наследуется и временно меняется.",
) {
    override fun experiments(scope: CoroutineScope, tracer: Tracer): List<Experiment> = with(tracer) {
        listOf(
            Experiment(
                id = "context-elements",
                title = "Контекст по ключам",
                description = "Контекст — набор элементов по ключам, как map: каждый достаём через " +
                    "context[Ключ] — Job (сама корутина), имя, обработчик ошибок (его добавил scope экрана), " +
                    "диспетчер. + заменяет элемент с тем же ключом: имя A → B; minusKey убирает элемент.",
                timeline = null,
            ) {
                scope.launch(CoroutineName("A")) {
                    watch()
                    val context = currentCoroutineContext()
                    val job = context[Job]
                    log("Job активен: ${job?.isActive}")
                    log("имя: ${context[CoroutineName]?.name}")
                    val handler =
                        context[CoroutineExceptionHandler]
                    log("обработчик ошибок: ${handler != null}")
                    val dispatcher =
                        context[CoroutineDispatcher]
                    log("диспетчер: $dispatcher")
                    val renamed = context + CoroutineName("B")
                    val newName = renamed[CoroutineName]?.name
                    log("после +: $newName")
                    val noName = context.minusKey(CoroutineName)
                    log("minusKey: ${noName[CoroutineName]}")
                }
            },

            Experiment(
                id = "inheritance",
                title = "Наследование",
                logThreads = true,
                description = "Ребёнок наследует контекст родителя — имя, диспетчер, — но получает СВОЙ Job: " +
                    "на таймлайне у каждого ребёнка своя дорожка под parent. Первый ребёнок без своего " +
                    "имени — его дорожка и строки лога тоже \"parent\". Второй задаёт имя child2, " +
                    "остальное — от родителя.",
            ) {
                val parentContext = CoroutineName("parent") +
                    Dispatchers.Default
                scope.launch(parentContext) {
                    watch()
                    val parentJob = coroutineContext.job
                    launch {
                        watch()
                        val ctx = currentCoroutineContext()
                        val name = ctx[CoroutineName]?.name
                        log("child1: имя $name — от родителя")
                        val ownJob = ctx.job !== parentJob
                        log("child1: свой Job? $ownJob")
                        pause(500)
                    }
                    launch(CoroutineName("child2")) {
                        watch()
                        log("child2: имя своё, поток — его")
                        pause(700)
                    }
                }
            },

            Experiment(
                id = "custom-element",
                title = "Свой элемент",
                description = "RequestId — наш элемент контекста: класс и его ключ Key (ниже). Положили в " +
                    "launch — его видят все потомки, даже внук, без параметров. withContext подменяет его на " +
                    "время блока. Значение — неизменяемое: один элемент общий у всех потомков, правка в " +
                    "одном задела бы всех.",
                timeline = null,
            ) {
                val context = CoroutineName("request") +
                    RequestId("r-42")
                scope.launch(context) {
                    watch()
                    log("${currentRequestId()}")
                    launch(CoroutineName("child")) {
                        watch()
                        launch(CoroutineName("grandchild")) {
                            watch()
                            log("внук: ${currentRequestId()}")
                        }
                    }.join()
                    withContext(RequestId("r-43")) {
                        log("в блоке: ${currentRequestId()}")
                    }
                    log("после: ${currentRequestId()}")
                }
            },

            Experiment(
                id = "with-context-temporary",
                title = "Контекст на время",
                logThreads = true,
                description = "Внутри withContext — другое имя и другой поток (IO). Thread.sleep изображает " +
                    "блокирующее чтение БД — для такого IO и нужен. После блока имя и поток — снова как были.",
                timeline = Timeline(lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("root")) {
                    watch()
                    log("до: ${currentName()}")
                    withContext(
                        Dispatchers.IO + CoroutineName("db"),
                    ) {
                        log("внутри: ${currentName()}")
                        blockThread(600, "чтение БД")
                    }
                    log("после: ${currentName()}")
                }
                // под вопросом: похож на 1.4 «suspend — не фон»
            },

            Experiment(
                id = "thread-local",
                title = "ThreadLocal теряется",
                logThreads = true,
                description = "ThreadLocal привязан к потоку. Ставим значение на main, корутина уходит на " +
                    "Default — там значения нет (null). Так теряются MDC в логах и «текущий пользователь» " +
                    "в старых библиотеках. Как это починить — следующий опыт.",
                timeline = null,
            ) {
                currentUser.set("alice") // на main-потоке
                scope.launch(CoroutineName("plain")) {
                    watch()
                    log("на main: user = ${currentUser.get()}")
                    withContext(Dispatchers.Default) {
                        val user = currentUser.get()
                        log("на фоне: user = $user ← потеряли!")
                    }
                }
            },

            Experiment(
                id = "thread-local-element",
                title = "asContextElement",
                logThreads = true,
                description = "threadLocal.asContextElement(value) — элемент контекста, как RequestId, но для " +
                    "кода, который читает ThreadLocal: корутина сама ставит значение на любом потоке, где " +
                    "выполняется. Дети наследуют его, как любой элемент. Так работает MDCContext в логгерах.",
                timeline = null,
            ) {
                val bob = currentUser.asContextElement("bob")
                scope.launch(CoroutineName("element") + bob) {
                    watch()
                    withContext(Dispatchers.Default) {
                        val user = currentUser.get()
                        log("на фоне: user = $user ← на месте")
                        launch(CoroutineName("child")) {
                            watch()
                            val user = currentUser.get()
                            log("ребёнок: user = $user")
                        }
                    }
                }
            },
        )
    }
}
