package shkurko.lab.coroutines.lessons.l03_context

import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext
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

// =================================================================================================
// ЛОГИКА (тесты: ContextLessonTest.kt)
// =================================================================================================

/**
 * Свой элемент контекста. Как MDC/trace-id в бэкенде: «прикрепляем» значение к корутине,
 * и оно автоматически доступно во всех её детях — без передачи параметром.
 *
 * Шаблон: класс-элемент + companion object Key.
 */
class RequestId(val value: String) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<RequestId>

    override fun toString() = "RequestId($value)"
}

/** Достать RequestId из контекста текущей корутины (или null). */
suspend fun currentRequestId(): String? = currentCoroutineContext()[RequestId]?.value

/** Человекочитаемый список элементов контекста. fold — обход всех элементов. */
fun CoroutineContext.describe(): List<String> = fold(emptyList()) { acc, element -> acc + element.toString() }

/** Обычный ThreadLocal — привязан к ПОТОКУ, а корутина может менять потоки. */
val currentUser = ThreadLocal<String?>()

// =================================================================================================
// СЦЕНАРИИ
// =================================================================================================

object ContextLesson : Lesson(
    number = 3,
    title = "CoroutineContext",
    summary = "Контекст — \"паспорт\" корутины: Job, Dispatcher, имя, обработчик ошибок и ваши элементы. " +
        "Как он складывается (+), наследуется и временно меняется.",
    sourcePath = "modules/lessons · l03_context/",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = listOf(
        Scenario(
            title = "Что внутри контекста",
            description = "Печатаем все элементы контекста корутины. Обычно там: Job (сама корутина), " +
                "CoroutineName, CoroutineExceptionHandler (его добавил scope экрана) и Dispatcher.",
        ) {
            scope.launch(CoroutineName("A")) {
                tracer.watch()
                currentCoroutineContext().describe().forEach { tracer.log("• $it") }
                val dispatcher = currentCoroutineContext()[CoroutineDispatcher]
                tracer.log("достаём по ключу: context[CoroutineDispatcher] = $dispatcher")
            }
        },

        Scenario(
            title = "Сложение через +",
            description = "Контекст — это \"map\" по ключам. При + элемент справа ЗАМЕНЯЕТ элемент с тем же ключом. " +
                "Имя \"first\" перезапишется на \"second\". minusKey убирает элемент.",
        ) {
            val context = Dispatchers.IO + CoroutineName("first") + CoroutineName("second")
            tracer.logPlain("IO + Name(first) + Name(second) = ${context.describe()}")
            tracer.logPlain("minusKey(CoroutineName) = ${context.minusKey(CoroutineName).describe()}")
            tracer.logPlain("context[CoroutineName]?.name = ${context[CoroutineName]?.name}")
        },

        Scenario(
            title = "Наследование",
            description = "Ребёнок наследует контекст родителя (имя, диспетчер, RequestId), но получает " +
                "СВОЙ Job. Второй ребёнок переопределяет имя — остальное по-прежнему от родителя.",
        ) {
            scope.launch(CoroutineName("parent") + Dispatchers.Default + RequestId("r-42")) {
                tracer.watch()
                val parentJob = currentCoroutineContext().job
                tracer.log("parent: requestId=${currentRequestId()}")

                launch {
                    tracer.watch()
                    val ctx = currentCoroutineContext()
                    tracer.log(
                        "child1: name=${ctx[CoroutineName]?.name}, requestId=${currentRequestId()}, " +
                            "свой Job? ${ctx.job !== parentJob}",
                    )
                    tracer.pause(500)
                }
                launch(CoroutineName("child2")) {
                    tracer.watch()
                    tracer.log("child2: name переопределён, requestId=${currentRequestId()}")
                    tracer.pause(700)
                }
            }
        },

        Scenario(
            title = "withContext меняет контекст временно",
            description = "Внутри withContext — другое имя и другой поток. После блока всё возвращается как было.",
        ) {
            scope.launch(CoroutineName("screen")) {
                tracer.watch()
                tracer.log("до: name=${currentCoroutineContext()[CoroutineName]?.name}")
                withContext(Dispatchers.IO + CoroutineName("db-read")) {
                    tracer.log("внутри: name=${currentCoroutineContext()[CoroutineName]?.name}")
                    tracer.blockThread(600, "чтение БД")
                }
                tracer.log("после: name=${currentCoroutineContext()[CoroutineName]?.name}")
            }
        },

        Scenario(
            title = "ThreadLocal теряется",
            description = "ThreadLocal привязан к потоку. Ставим значение на main, корутина уходит на Default — " +
                "там значения нет (null). Фикс: threadLocal.asContextElement(value) — корутина сама " +
                "выставляет значение на любом потоке, где выполняется. (Так же работает MDC в логгерах.)",
        ) {
            currentUser.set("alice") // на main-потоке
            scope.launch(CoroutineName("plain")) {
                tracer.watch()
                tracer.log("на main: currentUser=${currentUser.get()}")
                withContext(Dispatchers.Default) {
                    tracer.log("на фоне: currentUser=${currentUser.get()}  ← потеряли!")
                }
            }
            scope.launch(CoroutineName("with element") + currentUser.asContextElement("bob")) {
                tracer.watch()
                withContext(Dispatchers.Default) {
                    tracer.log("на фоне: currentUser=${currentUser.get()}  ← на месте")
                }
            }
        },
    )
}
