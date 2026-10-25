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
            ) {
                scope.launch(CoroutineName("A")) {
                    watch()
                    currentCoroutineContext().describe().forEach { log("• $it") }
                    val dispatcher = currentCoroutineContext()[CoroutineDispatcher]
                    log("достаём по ключу: context[CoroutineDispatcher] = $dispatcher")
                }
            },

            Scenario(
                id = "context-plus",
                title = "Сложение через +",
                description = "Контекст — это \"map\" по ключам. При + элемент справа ЗАМЕНЯЕТ элемент с тем " +
                    "же ключом. " +
                    "Имя \"first\" перезапишется на \"second\". minusKey убирает элемент.",
            ) {
                val context = Dispatchers.IO + CoroutineName("first") + CoroutineName("second")
                logPlain("IO + Name(first) + Name(second) = ${context.describe()}")
                logPlain("minusKey(CoroutineName) = ${context.minusKey(CoroutineName).describe()}")
                logPlain("context[CoroutineName]?.name = ${context[CoroutineName]?.name}")
            },

            Scenario(
                id = "inheritance",
                title = "Наследование",
                description = "Ребёнок наследует контекст родителя (имя, диспетчер, RequestId), но получает " +
                    "СВОЙ Job. Второй ребёнок переопределяет имя — остальное по-прежнему от родителя.",
            ) {
                scope.launch(CoroutineName("parent") + Dispatchers.Default + RequestId("r-42")) {
                    watch()
                    val parentJob = currentCoroutineContext().job
                    log("parent: requestId=${currentRequestId()}")

                    launch {
                        watch()
                        val ctx = currentCoroutineContext()
                        log(
                            "child1: name=${ctx[CoroutineName]?.name}, requestId=${currentRequestId()}, " +
                                "свой Job? ${ctx.job !== parentJob}",
                        )
                        pause(500)
                    }
                    launch(CoroutineName("child2")) {
                        watch()
                        log("child2: name переопределён, requestId=${currentRequestId()}")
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
                    log("до: name=${currentCoroutineContext()[CoroutineName]?.name}")
                    withContext(Dispatchers.IO + CoroutineName("db-read")) {
                        log("внутри: name=${currentCoroutineContext()[CoroutineName]?.name}")
                        blockThread(600, "чтение БД")
                    }
                    log("после: name=${currentCoroutineContext()[CoroutineName]?.name}")
                }
            },

            Scenario(
                id = "thread-local",
                title = "ThreadLocal теряется",
                description = "ThreadLocal привязан к потоку. Ставим значение на main, корутина уходит на Default — " +
                    "там значения нет (null). Фикс: threadLocal.asContextElement(value) — корутина сама " +
                    "выставляет значение на любом потоке, где выполняется. (Так же работает MDC в логгерах.)",
            ) {
                currentUser.set("alice") // на main-потоке
                scope.launch(CoroutineName("plain")) {
                    watch()
                    log("на main: currentUser=${currentUser.get()}")
                    withContext(Dispatchers.Default) {
                        log("на фоне: currentUser=${currentUser.get()}  ← потеряли!")
                    }
                }
                scope.launch(CoroutineName("with element") + currentUser.asContextElement("bob")) {
                    watch()
                    withContext(Dispatchers.Default) {
                        log("на фоне: currentUser=${currentUser.get()}  ← на месте")
                    }
                }
            },
        )
    }
}
