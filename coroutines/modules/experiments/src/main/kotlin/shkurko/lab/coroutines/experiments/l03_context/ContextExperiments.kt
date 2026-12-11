package shkurko.lab.coroutines.experiments.l03_context

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.model.TimelineLanes

// Урок 3: опыты для экрана. Что изучаем — в Context.kt.

val contextExperiments = ExperimentTopic(
    number = 3,
    title = "CoroutineContext",
    summary = "Контекст — \"паспорт\" корутины: Job, Dispatcher, имя, обработчик ошибок и ваши элементы. " +
        "Как он складывается (+), наследуется и временно меняется.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "context-elements",
                title = "До launch и после",
                description = "Проверим, где есть `Job`: в контексте, который собрали сами, или в контексте " +
                    "запущенной корутины. `ctx` — наш контекст, в нём только имя feed. Опыт ищет `Job` в `ctx`, " +
                    "потом запускает с ним корутину feed и ищет `Job` в ней.\n" +
                    "Предскажи: найдётся ли `Job` до `launch` и внутри корутины?",
                timeline = null,
            ) {
                val ctx = CoroutineName("feed")
                logPlain("до launch Job есть? ${ctx[Job] != null}")
                scope.launch(ctx) {
                    watch()
                    val has = coroutineContext[Job] != null
                    log("в корутине Job есть? $has")
                }
            },

            Experiment(
                id = "inheritance",
                title = "Дети корутины feed",
                logThreads = true,
                description = "Проверим, что ребёнок получает из контекста родителя. Корутина feed идёт на " +
                    "`Default` и запускает двух детей: первому в `launch` не передали ничего, второму — имя img. " +
                    "Потоки `Default` в логе — worker-N, номер может меняться.\n" +
                    "Предскажи: что каждый ребёнок получит от feed — имя, диспетчер, `Job`?",
                timeline = null,
            ) {
                val feed = Dispatchers.Default +
                    CoroutineName("feed")
                scope.launch(feed) {
                    watch()
                    val feedJob = coroutineContext[Job]
                    log("feed запускает детей")
                    launch {
                        watch()
                        val ctx = coroutineContext
                        val name = ctx[CoroutineName]?.name
                        log("первый: имя $name")
                        // === — тот же объект?
                        val same = ctx[Job] === feedJob
                        log("первый: Job тот же? $same")
                    }
                    launch(CoroutineName("img")) {
                        watch()
                        val ctx = coroutineContext
                        val name = ctx[CoroutineName]?.name
                        log("второй: имя $name")
                    }
                    bodyFinished()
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
                // под вопросом: похож на урок 11.3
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
