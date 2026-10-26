package shkurko.lab.coroutines.lessons.l03_context

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asContextElement
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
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
                title = "Что внутри контекста",
                description = "Печатаем все элементы контекста корутины. Обычно там: Job (сама корутина), " +
                    "CoroutineName, CoroutineExceptionHandler (его добавил scope экрана) и Dispatcher.",
                timeline = false,
            ) {
                scope.launch(CoroutineName("A")) {
                    watch()
                    val context = currentCoroutineContext()
                    context.describe().forEach { log("• $it") }
                    // достаём элемент по ключу
                    val byKey = context[CoroutineDispatcher]
                    log("по ключу: $byKey")
                }
            },

            Scenario(
                id = "context-plus",
                title = "Сложение через +",
                description = "Контекст — это \"map\" по ключам. При + элемент справа ЗАМЕНЯЕТ элемент с тем " +
                    "же ключом. " +
                    "Имя \"first\" перезапишется на \"second\". minusKey убирает элемент.",
                timeline = false,
            ) {
                val context = Dispatchers.IO +
                    CoroutineName("first") +
                    CoroutineName("second")
                logPlain("сумма: ${context.describe()}")
                val noName = context.minusKey(CoroutineName)
                logPlain("minusKey: ${noName.describe()}")
                logPlain("name = ${context[CoroutineName]?.name}")
            },

            Scenario(
                id = "inheritance",
                title = "Наследование",
                description = "Ребёнок наследует контекст родителя (имя, диспетчер, RequestId), но получает " +
                    "СВОЙ Job. Второй ребёнок переопределяет имя — остальное по-прежнему от родителя.",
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
                        log("child1: имя $name")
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
                title = "withContext временно",
                description = "Внутри withContext — другое имя и другой поток. После блока всё возвращается как было.",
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
            },

            Scenario(
                id = "thread-local",
                title = "ThreadLocal теряется",
                description = "ThreadLocal привязан к потоку. Ставим значение на main, корутина уходит на Default — " +
                    "там значения нет (null). Фикс: threadLocal.asContextElement(value) — корутина сама " +
                    "выставляет значение на любом потоке, где выполняется. (Так же работает MDC в логгерах.)",
                timeline = false,
            ) {
                currentUser.set("alice") // на main-потоке
                scope.launch(CoroutineName("plain")) {
                    watch()
                    log("на main: ${currentUser.get()}")
                    withContext(Dispatchers.Default) {
                        val user = currentUser.get()
                        log("на фоне: $user ← потеряли!")
                    }
                }
                val bob = currentUser.asContextElement("bob")
                scope.launch(CoroutineName("element") + bob) {
                    watch()
                    withContext(Dispatchers.Default) {
                        val user = currentUser.get()
                        log("на фоне: $user ← на месте")
                    }
                }
            },
        )
    }
}
