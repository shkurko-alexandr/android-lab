package shkurko.lab.coroutines.theory.content.flow

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Горячий поток → состояние и события → как сделать холодный общим → канал → как их не перепутать.
 */
val hotFlowTopic = TheoryTopic(
    id = "hot-flow",
    title = "Горячие потоки",
    subtitle = "StateFlow, SharedFlow, stateIn, Channel",
    about = "Потоки, которые живут без подписчиков: StateFlow для состояния экрана, SharedFlow для событий.",
    cards = listOf(
        TheoryCard(
            id = "hot-flow",
            title = "Hot Flow",
            subtitle = "горячий поток",
            definition = "Существует и выдаёт значения независимо от подписчиков.\n" +
                "Подписчик \"подключается к эфиру\" и видит только то, что происходит сейчас. StateFlow " +
                "и SharedFlow — горячие.",
            analogy = "Прямой эфир: включил телевизор — смотришь с текущего момента.",
            code = """
                val bus = MutableSharedFlow<String>()
                bus.emit("A") // некому слушать: пропало
                launch { bus.collect { println(it) } }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "Подписчик, пришедший поздно: горячий поток против холодного"),
            ),
        ),
        TheoryCard(
            id = "stateflow",
            title = "StateFlow",
            subtitle = "поток состояния",
            definition = "Горячий Flow с одним текущим значением value.\n" +
                "• Новый подписчик сразу получает последнее значение.\n" +
                "• Одинаковые подряд значения пропускаются.\n" +
                "Идеален для состояния экрана.",
            analogy = "Табло со счётом матча: пришёл в любой момент — сразу видишь текущий счёт.",
            code = """
                val counter = MutableStateFlow(0)
                counter.value = 1
                counter.update { it + 1 } // атомарно
                counter.collect { println(it) } // 2 …
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "Новый подписчик сразу получает значение, одинаковые значения не повторяются"),
            ),
        ),
        TheoryCard(
            id = "sharedflow",
            title = "SharedFlow",
            subtitle = "общий поток событий",
            definition = "Горячий Flow для рассылки значений многим подписчикам. Настраивается:\n" +
                "• replay — сколько последних значений получит новый подписчик;\n" +
                "• размер буфера и что делать при переполнении.",
            analogy = "Telegram-канал: новый подписчик видит только несколько последних постов.",
            code = """
                val events = MutableSharedFlow<Event>(
                    replay = 0,
                    extraBufferCapacity = 16,
                )
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "replay и переполнение буфера"),
            ),
        ),
        TheoryCard(
            id = "statein-sharein",
            title = "stateIn / shareIn",
            subtitle = "сделать поток общим",
            definition = "Превращают холодный Flow в горячий, общий для всех подписчиков: источник запускается " +
                "один раз.\n" +
                "SharingStarted решает, когда его запускать и останавливать.",
            analogy = "Одна антенна на весь дом вместо антенны в каждой квартире.",
            code = """
                val items = repo.items().stateIn(
                    scope = viewModelScope,
                    started = WhileSubscribed(5_000),
                    initialValue = emptyList(),
                )
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "WhileSubscribed: источник останавливается, когда подписчиков нет"),
                experimentTopic(17, "stateIn во ViewModel переживает поворот экрана"),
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
            experiments = listOf(
                experimentTopic(10, "Типы буферов и конвейер \"производитель → потребитель\""),
            ),
        ),
        TheoryCard(
            id = "coldness-not-visible",
            title = "Холодность Flow не видна",
            subtitle = "сколько раз выполнится источник?",
            definition = "По типу Flow<T> не понять, холодный он или горячий. Ошибёшься — получишь двойные " +
                "запросы или потерянные события.\n" +
                "Договорись в команде: горячий отдавай как StateFlow или SharedFlow, холодный — из функции (`fun " +
                "news(): Flow`), а не из свойства.",
            analogy = "Кино по запросу или прямой эфир: по афише не различить.",
            experiments = listOf(
                experimentTopic(15, "Холодный и горячий источник с двумя подписчиками"),
            ),
        ),
    ),
)
