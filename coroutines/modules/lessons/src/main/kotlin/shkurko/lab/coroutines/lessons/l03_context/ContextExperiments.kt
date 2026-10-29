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
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.lesson.Timeline
import shkurko.lab.coroutines.core.lesson.TimelineLanes
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 3: опыты для экрана. Что изучаем — в Context.kt.

object ContextLesson : Lesson(
    number = 3,
    title = "CoroutineContext",
    summary = "Контекст — \"паспорт\" корутины: Job, Dispatcher, имя, обработчик ошибок и ваши элементы. " +
        "Как он складывается (+), наследуется и временно меняется.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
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

            Scenario(
                id = "inheritance",
                title = "Наследование",
                description = "Ребёнок наследует контекст родителя — имя, диспетчер, RequestId (наш элемент: " +
                    "id запроса для логов), — но получает СВОЙ Job. Первый ребёнок без своего имени: " +
                    "в логе он тоже \"parent\". Второй задаёт имя child2, остальное — от родителя. Свой элемент " +
                    "в контекст положить можно — как RequestId.",
            ) {
                val parentContext = CoroutineName("parent") +
                    Dispatchers.Default + RequestId("r-42")
                scope.launch(parentContext) {
                    watch()
                    val parentJob = coroutineContext.job
                    log("parent: ${currentRequestId()}")

                    launch {
                        watch()
                        val ctx = currentCoroutineContext()
                        val name = ctx[CoroutineName]?.name
                        log("child1: имя $name — от родителя")
                        log("child1: ${currentRequestId()}")
                        val ownJob = ctx.job !== parentJob
                        log("child1: свой Job? $ownJob")
                        pause(500)
                    }
                    launch(CoroutineName("child2")) {
                        watch()
                        // имя своё, RequestId — от родителя
                        log("child2: ${currentRequestId()}")
                        pause(700)
                    }
                }
            },

            Scenario(
                id = "with-context-temporary",
                title = "Контекст на время",
                description = "Внутри withContext — другое имя и другой поток (IO). Thread.sleep изображает " +
                    "блокирующее чтение БД — для такого IO и нужен. После блока имя и поток — снова как были.",
                timeline = Timeline(lanes = TimelineLanes.BOTH),
            ) {
                scope.launch(CoroutineName("screen")) {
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

            Scenario(
                id = "thread-local",
                title = "ThreadLocal теряется",
                description = "ThreadLocal привязан к потоку. Ставим значение на main, корутина уходит на Default — " +
                    "там значения нет (null). Фикс: threadLocal.asContextElement(value) — корутина сама " +
                    "выставляет значение на любом потоке, где выполняется. (Так же работает MDC в логгерах.)",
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
                val bob = currentUser.asContextElement("bob")
                scope.launch(CoroutineName("element") + bob) {
                    watch()
                    withContext(Dispatchers.Default) {
                        val user = currentUser.get()
                        log("на фоне: user = $user ← на месте")
                    }
                }
            },
        )
    }
}
