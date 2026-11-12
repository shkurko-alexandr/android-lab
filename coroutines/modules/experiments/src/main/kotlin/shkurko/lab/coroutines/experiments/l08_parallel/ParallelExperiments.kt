package shkurko.lab.coroutines.experiments.l08_parallel

import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.engine.model.Experiment
import shkurko.lab.coroutines.core.engine.model.ExperimentStep
import shkurko.lab.coroutines.core.engine.model.ExperimentTopic
import shkurko.lab.coroutines.core.engine.model.Timeline
import shkurko.lab.coroutines.core.engine.trace.Tracer

// Урок 8: опыты для экрана. Что изучаем — в Parallel.kt.

val parallelExperiments = ExperimentTopic(
    number = 8,
    title = "Параллельные задачи и лимиты",
    summary = "Много запросов сразу: fan-out / fan-in через async и awaitAll, лимит через Semaphore, " +
        "первый ответ через select, частичные ошибки без отмены всех.",
) {
    with(tracer) {
        listOf(
            Experiment(
                id = "fan-out",
                title = "Все сразу",
                description = "5 файлов по 0,6 с через mapParallel: async на каждый (fan-out), " +
                    "awaitAll собирает результаты по порядку (fan-in). Всё — 0,6 с, время самого долгого.",
            ) {
                scope.launch(CoroutineName("loader")) {
                    watch()
                    val files = suspended("awaitAll") {
                        (1..5).toList()
                            .mapParallel { download(it, 600) }
                    }
                    log("готово: $files")
                }
            },

            Experiment(
                id = "semaphore-limit",
                title = "Шесть фото, лимит 3",
                description = "Те же шесть фото, у каждого своя корутина. Отправка теперь suspend: её изображает " +
                    "delay(800 мс) внутри sem.withPermit, разрешений 3. Дорожки здесь — корутины: дорожка " +
                    "появляется, когда корутина получила разрешение. За сколько уйдут все шесть? Предскажи и " +
                    "запусти.",
                timeline = Timeline(startWindow = 2.seconds),
            ) {
                val sem = Semaphore(3)
                repeat(6) { i ->
                    val name = CoroutineName("photo-${i + 1}")
                    scope.launch(name) {
                        sem.withPermit {
                            watch()
                            pause(800, "отправка")
                            log("отправлено")
                        }
                    }
                }
            },

            Experiment(
                id = "first-wins",
                title = "Первый ответ",
                description = "Три зеркала с разной скоростью. firstOf через select берёт первый ответ " +
                    "(\"mirror B\", 0,7 с) и отменяет остальные ✕ — ждать медленные незачем.",
                timeline = Timeline(logEnds = true),
            ) {
                scope.launch(CoroutineName("loader")) {
                    watch()
                    val fastest = suspended("select") {
                        firstOf(
                            listOf(
                                { mirror("A", 1500) },
                                { mirror("B", 700) },
                                { mirror("C", 1200) },
                            ),
                        )
                    }
                    log("быстрее всех: $fastest")
                }
            },

            Experiment(
                id = "one-error-cancels-all",
                title = "Ошибка одной задачи",
                description = "Файл 3 из 5 падает через 0,5 с. «Всё или ничего»: mapParallel (awaitAll) " +
                    "отменяет остальные ✕, \"loader\" падает 💥 — когда без одной части результат не нужен. " +
                    "«По отдельности»: mapSettled — остальные докачиваются ✓, у каждого свой Result.",
                timeline = Timeline(logEnds = true),
                steps = listOf(
                    ExperimentStep("Всё или ничего") {
                        scope.launch(CoroutineName("loader")) {
                            watch()
                            suspended("awaitAll") {
                                (1..5).toList().mapParallel {
                                    download(it, 1200, fail = it == 3)
                                }
                            }
                            log("не напечатается")
                        }
                    },
                    ExperimentStep("По отдельности") {
                        scope.launch(CoroutineName("loader")) {
                            watch()
                            val results = suspended("await") {
                                (1..5).toList().mapSettled {
                                    download(it, 1200, fail = it == 3)
                                }
                            }
                            val ok = results.count { it.isSuccess }
                            log("загружено $ok из ${results.size}")
                        }
                    },
                ),
            ),
        )
    }
}

/** Загрузка файла [n] — своя дорожка «file n» на таймлайне. */
private suspend fun Tracer.download(
    n: Int,
    ms: Long,
    fail: Boolean = false,
): String =
    withContext(CoroutineName("file $n")) {
        watch()
        suspended("загрузка") { delay(ms / 2) }
        if (fail) throw IOException("файл $n")
        suspended("загрузка") { delay(ms / 2) }
        "f$n"
    }

/** Ответ зеркала [name] через [ms]. */
private suspend fun Tracer.mirror(
    name: String,
    ms: Long,
): String =
    withContext(CoroutineName("mirror $name")) {
        watch()
        suspended("ответ") { delay(ms) }
        name
    }
