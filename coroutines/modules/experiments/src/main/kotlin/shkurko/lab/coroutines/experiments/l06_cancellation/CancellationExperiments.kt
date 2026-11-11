package shkurko.lab.coroutines.experiments.l06_cancellation

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 6: опыты для экрана. Что изучаем — в Cancellation.kt.

val cancellationExperiments = ExperimentTopic(
    number = 6,
    title = "Отмена: все нюансы",
    summary = "cancel() не останавливает корутину, а просит её остановиться. Корутина замечает просьбу " +
        "только в точках приостановки или при проверке isActive. Как не сломать это catch'ем и finally.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "cpu-loop-ignores-cancel",
                title = "Отмена и два цикла",
                description = "Два цикла по 6 шагов на Default: \"download\" на каждом шаге ждёт delay(500), " +
                    "\"previews\" считает 0,5 с. Через 1,2 с обоих отменяют. Что напишет лог каждого цикла " +
                    "после отмены? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds, logEnds = true),
            ) {
                val cpu = Dispatchers.Default
                val download = CoroutineName("download")
                val waits = scope.launch(cpu + download) {
                    watch()
                    repeat(6) { i ->
                        pause(500)
                        log("шаг ${i + 1}")
                    }
                    log("после цикла")
                }
                val previews = CoroutineName("previews")
                val counts = scope.launch(cpu + previews) {
                    watch()
                    repeat(6) { i ->
                        crunch(500)
                        log("шаг ${i + 1}")
                    }
                    log("после цикла")
                }
                cancelAfter(scope, 1200, waits, counts)
            },

            Experiment(
                id = "loop-checks-cancel",
                title = "Цикл с проверкой",
                description = "Тот же счёт превью, но в начале каждого шага — ensureActive(). Через 1,2 с " +
                    "корутину отменяют. Сколько шагов успеет записать лог? Предскажи и запусти.",
                timeline = Timeline(startWindow = 2.seconds, logEnds = true),
            ) {
                val cpu = Dispatchers.Default
                val previews = CoroutineName("previews")
                val job = scope.launch(cpu + previews) {
                    watch()
                    repeat(6) { i ->
                        ensureActive()
                        crunch(500)
                        log("шаг ${i + 1}")
                    }
                    log("после цикла")
                }
                cancelAfter(scope, 1200, job)
            },

            Experiment(
                id = "yield-shares-thread",
                title = "yield делит поток",
                logThreads = true,
                description = "Две CPU-корутины на ОДНОМ потоке single. Каждая считает кусками по 300 мс и " +
                    "между ними вызывает yield(): уступает поток соседке. Полосы чередуются. Без yield " +
                    "вторая ждала бы, пока первая досчитает всё. yield ещё и проверяет отмену.",
                timeline = Timeline(startWindow = 3.seconds),
            ) {
                repeat(2) { i ->
                    val name = CoroutineName("C${i + 1}")
                    scope.launch(single + name) {
                        watch()
                        repeat(4) { part ->
                            crunch(300)
                            log("кусок ${part + 1}, уступаю")
                            suspended("yield") { yield() }
                        }
                    }
                }
            },

            Experiment(
                id = "blocking-cancel",
                title = "Блокировка и отмена",
                description = "Две корутины на IO спят 3 с, через 1 с их отменяют. Thread.sleep отмену " +
                    "не слышит — дорожка в ⊘ до конца сна. runInterruptible прерывает поток, " +
                    "и корутина останавливается сразу.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val io = Dispatchers.IO
                val sleep = CoroutineName("sleep")
                val a = scope.launch(io + sleep) {
                    watch()
                    blockThread(3000)
                }
                val name = CoroutineName("interrupt")
                val b = scope.launch(io + name) {
                    watch()
                    blocking("runInterruptible") { sleepInterruptible(3000) }
                }
                cancelAfter(scope, 1000, a, b)
            },

            Experiment(
                id = "catch-swallows-cancel",
                title = "catch глотает отмену",
                description = "Обе корутины грузят ленту 3 с, через 1 с их отменяют. \"swallow\" ловит Exception, " +
                    "\"fixed\" — только IOException; после загрузки обе пишут ленту в кэш. Что напишет в лог " +
                    "каждая? Предскажи и запусти.",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
            ) {
                val a = scope.launch(CoroutineName("swallow")) {
                    watch()
                    val feed = try {
                        loadFeed()
                    } catch (e: Exception) {
                        log("поймал исключение")
                        emptyList()
                    }
                    log("пишу в кэш: $feed")
                }
                val b = scope.launch(CoroutineName("fixed")) {
                    watch()
                    val feed = try {
                        loadFeed()
                    } catch (e: IOException) {
                        emptyList()
                    }
                    log("пишу в кэш: $feed")
                }
                cancelAfter(scope, 1000, a, b)
            },

            Experiment(
                id = "finally-non-cancellable",
                title = "Уборка в finally",
                description = "Через 1 с обе корутины отменяют, в finally они сохраняют данные 0,5 с. " +
                    "\"plain\": delay в отменённой корутине сразу бросает исключение — \"сохранено\" " +
                    "не появится. \"safe\": withContext(NonCancellable) даёт уборке дойти до конца.",
                timeline = Timeline(logEnds = true),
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

            Experiment(
                id = "with-timeout",
                title = "Лента с лимитом 1 с",
                description = "Загрузка на 3 с с лимитом 1 с. withTimeout бросает TimeoutCancellationException — " +
                    "это отмена: корутина ✕, ошибки в логе нет. withTimeoutOrNull возвращает null, " +
                    "и корутина работает дальше.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("timeout")) {
                    watch()
                    val feed = withTimeout(1000) {
                        pause(3000)
                        "лента"
                    }
                    log("показываю: $feed")
                }
                scope.launch(CoroutineName("orNull")) {
                    watch()
                    val feed = withTimeoutOrNull(1000) {
                        pause(3000)
                        "лента"
                    }
                    log("показываю: $feed")
                }
            },

            Experiment(
                id = "timeout-deaf-loop",
                title = "Таймаут и цикл",
                description = "Цикл считает превью 3 с на Default без проверок отмены, вокруг — withTimeout(1000). " +
                    "Когда закончится withTimeout и что напишет лог: результат или ничего? Предскажи и запусти.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val cpu = Dispatchers.Default
                scope.launch(cpu + CoroutineName("previews")) {
                    watch()
                    val data = withTimeout(1000) {
                        repeat(6) { i ->
                            crunch(500)
                            log("шаг ${i + 1}")
                        }
                        "превью"
                    }
                    log("результат: $data")
                }
            },

            Experiment(
                id = "cancel-children",
                title = "cancelChildren",
                description = "Через 1 с у родителя вызывают cancelChildren(): дети отменены, а сам родитель " +
                    "жив — запускает нового ребёнка. cancel() убил бы и родителя, и запускать " +
                    "в нём было бы уже нельзя.",
                timeline = Timeline(startWindow = 3.seconds, logEnds = true),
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
                // под вопросом: узкий случай
            },
        )
    }
}

/** Загрузка ленты: 3 с ожидания ответа. */
private suspend fun Tracer.loadFeed(): List<String> {
    pause(3000, "загрузка")
    return listOf("post 1", "post 2")
}

/** Отменить [jobs] через [ms] — как пользователь, который ушёл с экрана. */
private fun Tracer.cancelAfter(
    scope: CoroutineScope,
    ms: Long,
    vararg jobs: Job,
) = scope.launch(CoroutineName("user")) {
    watch()
    pause(ms)
    log("cancel()")
    jobs.forEach { it.cancel() }
}
