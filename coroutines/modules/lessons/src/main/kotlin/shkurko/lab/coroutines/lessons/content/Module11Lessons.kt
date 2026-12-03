package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 11 — каналы: события экрана, конвейер и fan-out, flow из нескольких корутин, первый из ответов. */
internal val channelsModule: LessonModule by lazy {
    LessonModule(
        number = 11,
        title = "Каналы",
        subtitle = "Channel и события, produce и fan-out, channelFlow и select",
        lessons = listOf(channelAndEvents, produceAndFanOut, selectAndChannelFlow),
    )
}

/*
 * Урок 38. Ситуация «Snackbar после поворота» → Channel → опыт: пока экрана нет → события во ViewModel → опыт:
 * после поворота → проверь себя.
 */
private val channelAndEvents = Lesson(
    number = 38,
    id = "channel-and-events",
    title = "Channel и события",
    question = "Как передать экрану событие, чтобы поворот его не повторил и не потерял?",
    goal = "передавать события экрана через Channel и выбирать буфер канала.",
    introduces = listOf(Concepts.channel),
    steps = listOf(
        Own(
            TheoryCard(
                id = "snackbar-twice-situation",
                title = "Snackbar после поворота",
                subtitle = "ситуация",
                definition = "Мессенджер: сообщение не ушло, и ViewModel чата просит экран показать Snackbar " +
                    "«не отправлено». Это событие: его надо показать один раз.\n" +
                    "В `StateFlow` событие повторится. Новый экран после поворота сразу получает последнее " +
                    "значение и показывает Snackbar снова.\n" +
                    "В `SharedFlow` без replay событие может пропасть. Во время поворота старый экран уже " +
                    "закрыт, а новый ещё не подписался, и в этот момент слушать некому.\n" +
                    "Нужна очередь: событие лежит в ней, пока экран его не заберёт, а забрать его можно только " +
                    "один раз.",
            ),
        ),
        Own(
            TheoryCard(
                id = "channel-first-look",
                title = "Channel",
                subtitle = "очередь между корутинами",
                definition = "`Channel` — очередь между корутинами: одна кладёт значение через `send`, другая " +
                    "забирает через `receive`. Забранного значения в канале больше нет, поэтому каждое " +
                    "достаётся одному получателю и один раз.\n" +
                    "Пока канал пуст, `receive` ждёт. Ждёт ли `send`, решает буфер канала:\n" +
                    "• `Channel()` — без буфера: `send` ждёт, пока значение заберут;\n" +
                    "• `Channel(BUFFERED)` — буфер на 64 значения: `send` ждёт, только когда он полон.",
                analogy = "Окно выдачи на кухне: без полки повар стоит с тарелкой, пока не подойдёт официант, " +
                    "а с полкой ставит блюдо и готовит следующее.",
                code = """
                    val events =
                        Channel<String>(Channel.BUFFERED)
                    events.send("не отправлено") // vm
                    val text = events.receive() // экран
                """.trimIndent(),
            ),
        ),
        Experiment(10, "no-screen"),
        Own(
            TheoryCard(
                id = "one-off-events-channel",
                title = "События во ViewModel",
                subtitle = "канал внутри, flow наружу",
                definition = "Канал прячут во ViewModel, а экрану отдают `receiveAsFlow()` — flow, который " +
                    "забирает значения из канала, как `receive`. Событие, пришедшее во время поворота, ждёт в " +
                    "буфере, а забранное больше не вернётся. Коллектор должен быть один: два экрана поделят " +
                    "события между собой.\n" +
                    "Гарантии доставки канал не даёт: если экран закрылся в тот момент, когда забрал событие, " +
                    "оно пропадёт. Для Snackbar это не страшно. Важное событие, например «оплата прошла», " +
                    "документация Android советует хранить в состоянии экрана и сбрасывать после показа.",
                code = """
                    // ChatViewModel
                    private val _events =
                        Channel<String>(Channel.BUFFERED)
                    val events = _events.receiveAsFlow()

                    // экран чата
                    vm.events.collect { showSnackbar(it) }
                """.trimIndent(),
            ),
        ),
        Experiment(10, "after-rotation"),
        Own(
            TheoryCard(
                id = "state-or-channel-check",
                title = "StateFlow или Channel",
                subtitle = "проверь себя",
                question = "Что из этого ViewModel чата отдаст через `StateFlow`, а что — через `Channel`?\n" +
                    "1. список сообщений;\n" +
                    "2. «открыть профиль» после нажатия на аватар;\n" +
                    "3. идёт ли отправка — часики у сообщения.",
                definition = "1 и 3 — состояние: новый экран после поворота должен сразу его увидеть, " +
                    "поэтому `StateFlow`.\n" +
                    "2 — событие: выполнить один раз и не повторять после поворота, поэтому `Channel`.",
            ),
        ),
    ),
)

/*
 * Урок 39. Ситуация «альбом в чат» → produce и конвейер → опыт: по очереди и конвейером → fan-out → опыт: три
 * загрузки → проверь себя.
 */
private val produceAndFanOut = Lesson(
    number = 39,
    id = "produce-and-fan-out",
    title = "produce и fan-out",
    question = "Как разложить работу на шаги и раздать её нескольким корутинам?",
    goal = "собрать конвейер через produce и раздать задачи нескольким корутинам из одного канала.",
    introduces = listOf(Concepts.produce, Concepts.fanOut),
    steps = listOf(
        Own(
            TheoryCard(
                id = "photo-steps-situation",
                title = "Альбом в чат",
                subtitle = "ситуация",
                definition = "Мессенджер: человек отправляет в чат альбом из 9 фото. Каждое фото надо сжать, а " +
                    "потом загрузить на сервер. Сжатие занимает процессор, а загрузка ждёт сеть.\n" +
                    "Если делать всё по очереди, процессор простаивает, пока фото грузится. А сеть простаивает, " +
                    "пока сжимается следующее фото.\n" +
                    "Хочется сжимать следующее фото, пока грузится предыдущее, и грузить несколько фото сразу.",
            ),
        ),
        Own(
            TheoryCard(
                id = "produce-first-look",
                title = "produce { }",
                subtitle = "корутина с каналом на выходе",
                definition = "`produce { }` запускает корутину и сразу возвращает её канал. Внутри блока " +
                    "корутина кладёт значения через `send`, а снаружи их читают через `for`. Когда блок " +
                    "кончился, канал закрывается, и `for` у читателя заканчивается сам.\n" +
                    "Так работу раскладывают на шаги, как на конвейере. Одна корутина сжимает фото и кладёт в " +
                    "канал, другая берёт оттуда и грузит. Шаги идут одновременно: загрузчик сразу забирает " +
                    "первое фото из канала, и пока оно грузится, сжимается второе.",
                code = """
                    val compressed = produce {
                        album.forEach { send(compress(it)) }
                    }
                    for (photo in compressed) {
                        api.upload(photo)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(10, "pipeline"),
        Own(
            TheoryCard(
                id = "fan-out-first-look",
                title = "Fan-Out",
                subtitle = "несколько корутин на один канал",
                definition = "Грузить 9 фото по одному долго, а все сразу забьют сеть. Fan-out — несколько " +
                    "корутин читают один канал через `for`. Каждое фото берёт та корутина, что освободилась " +
                    "первой, и ни одно фото не загрузится дважды.\n" +
                    "Сколько корутин читают канал, столько загрузок идёт одновременно. Это тот же предел, что " +
                    "ставит `Semaphore` (урок ${lessonNumber("how-many-at-once")}), только работу раздаёт " +
                    "сам канал.",
                code = """
                    repeat(3) {
                        launch {
                            for (photo in compressed) {
                                api.upload(photo)
                            }
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(10, "fan-out"),
        Own(
            TheoryCard(
                id = "fan-out-check",
                title = "Кто загрузит фото",
                subtitle = "проверь себя",
                question = "Три загрузчика читают через `for` один канал с 9 фото. Сколько раз загрузится " +
                    "каждое фото? А если вместо канала все трое подпишутся на один `SharedFlow` с этими фото?",
                definition = "Через канал — один раз: забранного фото в канале больше нет.\n" +
                    "Через `SharedFlow` — три раза: он отдаёт каждое значение всем подписчикам. Делить работу " +
                    "между корутинами он не умеет.",
            ),
        ),
    ),
)

/*
 * Урок 40. Ситуация «кэш и сервер» → channelFlow → опыт: кэш, потом сервер → select → опыт: два зеркала →
 * проверь себя: сервер быстрее кэша.
 */
private val selectAndChannelFlow = Lesson(
    number = 40,
    id = "select-and-channel-flow",
    title = "channelFlow и select",
    question = "Как отдать во flow значения из нескольких корутин и как взять первый из ответов?",
    goal = "собрать flow из параллельных корутин через channelFlow и взять первый ответ через select.",
    introduces = listOf(Concepts.channelFlow, Concepts.select),
    steps = listOf(
        Own(
            TheoryCard(
                id = "cache-and-network-situation",
                title = "Кэш и сервер",
                subtitle = "ситуация",
                definition = "Мессенджер: открывается список чатов. Чтобы не показывать пустой экран, список " +
                    "сразу берут из кэша на телефоне, а потом заменяют свежим с сервера. Кэш и сервер хочется " +
                    "спрашивать одновременно, а экрану отдать один flow.\n" +
                    "Обычный `flow { }` так не умеет: значения в нём отдаёт одна корутина — та, что вызвала " +
                    "`collect`. Если внутри блока запустить ещё корутины и звать `emit` из них, flow упадёт с " +
                    "`IllegalStateException`.",
            ),
        ),
        Own(
            TheoryCard(
                id = "channel-flow-first-look",
                title = "channelFlow { }",
                subtitle = "flow из нескольких корутин",
                definition = "`channelFlow { }` строит flow, внутри которого можно запускать корутины. Внутри " +
                    "него канал, поэтому `send` можно звать из любой из них. Коллектор получает значения в " +
                    "том порядке, в каком их положили в канал.\n" +
                    "Flow заканчивается, когда закончились блок и все корутины, запущенные в нём. Отменили " +
                    "сбор — отменятся и они.\n" +
                    "`callbackFlow` из урока ${lessonNumber("callback-flow")} — тот же `channelFlow`, только с " +
                    "обязательным `awaitClose`.",
                analogy = "Две кухни ставят блюда на одну полку окна выдачи, и официант забирает их по порядку.",
                code = """
                    fun chats() = channelFlow {
                        launch { send(cache.chats()) }
                        launch { send(api.chats()) }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(16, "channel-flow"),
        Own(
            TheoryCard(
                id = "select-first-look",
                title = "select { }",
                subtitle = "первый из нескольких ответов",
                definition = "Иногда из нескольких ответов нужен только первый. Например, файл лежит на двух " +
                    "зеркалах сервера: если одно тормозит, выгоднее спросить оба и взять ответ того, кто " +
                    "успел раньше.\n" +
                    "`select { }` ждёт сразу несколько `Deferred` через `onAwait` и выполняет ветку того, " +
                    "кто ответил первым. Так же через `onReceive` он ждёт значения нескольких каналов.\n" +
                    "Медленный запрос `select` не отменяет, поэтому после ответа отменяют оба. Для готового " +
                    "`cancel()` ничего не делает, а медленный остановится и не будет грузить впустую.",
                code = """
                    val file = select {
                        first.onAwait { it }
                        second.onAwait { it }
                    }
                    first.cancel()
                    second.cancel()
                """.trimIndent(),
            ),
        ),
        Experiment(10, "select"),
        Own(
            TheoryCard(
                id = "network-wins-check",
                title = "Сервер быстрее кэша",
                subtitle = "проверь себя",
                question = "Телефон старый, кэш читается долго, и сервер ответил раньше кэша. Что покажет " +
                    "экран списка чатов и как это исправить?",
                definition = "Сначала свежий список с сервера, а потом старый из кэша: экран откатится назад.\n" +
                    "Исправить так: сохранить корутину кэша в `val cacheJob`. Корутина сервера, получив " +
                    "ответ, зовёт `cacheJob.cancel()` и только потом `send`.",
                code = """
                    fun chats() = channelFlow {
                        launch { send(cache.chats()) }
                        launch { send(api.chats()) }
                    }
                """.trimIndent(),
            ),
        ),
    ),
)
