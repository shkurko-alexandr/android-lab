package shkurko.lab.coroutines.experiments.l06_cancellation

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline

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
                title = "CPU-цикл и отмена",
                description = "Два цикла считают 3 с на Default (6 шагов по 0,5 с), через 1 с их отменяют. " +
                    "\"crunch\" без точек приостановки и проверок об отмене не знает: в логе шаги идут и после " +
                    "отмены, уже с isActive=false, дорожка в ⊘ до конца. \"checked\" вызывает ensureActive() " +
                    "на каждом шаге — обрывается сразу.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val cpu = Dispatchers.Default
                val deaf = CoroutineName("crunch")
                val a = scope.launch(cpu + deaf) {
                    watch()
                    repeat(6) { i ->
                        crunch(500)
                        log("шаг ${i + 1}, isActive=$isActive")
                    }
                    log("после цикла")
                }
                val checked = CoroutineName("checked")
                val b = scope.launch(cpu + checked) {
                    watch()
                    repeat(6) { i ->
                        crunchCancellable(500)
                        log("шаг ${i + 1}")
                    }
                    log("после цикла — не выполнится")
                }
                cancelAfter(scope, 1000, a, b)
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
                description = "Обе корутины ждут в try, через 1 с их отменяют. \"swallow\" ловит Exception — " +
                    "а CancellationException тоже Exception: отмена проглочена, корутина считает дальше. " +
                    "\"fixed\" ловит через catching(): ошибки ловит, отмену пробрасывает.",
                timeline = Timeline(startWindow = 3.seconds),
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
                    repeat(3) { i ->
                        crunch(500)
                        log("шаг ${i + 1}, isActive=$isActive")
                    }
                }
                val b = scope.launch(CoroutineName("fixed")) {
                    watch()
                    catching { pause(3000) }
                    log("не выполнится")
                }
                cancelAfter(scope, 1000, a, b)
            },

            Experiment(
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

            Experiment(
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

            Experiment(
                id = "timeout-deaf-loop",
                title = "Таймаут и цикл",
                description = "Оба цикла считают 3 с на Default под withTimeout(1 с). \"deaf\" отмену не " +
                    "проверяет: досчитывает все 3 с, и withTimeout возвращает результат, будто таймаута не " +
                    "было. \"checked\" с ensureActive() обрывается на 1-й секунде.",
                timeline = Timeline(startWindow = 4.seconds),
            ) {
                val cpu = Dispatchers.Default
                scope.launch(cpu + CoroutineName("deaf")) {
                    watch()
                    val data = withTimeout(1000) {
                        repeat(6) { i ->
                            crunch(500)
                            log("шаг ${i + 1}")
                        }
                        "данные"
                    }
                    log("результат: $data")
                }
                scope.launch(cpu + CoroutineName("checked")) {
                    watch()
                    withTimeout(1000) {
                        repeat(6) { i ->
                            crunchCancellable(500)
                            log("шаг ${i + 1}")
                        }
                    }
                    log("не выполнится")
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
