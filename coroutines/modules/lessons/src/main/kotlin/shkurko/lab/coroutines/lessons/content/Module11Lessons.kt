package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.experiments.bridges.bridgesExperiments
import shkurko.lab.coroutines.experiments.channels.channelsExperiments
import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Card
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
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
 * Урок 38. Ситуация «Snackbar после поворота» → Channel → trySend → опыт: пока экрана нет → receiveAsFlow → опыт: после
 * поворота → проверь себя: StateFlow или Channel.
 */
private val channelAndEvents = Lesson(
    number = 38,
    id = "channel-and-events",
    title = "Channel и события",
    question = "Как показать экрану событие, чтобы поворот его не повторил и не потерял?",
    goal = "выбрать между StateFlow и Channel и не потерять событие, отправленное из обычной функции.",
    introduces = listOf(Concepts.channel),
    steps = listOf(
        Card(
            TheoryCard(
                id = "snackbar-twice-situation",
                title = "Snackbar после поворота",
                subtitle = "ситуация",
                definition = "Мессенджер: человек удалил сообщение, и ViewModel чата просит экран показать " +
                    "Snackbar «Сообщение удалено · Отменить». Это событие: показать его надо один раз, а " +
                    "потерять нельзя, иначе удаление уже не отменить.\n" +
                    "В `StateFlow` событие повторится. Новый экран после поворота сразу получает последнее " +
                    "значение и показывает Snackbar снова.\n" +
                    "В `SharedFlow` без replay событие может пропасть. Во время поворота старый экран уже " +
                    "закрыт, а новый ещё не подписался, и в этот момент слушать некому.\n" +
                    "Нужна очередь: событие лежит в ней, пока экран его не заберёт, а забрать его можно только " +
                    "один раз.",
            ),
        ),
        Card(
            TheoryCard(
                id = "channel-first-look",
                title = "Channel",
                subtitle = "очередь между корутинами",
                definition = "`Channel` — очередь между корутинами: одна кладёт значение через `send`, другая " +
                    "забирает через `receive`. Забранного значения в канале больше нет, поэтому каждое " +
                    "достаётся одному получателю и один раз.\n" +
                    "Получатель у пустого канала ждёт значения. Отправитель ждёт, только если значению некуда " +
                    "лечь. Ждать здесь значит приостановиться: поток в это время свободен. Место даёт буфер:\n" +
                    "• `Channel()` — без буфера: отправитель ждёт, пока значение заберут;\n" +
                    "• `Channel(BUFFERED)` — буфер на 64 значения: отправитель кладёт и идёт дальше.",
                analogy = "Мастерская: сборщик ставит стулья на стол, маляр их красит. Пустой стол маляра не " +
                    "держит: его позовут, когда появится стул, а пока он занят другим.",
            ),
        ),
        Card(
            TheoryCard(
                id = "try-send-first-look",
                title = "trySend(…)",
                subtitle = "отправить, не дожидаясь",
                definition = "Событие часто рождается в обычной функции: человек нажал «Удалить», и ViewModel " +
                    "получила вызов `onDelete()`. Это не корутина, поэтому `send`, который умеет ждать, здесь " +
                    "не вызвать.\n" +
                    "Тогда шлют `trySend`: он не ждёт. Есть место — значение легло в канал. Места нет — " +
                    "значение в канал не попадёт, и `trySend` вернёт неуспех. У канала без буфера место есть, " +
                    "только если получатель уже ждёт.",
                code = """
                    fun onDelete(message: Message) {
                        events.trySend("сообщение удалено")
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(channelsExperiments, "no-screen"),
        Card(
            TheoryCard(
                id = "one-off-events-channel",
                title = "receiveAsFlow()",
                subtitle = "канал внутри, flow наружу",
                definition = "Экран собирает данные ViewModel как flow. Помощники Android для жизненного " +
                    "цикла слушают flow, пока экран виден, и сами останавливаются при повороте. Голый канал " +
                    "они не принимают.\n" +
                    "Поэтому канал прячут во ViewModel, а экрану отдают `receiveAsFlow()` — flow, который " +
                    "забирает значения из канала, как `receive`. Через flow экран может только собирать " +
                    "события. Получи он сам канал, он мог бы его закрыть, и ViewModel больше ничего бы не " +
                    "отправила.\n" +
                    "Коллектор должен быть один: два экрана поделят события между собой.",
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
        Experiment(channelsExperiments, "after-rotation"),
        Card(
            TheoryCard(
                id = "state-or-channel-check",
                title = "StateFlow или Channel",
                subtitle = "проверь себя",
                question = "Что ViewModel отдаст через `StateFlow`, а что — через `Channel`?\n" +
                    "1. список сообщений;\n" +
                    "2. «открыть профиль» после нажатия на аватар;\n" +
                    "3. «оплата прошла» — экран должен показать чек.",
                definition = "1 — состояние: новый экран должен сразу его увидеть, поэтому `StateFlow`.\n" +
                    "2 — событие: показать один раз, а потерю человек переживёт. Поэтому `Channel`.\n" +
                    "3 — терять нельзя, а канал доставку не обещает: экран забрал событие, тут же закрылся — и оно " +
                    "пропало. Поэтому `StateFlow`: экран показал чек и сообщил ViewModel, а та сбросила состояние.",
            ),
        ),
    ),
)

/*
 * Урок 39. Ситуация «альбом в чат» → produce и конвейер → опыт: по очереди и конвейером → fan-out → опыт: три
 * загрузки → Semaphore или fan-out → проверь себя: узкое место.
 */
private val produceAndFanOut = Lesson(
    number = 39,
    id = "produce-and-fan-out",
    title = "produce и fan-out",
    question = "Как сжимать и грузить альбом одновременно и не забить сеть?",
    goal = "собрать конвейер через produce и ограничить число загрузок через fan-out.",
    introduces = listOf(Concepts.produce, Concepts.fanOut),
    steps = listOf(
        Card(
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
        Card(
            TheoryCard(
                id = "produce-first-look",
                title = "produce { }",
                subtitle = "корутина с каналом на выходе",
                definition = "Конвейер на голом канале — это три вещи: `Channel`, `launch`, который в него " +
                    "пишет, и `close()` в конце. Забыли `close()` — загрузчик навсегда застрянет в `for`, " +
                    "ожидая следующее фото.\n" +
                    "`produce { }` — строитель корутины из kotlinx.coroutines, как `launch`, только возвращает " +
                    "канал, в который пишет его блок. Блок кончился или упал — канал закрывается сам, и `for` " +
                    "у читателя заканчивается.\n" +
                    "Шаги конвейера идут одновременно: пока загрузчик грузит первое фото, сжимается второе. " +
                    "API пока экспериментальное, в своём коде нужен `@OptIn`.",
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
        Experiment(channelsExperiments, "pipeline"),
        Card(
            TheoryCard(
                id = "fan-out-first-look",
                title = "Fan-Out",
                subtitle = "один канал — несколько читателей",
                definition = "Грузить 9 фото по одному долго, а все сразу забьют сеть. Fan-out, «веер наружу», — " +
                    "один источник раздаёт работу нескольким исполнителям. Здесь источник — канал со сжатыми " +
                    "фото, а исполнители — корутины загрузки, которые читают его через `for`. Фото берёт та, " +
                    "что освободилась первой, и ни одно не загрузится дважды. Сколько корутин, столько " +
                    "загрузок идёт одновременно.",
                analogy = "Три маляра берут стулья с одного стола: каждый стул красит тот, кто освободился первым.",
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
        Experiment(channelsExperiments, "fan-out"),
        Card(
            TheoryCard(
                id = "semaphore-or-fan-out",
                title = "Semaphore или Fan-Out",
                subtitle = "два способа ограничить загрузки",
                definition = "Предел «не больше трёх загрузок разом» ставит и `Semaphore` (урок " +
                    "${lessonNumber("how-many-at-once")}). Корутину запускают на каждое фото, а `Semaphore` " +
                    "пропускает к сети только троих, остальные ждут разрешения.\n" +
                    "`Semaphore` берут, когда задачи приходят поодиночке из разных мест, например картинки из " +
                    "ячеек списка. У таких задач нет общей очереди, есть только общий предел.\n" +
                    "Fan-out проще, когда работа уже лежит в одном канале, как фото после сжатия. Лишних " +
                    "корутин нет: три загрузчика сами берут следующее фото.",
            ),
        ),
        Card(
            TheoryCard(
                id = "fan-out-check",
                title = "Где узкое место",
                subtitle = "проверь себя",
                question = "Альбом из 9 фото. Сжимает одна корутина, 0.3s на фото, а грузят три загрузчика из " +
                    "канала, 0.6s на фото. Альбом уходит за 3.3s, и тимлид предлагает поставить шесть " +
                    "загрузчиков. Станет ли быстрее? Сколько загрузчиков нужно на самом деле?",
                definition = "Быстрее не станет. Сжатие выдаёт фото раз в 0.3s, и лишние загрузчики только ждут " +
                    "в `for` следующее.\n" +
                    "Хватит двух: загрузчик освобождается через 0.6s, как раз к фото через одно. Ускорить " +
                    "альбом можно, только ускорив сжатие: поставить и на него несколько корутин.",
            ),
        ),
    ),
)

/*
 * Урок 40. Ситуация «список чатов: база и обновление» → channelFlow → опыт: пока список открыт → select → опыт: два
 * зеркала → проверь себя: два экрана.
 */
private val selectAndChannelFlow = Lesson(
    number = 40,
    id = "select-and-channel-flow",
    title = "channelFlow и select",
    question = "Как обновлять список, только пока его видят, и не ждать медленный ответ?",
    goal = "запускать работу внутри flow через channelFlow и брать первый из ответов через select.",
    introduces = listOf(Concepts.channelFlow, Concepts.select),
    steps = listOf(
        Card(
            TheoryCard(
                id = "cache-and-network-situation",
                title = "База и сервер",
                subtitle = "ситуация",
                definition = "Мессенджер: экран показывает список чатов из базы на телефоне. Repository отдаёт " +
                    "его как flow, и любая запись в базу сразу видна на экране.\n" +
                    "Пока список открыт, его надо обновить с сервера: запросить свежие чаты и записать в базу. " +
                    "Обновление должно начаться, когда экран начал слушать список, и остановиться, когда " +
                    "экран закрыли: список, который никто не видит, обновлять незачем.",
            ),
        ),
        Card(
            TheoryCard(
                id = "channel-flow-first-look",
                title = "channelFlow { }",
                subtitle = "flow со своей работой внутри",
                definition = "`channelFlow { }` строит flow, внутри которого можно запускать корутины. Они " +
                    "живут, пока flow собирают: экран закрыли и сбор отменился — отменятся и они.\n" +
                    "Корутины внутри могут звать `send`, но здесь обновление только пишет в базу. Список " +
                    "экрану отдаёт `dao.chats()`: он видит запись в базу и шлёт свежий список через `send`.\n" +
                    "Если источники уже flow, `channelFlow` не нужен: `merge(a, b)` отдаёт значения обоих по " +
                    "мере прихода, а `combine` — их пару.",
                code = """
                    // ChatRepository
                    fun chats() = channelFlow {
                        // пишет в базу
                        launch { refreshFromServer() }
                        dao.chats().collect { send(it) }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(bridgesExperiments, "channel-flow"),
        Card(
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
        Experiment(channelsExperiments, "select"),
        Card(
            TheoryCard(
                id = "two-screens-check",
                title = "Два экрана",
                subtitle = "проверь себя",
                question = "Список чатов из `chats()` собирают сразу два места: сам список и счётчик " +
                    "непрочитанных в нижней панели. Сколько раз приложение сходит на сервер? Как сделать, " +
                    "чтобы один раз?",
                definition = "Два раза. Flow холодный: каждый `collect` заново выполняет блок `channelFlow`, и " +
                    "у каждого сборщика свой `refreshFromServer()`.\n" +
                    "Чтобы один раз, flow делят между сборщиками через `shareIn` во ViewModel: блок " +
                    "выполняется один раз, а значения получают все подписчики.",
                code = """
                    fun chats() = channelFlow {
                        launch { refreshFromServer() }
                        dao.chats().collect { send(it) }
                    }
                """.trimIndent(),
            ),
        ),
    ),
)
