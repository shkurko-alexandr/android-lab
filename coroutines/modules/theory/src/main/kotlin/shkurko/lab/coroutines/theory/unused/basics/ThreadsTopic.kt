package shkurko.lab.coroutines.theory.unused.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Из чего состоит программа → главный поток и его бюджет → как ждать → как задачи делят время и ядра.
 */
val threadsTopic = TheoryTopic(
    id = "threads",
    title = "Потоки",
    subtitle = "процесс, поток, главный поток, пул",
    about = "Процесс, поток и главный поток: на чём держится вся асинхронность и почему нельзя тормозить UI.",
    cards = listOf(
        TheoryCard(
            id = "process",
            title = "Process",
            subtitle = "процесс",
            definition = "Запущенная программа со своей изолированной памятью — другие процессы в неё не залезут.\n" +
                "Android-приложение обычно живёт в одном процессе, и в фоне система может его убить: пропадут все " +
                "переменные и корутины. Что должно пережить это — сохраняй или отдавай WorkManager.",
            analogy = "Квартира: при выселении пропадёт всё, что не убрал в кладовку (сохранил) " +
                "и не поручил консьержу (WorkManager).",
        ),
        TheoryCard(
            id = "concurrency-parallelism",
            title = "Concurrency / Parallelism",
            subtitle = "конкурентность / параллелизм",
            definition = "• Конкурентность — задачи чередуются, даже на одном потоке.\n" +
                "• Параллелизм — задачи идут физически одновременно на разных ядрах.\n" +
                "Корутины умеют и то, и другое — об этом раздел «Корутины».",
            analogy = "Один повар варит суп и режет салат, переключаясь, — или три повара у трёх плит.",
            code = """
                // конкурентно: main по очереди
                handler.post { a() }
                handler.post { b() }
                // параллельно: 4 потока на 4 ядрах
                repeat(4) { thread { work() } }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "\"Default: вычисления\": полосы разного цвета идут одновременно — разные потоки"),
            ),
        ),
    ),
)
