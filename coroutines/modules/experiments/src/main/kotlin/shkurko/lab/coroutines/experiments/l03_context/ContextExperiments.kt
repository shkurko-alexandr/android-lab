package shkurko.lab.coroutines.experiments.l03_context

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.job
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
                title = "Контекст по ключам",
                description = "Контекст — набор элементов по ключам, как map: корутина \"feed\" достаёт через " +
                    "context[Ключ] свой Job и имя, потом складывает контекст с CoroutineName(\"img\"). Какое " +
                    "имя будет в сумме, какое — в самом context? Предскажи и запусти.",
                timeline = null,
            ) {
                scope.launch(CoroutineName("feed")) {
                    watch()
                    val context = coroutineContext
                    val job = context[Job]
                    log("Job активен: ${job?.isActive}")
                    log("имя: ${context[CoroutineName]?.name}")
                    val sum = context + CoroutineName("img")
                    val first = sum[CoroutineName]?.name
                    log("имя в сумме: $first")
                    val second = context[CoroutineName]?.name
                    log("имя в context: $second")
                }
            },

            Experiment(
                id = "inheritance",
                title = "Дети корутины feed",
                logThreads = true,
                description = "Корутина \"feed\" на Default запускает двух детей: первый — без своего " +
                    "имени, второй — с CoroutineName(\"img\"). Какое имя и чей Job у первого, на каких потоках " +
                    "пойдут оба? Предскажи и запусти.",
            ) {
                val parentContext = CoroutineName("feed") +
                    Dispatchers.Default
                scope.launch(parentContext) {
                    watch()
                    val parentJob = coroutineContext[Job]
                    launch {
                        watch()
                        val ctx = coroutineContext
                        val name = ctx[CoroutineName]?.name
                        log("первый: имя $name")
                        val ownJob = ctx[Job] !== parentJob
                        log("первый: свой Job? $ownJob")
                        pause(500)
                    }
                    launch(CoroutineName("img")) {
                        watch()
                        val ctx = coroutineContext
                        val name = ctx[CoroutineName]?.name
                        log("второй: имя $name")
                        pause(700)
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
