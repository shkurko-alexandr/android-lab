package shkurko.lab.coroutines.lessons.l06_cancellation

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 6: опыты для экрана. Что изучаем — в Cancellation.kt.

object CancellationLesson : Lesson(
    number = 6,
    title = "Отмена: все нюансы",
    summary = "cancel() не останавливает корутину, а просит её остановиться. Корутина замечает просьбу " +
        "только в точках приостановки или при проверке isActive. Как не сломать это catch'ем и finally.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "cpu-loop-ignores-cancel",
                title = "CPU-цикл не слышит",
                description = "Цикл считает 3 с на Default, через 1 с его отменяют. В цикле нет точек " +
                    "приостановки и проверок — он не знает об отмене: дорожка в ⊘ до конца цикла, " +
                    "и даже строка после цикла выполняется.",
            ) {
                val cpu = Dispatchers.Default
                val name = CoroutineName("crunch")
                val job = scope.launch(cpu + name) {
                    watch()
                    crunch(3000)
                    log("после цикла, isActive=$isActive")
                }
                cancelAfter(scope, 1000, job)
            },

            Scenario(
                id = "ensure-active",
                title = "ensureActive",
                description = "Тот же цикл, но каждый шаг вызывает ensureActive(). Через 1 с отмена — " +
                    "и цикл сразу бросает CancellationException: дорожка обрывается на 1 с, " +
                    "строка после цикла не выполняется.",
            ) {
                val cpu = Dispatchers.Default
                val name = CoroutineName("crunch")
                val job = scope.launch(cpu + name) {
                    watch()
                    crunchCancellable(3000)
                    log("после цикла — не выполнится")
                }
                cancelAfter(scope, 1000, job)
            },

            Scenario(
                id = "yield-shares-thread",
                title = "yield делит поток",
                description = "Две CPU-корутины на ОДНОМ потоке single. Каждая считает кусками по 300 мс и " +
                    "между ними вызывает yield(): уступает поток соседке. Полосы чередуются. Без yield " +
                    "вторая ждала бы, пока первая досчитает всё. yield ещё и проверяет отмену.",
            ) {
                repeat(2) { i ->
                    val name = CoroutineName("C${i + 1}")
                    scope.launch(single + name) {
                        watch()
                        repeat(4) {
                            crunch(300)
                            suspended("yield") { yield() }
                        }
                    }
                }
            },

            Scenario(
                id = "blocking-cancel",
                title = "Блокировка и отмена",
                description = "Две корутины на IO спят 3 с, через 1 с их отменяют. Thread.sleep отмену " +
                    "не слышит — дорожка в ⊘ до конца сна. runInterruptible прерывает поток, " +
                    "и корутина останавливается сразу.",
            ) {
                val io = Dispatchers.IO
                val sleep = CoroutineName("sleep")
                val a = scope.launch(io + sleep) {
                    watch()
                    blockThread(3000)
                }
                val name = CoroutineName("interruptible")
                val b = scope.launch(io + name) {
                    watch()
                    blocking("runInterruptible") { sleepInterruptible(3000) }
                }
                cancelAfter(scope, 1000, a, b)
            },

            Scenario(
                id = "catch-swallows-cancel",
                title = "catch глотает отмену",
                description = "Обе корутины ждут в try, через 1 с их отменяют. \"swallow\" ловит Exception — " +
                    "а CancellationException тоже Exception: отмена проглочена, корутина считает дальше. " +
                    "\"fixed\" ловит через catching(): ошибки ловит, отмену пробрасывает.",
            ) {
                val cpu = Dispatchers.Default
                val name = CoroutineName("swallow")
                val a = scope.launch(cpu + name) {
                    watch()
                    try {
                        pause(3000)
                    } catch (e: Exception) {
                        log("поймал ${e::class.simpleName}")
                    }
                    log("считаю дальше, isActive=$isActive")
                    crunch(1500)
                }
                val b = scope.launch(CoroutineName("fixed")) {
                    watch()
                    catching { pause(3000) }
                    log("не выполнится")
                }
                cancelAfter(scope, 1000, a, b)
            },

            Scenario(
                id = "finally-non-cancellable",
                title = "Уборка в finally",
                description = "Через 1 с обе корутины отменяют, в finally они сохраняют данные 0,5 с. " +
                    "\"plain\": delay в отменённой корутине сразу бросает исключение — \"сохранено\" " +
                    "не появится. \"safe\": withContext(NonCancellable) даёт уборке дойти до конца.",
            ) {
                val a = scope.launch(CoroutineName("plain")) {
                    watch()
                    try {
                        pause(3000)
                    } finally {
                        log("finally: сохраняю…")
                        pause(500)
                        log("сохранено")
                    }
                }
                val b = scope.launch(CoroutineName("safe")) {
                    watch()
                    try {
                        pause(3000)
                    } finally {
                        withContext(NonCancellable) {
                            log("finally: сохраняю…")
                            pause(500)
                            log("сохранено")
                        }
                    }
                }
                cancelAfter(scope, 1000, a, b)
            },

            Scenario(
                id = "with-timeout",
                title = "withTimeout",
                description = "Загрузка на 3 с с лимитом 1 с. withTimeout бросает TimeoutCancellationException — " +
                    "это отмена: корутина ✕, ошибки в логе нет. withTimeoutOrNull возвращает null, " +
                    "и корутина работает дальше.",
            ) {
                scope.launch(CoroutineName("timeout")) {
                    watch()
                    withTimeout(1000) { pause(3000) }
                    log("не выполнится")
                }
                scope.launch(CoroutineName("orNull")) {
                    watch()
                    val data = withTimeoutOrNull(1000) {
                        pause(3000)
                        "данные"
                    }
                    log("результат: $data")
                }
            },

            Scenario(
                id = "cancel-children",
                title = "cancelChildren",
                description = "Через 1 с у родителя вызывают cancelChildren(): дети отменены, а сам родитель " +
                    "жив — запускает нового ребёнка. cancel() убил бы и родителя, и запускать " +
                    "в нём было бы уже нельзя.",
            ) {
                val name = CoroutineName("parent")
                val parent = scope.launch(name) {
                    watch()
                    listOf("A", "B").forEach { n ->
                        launch(CoroutineName("child $n")) {
                            watch()
                            pause(3000)
                        }
                    }
                    pause(1500)
                    log("жив: isActive=$isActive")
                    launch(CoroutineName("new child")) {
                        watch()
                        pause(1000)
                    }
                    bodyFinished()
                }
                scope.launch(CoroutineName("canceller")) {
                    watch()
                    pause(1000)
                    log("parent.cancelChildren()")
                    parent.cancelChildren()
                }
            },
        )
    }

    /** Отменить [jobs] через [ms] — отдельной корутиной, чтобы отмена была видна на таймлайне. */
    private fun Tracer.cancelAfter(
        scope: CoroutineScope,
        ms: Long,
        vararg jobs: Job,
    ) = scope.launch(CoroutineName("canceller")) {
        watch()
        pause(ms)
        log("cancel()")
        jobs.forEach { it.cancel() }
    }
}
