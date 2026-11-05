package shkurko.lab.coroutines.theory.unused.coroutines

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Как корутина засыпает и просыпается → почему это дёшево → как отмена и ошибки идут по дереву.
 */
val coroutinesInsideTopic = TheoryTopic(
    id = "coroutines-inside",
    title = "Под капотом",
    subtitle = "приостановка, цена, возврат в поток, отмена и ошибки",
    about = "Как устроена приостановка и что она стоит: нужно, чтобы понимать поведение корутин, а не угадывать.",
    cards = listOf(
        TheoryCard(
            id = "cooperative-scheduling",
            title = "Cooperative Scheduling",
            subtitle = "кооперативная многозадачность",
            definition = "Потоки вытесняет ОС по таймеру. Корутины — нет: корутина держит поток, " +
                "пока сама не приостановится.\n" +
                "Долгий цикл без `suspend`-вызовов занимает поток целиком, остальные корутины ждут — Starvation.\n" +
                "Лекарство — `yield()` внутри цикла или отдельный диспетчер.",
            analogy = "Микрофон на собрании: пока выступающий сам не передаст, другие молчат.",
            code = """
                launch(Dispatchers.Default) {
                    items.forEach {
                        process(it)
                        yield() // дать шанс другим
                    }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(6, "yield в долгом цикле: соседние корутины снова получают поток"),
            ),
        ),
    ),
)
