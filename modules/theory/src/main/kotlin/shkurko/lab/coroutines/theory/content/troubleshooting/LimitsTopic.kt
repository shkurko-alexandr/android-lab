package shkurko.lab.coroutines.theory.content.troubleshooting

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Как не перегрузить сервер и себя: зачем ограничивать → Semaphore и limitedParallelism →
 * Channel как очередь между производителем и потребителем.
 */
val limitsTopic = TheoryTopic(
    id = "limits",
    title = "Лимиты и очереди",
    subtitle = "Semaphore, limitedParallelism, Channel",
    cards = listOf(
        TheoryCard(
            id = "ogranichivay-parallelnost",
            title = "Ограничивай параллельность",
            subtitle = "Semaphore и limitedParallelism",
            definition = "10 000 корутин — нормально, 10 000 одновременных запросов к серверу — нет.\n" +
                "• `Semaphore(n)` — не больше n одновременных вызовов;\n" +
                "• `dispatcher.limitedParallelism(n)` — не больше n потоков под задачу.",
            analogy = "Турникет: проходят все, но не больше трёх за раз.",
            code = """
                val gate = Semaphore(3)
                urls.map { url ->
                    async {
                        gate.withPermit { get(url) }
                    }
                }.awaitAll()
            """.trimIndent(),
            lessons = listOf(
                lesson(8, "Semaphore: не больше трёх загрузок одновременно"),
                lesson(4, "limitedParallelism"),
            ),
        ),
        TheoryCard(
            id = "semaphore",
            title = "Semaphore",
            subtitle = "семафор",
            definition = "Пропускает не больше N корутин одновременно, остальные ждут приостановленными.\n" +
                "Удобно, чтобы ограничить число параллельных загрузок или запросов к слабому серверу.",
            analogy = "Охранник у клуба: внутри не больше 50 человек, остальные ждут у входа.",
            code = """
                val permits = Semaphore(3)
                urls.map { url ->
                    async {
                        permits.withPermit { load(url) }
                    }
                }.awaitAll()
            """.trimIndent(),
            lessons = listOf(
                lesson(8, "Загрузки \"не больше 3 одновременно\": полосы идут тройками"),
            ),
        ),
        TheoryCard(
            id = "limitedparallelism",
            title = "limitedParallelism",
            subtitle = "свой лимит поверх общего пула",
            definition = "`dispatcher.limitedParallelism(n)` — диспетчер, где одновременно идёт не больше n задач. " +
                "Новых потоков он не создаёт, а берёт их из общего пула.\n" +
                "Так база данных получает не больше 4 запросов разом и не занимает весь IO.",
            analogy = "Отдельные 4 окна для одной услуги в общем зале банка.",
            code = """
                val db = Dispatchers.IO
                    .limitedParallelism(4)
                suspend fun load(id: Int) =
                    withContext(db) { dao.get(id) }
            """.trimIndent(),
            lessons = listOf(
                lesson(4, "limitedParallelism: свой лимит потоков"),
            ),
        ),
        TheoryCard(
            id = "channel",
            title = "Channel",
            subtitle = "канал",
            definition = "Труба между корутинами: одна отправляет (`send`), другая получает (`receive`).\n" +
                "Каждое значение получает ровно один получатель. `send` приостанавливается, если буфер полон.",
            analogy = "Конвейерная лента между цехами.",
            code = """
                val channel = Channel<Int>()
                launch {
                    repeat(3) { channel.send(it) }
                    channel.close()
                }
                for (x in channel) println(x) // 0 1 2
            """.trimIndent(),
            lessons = listOf(
                lesson(10, "Типы буферов и конвейер \"производитель → потребитель\""),
            ),
        ),
    ),
)
