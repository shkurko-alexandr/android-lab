package shkurko.lab.coroutines.lessons.l08_parallel

import java.io.IOException
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shkurko.lab.coroutines.core.lesson.Lesson
import shkurko.lab.coroutines.core.lesson.Scenario
import shkurko.lab.coroutines.core.trace.Tracer

// Урок 8: опыты для экрана. Что изучаем — в Parallel.kt.

object ParallelLesson : Lesson(
    number = 8,
    title = "Параллельные задачи и лимиты",
    summary = "Много запросов сразу: fan-out / fan-in через async и awaitAll, лимит через Semaphore, " +
        "первый ответ через select, частичные ошибки без отмены всех.",
) {
    override fun scenarios(scope: CoroutineScope, tracer: Tracer): List<Scenario> = with(tracer) {
        listOf(
            Scenario(
                id = "sequential",
                title = "По очереди",
                description = "5 файлов по 0,6 с в обычном цикле: каждый ждёт предыдущий, всё — 3 с. " +
                    "Поток почти всё время свободен — пунктир, но файлы не качаются одновременно.",
            ) {
                scope.launch(CoroutineName("loader")) {
                    watch()
                    for (n in 1..5) {
                        suspended("загрузка") { download(n, 600) }
                    }
                    log("готово")
                }
            },

            Scenario(
                id = "fan-out",
                title = "Все сразу",
                description = "Те же 5 файлов через mapParallel: async на каждый (fan-out), " +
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

            Scenario(
                id = "semaphore-limit",
                title = "Не больше 3",
                description = "8 файлов через mapLimited(3): Semaphore выдаёт 3 разрешения, остальные " +
                    "ждут своей очереди и поток не занимают. Полосы идут тройками — так берегут сервер и сеть.",
            ) {
                scope.launch(CoroutineName("loader")) {
                    watch()
                    suspended("awaitAll") {
                        (1..8).toList()
                            .mapLimited(3) { download(it, 600) }
                    }
                    log("готово")
                }
            },

            Scenario(
                id = "first-wins",
                title = "Первый ответ",
                description = "Три зеркала с разной скоростью. firstOf через select берёт первый ответ " +
                    "(\"mirror B\", 0,7 с) и отменяет остальные ✕ — ждать медленные незачем.",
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

            Scenario(
                id = "one-error-cancels-all",
                title = "Одна ошибка — всё",
                description = "mapParallel, но файл 3 падает через 0,5 с. awaitAll — \"всё или ничего\": " +
                    "остальные загрузки отменены ✕, \"loader\" упал 💥. Подходит, когда без одной части " +
                    "результат не нужен.",
            ) {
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

            Scenario(
                id = "partial-errors",
                title = "Частичные ошибки",
                description = "Те же 5 файлов через mapSettled: файл 3 падает, остальные докачиваются ✓. " +
                    "Каждый результат — Result: экран покажет 4 картинки и заглушку вместо пятой.",
            ) {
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
        )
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
}
