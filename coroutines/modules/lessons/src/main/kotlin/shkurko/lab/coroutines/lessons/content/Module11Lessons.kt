package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 11 — каналы: очередь между корутинами, конвейеры, ожидание нескольких источников. */
internal val channelsModule: LessonModule by lazy {
    LessonModule(
        number = 11,
        title = "Каналы",
        subtitle = "Channel и события, produce и fan-out, select и channelFlow",
        lessons = listOf(channelAndEvents, produceAndFanOut, selectAndChannelFlow),
    )
}

/*
 * Ситуация «Snackbar после поворота дважды» → Channel → опыт: буфер канала → одноразовые события → опыт: StateFlow
 * против Channel → проверь себя.
 */
private val channelAndEvents = Lesson(
    number = 38,
    id = "channel-and-events",
    title = "Channel и события",
    question = "Как передать значение из одной корутины в другую ровно один раз?",
    goal = "передать одноразовое событие через Channel и выбрать размер буфера.",
    introduces = listOf(Concepts.channel),
    steps = listOf(
        Own(
            TheoryCard(
                id = "snackbar-twice-situation",
                title = "Snackbar дважды",
                subtitle = "ситуация",
                definition = "ViewModel сообщает экрану \"ошибка загрузки\" через `StateFlow` — и после поворота " +
                    "Snackbar показывается снова: новый экран получил последнее значение.\n" +
                    "`SharedFlow` без replay (урок 36) теряет событие, если экрана в эту секунду нет. Нужна " +
                    "очередь: событие лежит, пока его не заберут, и забирают его один раз.",
                analogy = "Записка в почтовом ящике: лежит, пока не вынут, и вынуть её можно один раз.",
            ),
        ),
        Own(
            TheoryCard(
                id = "channel-first-look",
                title = "Channel",
                subtitle = "очередь между корутинами",
                definition = "`send(x)` кладёт значение, `receive()` забирает. Каждое значение достаётся " +
                    "одному получателю и один раз.\n" +
                    "Буфер решает, кто кого ждёт:\n" +
                    "• `Channel()` — без буфера: `send` ждёт, пока заберут;\n" +
                    "• `Channel(3)`, `BUFFERED` — `send` ждёт, когда буфер полон;\n" +
                    "• `CONFLATED` — только последнее; `UNLIMITED` — без предела, пока хватает памяти.",
                analogy = "Окно выдачи: без полки повар ждёт официанта, с полкой — ставит и готовит дальше.",
            ),
        ),
        Experiment(
            10,
            "rendezvous",
            description = "Отправитель шлёт 5 значений, получатель тратит 0,5 с на каждое. «Без буфера»: send " +
                "ждёт, пока получатель возьмёт значение, — пунктир. «Буфер 3»: первые три уходят в буфер " +
                "сразу. Буфер сглаживает рывки, но получателя не ускоряет.",
        ),
        Own(
            TheoryCard(
                id = "one-off-events-channel",
                title = "One-Off Events",
                subtitle = "одноразовые события",
                definition = "Событие экрана (Snackbar, переход) — в `Channel(BUFFERED)` во ViewModel, наружу — " +
                    "`receiveAsFlow()`. Пока экрана нет, событие ждёт в буфере; экран забрал — его больше " +
                    "нет, поворот его не повторит. Ещё надёжнее — событие в UiState со сбросом после показа.\n" +
                    "Получатель должен быть один: два экрана на один канал поделят события между собой.",
                analogy = "Заказное письмо: ждёт на почте и выдаётся одному адресату.",
                code = """
                    private val _events =
                        Channel<Event>(Channel.BUFFERED)
                    val events = _events.receiveAsFlow()

                    _events.send(Event.Error)
                """.trimIndent(),
            ),
        ),
        Experiment(
            17,
            "one-shot-event",
            description = "Через 1 с загрузка падает, и vm просит экран показать Snackbar. Поверни телефон " +
                "после него. «StateFlow»: новый экран получает последнее значение — Snackbar ещё раз. " +
                "«Channel»: событие уже забрали — новый экран его не видит. Events — Channel внутри.",
        ),
        Own(
            TheoryCard(
                id = "state-or-channel-check",
                title = "StateFlow или Channel",
                subtitle = "проверь себя",
                question = "Что из этого — в `StateFlow`, а что — в `Channel`?\n" +
                    "1. список товаров;\n" +
                    "2. \"перейти на экран оплаты\";\n" +
                    "3. крутится ли спиннер.",
                definition = "1 и 3 — состояние: новый экран должен сразу его увидеть — `StateFlow`.\n" +
                    "2 — событие: выполнить один раз и не повторять после поворота — `Channel`.",
                analogy = "Табло показывает, что сейчас; записка сообщает, что сделать.",
            ),
        ),
    ),
)

/*
 * Ситуация «обработка фото по шагам» → produce и конвейер → опыт → fan-out → опыт: три работника → проверь себя.
 */
private val produceAndFanOut = Lesson(
    number = 39,
    id = "produce-and-fan-out",
    title = "produce и fan-out",
    question = "Как построить конвейер из корутин и раздать работу нескольким исполнителям?",
    goal = "собрать конвейер через produce и раздать задачи работникам из одного канала.",
    introduces = listOf(Concepts.produce, Concepts.fanOut),
    steps = listOf(
        Own(
            TheoryCard(
                id = "photo-steps-situation",
                title = "Фото по шагам",
                subtitle = "ситуация",
                definition = "100 фото надо прочитать, сжать и отправить. По очереди — долго: пока одно " +
                    "отправляется, процессор простаивает.\n" +
                    "Хочется, чтобы шаги шли одновременно, как на конвейере, а сжатие — сразу в несколько рук.",
                analogy = "Кухня ресторана: один режет, второй жарит, третий выкладывает — все заняты сразу.",
            ),
        ),
        Own(
            TheoryCard(
                id = "produce-first-look",
                title = "produce",
                subtitle = "корутина с каналом на выходе",
                definition = "`produce { send(x) }` запускает корутину и возвращает её канал. Блок кончился — " +
                    "канал закрыт, и `for (x in channel)` у читателя выйдет.\n" +
                    "Шаг конвейера читает один канал и пишет в другой. Шаги идут одновременно: пока " +
                    "отправляется одно фото, сжимается следующее.",
                analogy = "Лента между поварами: каждый берёт с неё и кладёт на следующую.",
                code = """
                    val files = produce {
                        for (f in dir) send(read(f))
                    }
                    val small = produce {
                        for (p in files) send(compress(p))
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            10,
            "pipeline",
            description = "\"source\" выдаёт числа, \"square\" возводит их в квадрат, \"printer\" печатает. Три " +
                "корутины, между ними — каналы. Шаги работают одновременно: пока печатается одно, считается " +
                "следующее.",
        ),
        Own(
            TheoryCard(
                id = "fan-out-first-look",
                title = "Fan-Out",
                subtitle = "несколько работников на одну очередь",
                definition = "Несколько корутин читают один канал через `for`. Каждое значение берёт свободный " +
                    "работник — ровно один, задачи не повторяются.\n" +
                    "Сколько работников — столько задач одновременно: лимит, как у `Semaphore` (урок 13), но " +
                    "работу раздаёт сама очередь.",
                analogy = "Одна очередь к трём кассам: кто освободился — зовёт следующего.",
                code = """
                    repeat(3) {
                        launch {
                            for (p in small) upload(p)
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            10,
            "fan-out",
            description = "Один канал задач, три работника читают его через for. Каждую задачу берёт " +
                "свободный работник — ровно один. 9 задач по 0,6 с готовы за ~1,8 с вместо 5,4.",
        ),
        Own(
            TheoryCard(
                id = "fan-out-check",
                title = "Кто возьмёт задачу",
                subtitle = "проверь себя",
                question = "Три работника читают один канал из 10 задач. Сколько раз выполнится каждая " +
                    "задача? А если каждый работник подпишется на один и тот же `SharedFlow` из 10 задач?",
                definition = "Через канал — по одному разу: значение достаётся одному получателю.\n" +
                    "Через `SharedFlow` — по три раза: горячий поток отдаёт каждое значение всем подписчикам.",
                analogy = "Очередь к кассам против объявления по радио.",
            ),
        ),
    ),
)

/*
 * Ситуация «кэш и сеть в один поток» → select → опыт: что пришло первым → channelFlow → опыт: кэш, потом сеть →
 * проверь себя.
 */
private val selectAndChannelFlow = Lesson(
    number = 40,
    id = "select-and-channel-flow",
    title = "select и channelFlow",
    question = "Как ждать несколько каналов сразу и отдавать в один поток из нескольких корутин?",
    goal = "взять первое из нескольких через select и собрать поток из параллельных корутин через channelFlow.",
    introduces = listOf(Concepts.select, Concepts.channelFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "cache-and-network-situation",
                title = "Кэш и сеть",
                subtitle = "ситуация",
                definition = "Экран хочет показать данные из кэша, как только они есть, и заменить свежими из " +
                    "сети. Обе загрузки должны идти одновременно.\n" +
                    "В `flow { }` нельзя: `emit` из `launch` нарушает правило контекста (урок 30). А ещё надо " +
                    "уметь ждать, что придёт первым.",
                analogy = "Ждёшь сразу автобус и такси — садишься в то, что подъедет раньше.",
            ),
        ),
        Own(
            TheoryCard(
                id = "select-first-look",
                title = "select",
                subtitle = "первое из нескольких",
                definition = "`select { a.onReceive { … }; b.onReceive { … } }` ждёт оба канала сразу и " +
                    "выполняет ветку того, что пришло первым. Из остальных каналов ничего не забирается — значения " +
                    "дождутся следующего `select`.\n" +
                    "Ждать можно и `Deferred` (`onAwait`), и паузу (`onTimeout`).",
                analogy = "Два телефона на столе: отвечаешь тому, что зазвонил первым.",
                code = """
                    val got = select {
                        fast.onReceive { "fast ${'$'}it" }
                        slow.onReceive { "slow ${'$'}it" }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            10,
            "select",
            description = "Два канала: \"fast\" шлёт раз в 0,3 с, \"slow\" — раз в 0,7 с. select ждёт оба " +
                "сразу и берёт то, что пришло первым. В логе — откуда каждое значение.",
        ),
        Own(
            TheoryCard(
                id = "channel-flow-first-look",
                title = "channelFlow",
                subtitle = "поток из нескольких корутин",
                definition = "`channelFlow { }` — как `flow { }`, но внутри канал: можно запускать `launch` и " +
                    "звать `send` из любой из них. Поток кончится, когда закончатся все дети.\n" +
                    "`callbackFlow` (урок 37) — тот же `channelFlow` для слушателя: с обязательным " +
                    "`awaitClose`.",
                analogy = "Две кухни отдают блюда в одно окно выдачи.",
                code = """
                    fun feed() = channelFlow {
                        launch { send(cache.load()) }
                        launch { send(api.load()) }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(
            16,
            "channel-flow",
            description = "cacheThenNetwork (channelFlow) запускает две корутины: кэш (0,3 с) и сеть (1,2 с), " +
                "обе шлют в один поток. Экран сначала показывает кэш, потом свежие данные. CoroutineName — " +
                "подпись дорожки.",
        ),
        Own(
            TheoryCard(
                id = "network-wins-check",
                title = "Сеть быстрее кэша",
                subtitle = "проверь себя",
                question = "В `feed()` сеть ответила раньше кэша. Что увидит экран и как это исправить?",
                definition = "Сначала свежие данные, потом старые из кэша — экран откатится назад.\n" +
                    "Кэш слать, только если сеть ещё не ответила: сеть ставит флаг, а кэш проверяет его перед " +
                    "`send`.",
                analogy = "Такси приехало раньше автобуса — на автобус уже не садятся.",
            ),
        ),
    ),
)
