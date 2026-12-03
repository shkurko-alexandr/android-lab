package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 10 — горячие flow: состояние, своё состояние, события и общий источник, мост из колбэка. */
internal val hotFlowsModule: LessonModule by lazy {
    LessonModule(
        number = 10,
        title = "Горячие flow",
        subtitle = "холодный и горячий flow, StateFlow, SharedFlow, callbackFlow",
        lessons = listOf(stateFlowLesson, mutableStateFlowLesson, sharedFlowLesson, callbackFlowLesson),
    )
}

/*
 * Урок 34. Ситуация «пусто после поворота» → холодный и горячий flow → StateFlow и stateIn → опыты: холодный и
 * горячий, код после collect → проверь себя: второй collect.
 */
private val stateFlowLesson = Lesson(
    number = 34,
    id = "state-flow",
    title = "Горячий flow и StateFlow",
    question = "Чем горячий flow отличается от холодного и как держать в ViewModel состояние экрана?",
    goal = "отличить холодный flow от горячего и превратить flow репозитория в StateFlow через stateIn.",
    introduces = listOf(Concepts.stateFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "empty-after-rotation-situation",
                title = "Пусто после поворота",
                subtitle = "ситуация",
                definition = "Мессенджер: ViewModel берёт у репозитория список чатов — `Flow<List<Chat>>`, " +
                    "как в прошлом модуле, — и отдаёт экрану без изменений. Экран собирает его в " +
                    "`lifecycleScope`.\n" +
                    "Повернули телефон — Android пересоздал экран, и новый экран снова вызвал `collect`. Flow " +
                    "начал работу заново, и запрос ушёл в сеть ещё раз. Секунду экран пустой, а сервер " +
                    "получил лишний запрос.\n" +
                    "Нужно, чтобы flow работал в ViewModel один раз, а экраны получали готовый список.",
                code = """
                    // ChatsViewModel
                    val chats: Flow<List<Chat>> =
                        repo.chats()
                    // ChatsActivity, onCreate
                    lifecycleScope.launch {
                        vm.chats.collect { show(it) }
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "cold-and-hot-flow",
                title = "Холодный и горячий flow",
                subtitle = "кто запускает источник",
                definition = "Все flow из прошлого модуля — холодные. Блок `flow { }` выполняется заново для " +
                    "каждого `collect` и работает, только пока его собирают. Два экрана — два запроса, " +
                    "поворот — ещё один.\n" +
                    "У горячего flow источник один на всех. Его запускает не `collect`, а тот, кто держит " +
                    "flow, — например ViewModel. Подписчик подключается к тому, что идёт сейчас.\n" +
                    "`collect` горячего flow сам не заканчивается: источник не принадлежит подписчику и не " +
                    "кончается вместе с ним. Подписчик уходит, когда отменяют его корутину.",
                analogy = "Холодный flow — запись матча: каждый зритель смотрит с начала. Горячий — прямой " +
                    "эфир: включил и видишь то, что идёт сейчас.",
            ),
        ),
        Own(
            TheoryCard(
                id = "state-flow-first-look",
                title = "StateFlow и stateIn(…)",
                subtitle = "горячий flow с текущим значением",
                definition = "`StateFlow` — горячий flow, который хранит текущее значение `value`. Новый " +
                    "подписчик сразу получает `value`, а потом — новые значения. Так экран после поворота " +
                    "сразу видит список.\n" +
                    "Сделать `StateFlow` из flow репозитория можно оператором `stateIn`: он запускает " +
                    "источник в `viewModelScope` один раз для всех экранов, и поворот запрос не повторяет. " +
                    "Другие варианты `started` — позже.",
                analogy = "Табло со счётом в углу трансляции: включил матч — сразу видишь 2:1, даже если голы " +
                    "пропустил.",
                code = """
                    // источник живёт в viewModelScope,
                    // стартует сразу, до ответа — пусто
                    val chats = repo.chats().stateIn(
                        scope = viewModelScope,
                        started = SharingStarted.Eagerly,
                        initialValue = emptyList(),
                    )
                """.trimIndent(),
            ),
        ),
        Experiment(15, "cold-vs-state"),
        Experiment(15, "code-after-collect"),
        Own(
            TheoryCard(
                id = "second-collect-check",
                title = "Второй collect",
                subtitle = "проверь себя",
                question = "Экран собирает два `StateFlow` из ViewModel: список чатов и число непрочитанных. " +
                    "Почему число непрочитанных так и не появилось?",
                code = """
                    lifecycleScope.launch {
                        vm.chats.collect { showChats(it) }
                        vm.unread.collect { showUnread(it) }
                    }
                """.trimIndent(),
                definition = "`collect` по `StateFlow` не заканчивается, поэтому до второго `collect` дело не " +
                    "дойдёт никогда.\n" +
                    "Каждый горячий flow собирают в своём `launch` — тогда оба работают одновременно.",
            ),
        ),
    ),
)

/*
 * Урок 35. Ситуация «фильтр чатов» → MutableStateFlow → опыт: тот же список → update → опыт: потерянный фильтр →
 * проверь себя: аналитика в update.
 */
private val mutableStateFlowLesson = Lesson(
    number = 35,
    id = "mutable-state-flow",
    title = "MutableStateFlow и update",
    question = "Как ViewModel хранит и меняет своё состояние, чтобы экран видел каждое изменение?",
    goal = "держать своё состояние в MutableStateFlow и менять его копией через update.",
    introduces = listOf(Concepts.mutableStateFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "own-state-situation",
                title = "Фильтр чатов",
                subtitle = "ситуация",
                definition = "Не всё состояние экрана приходит из репозитория. В мессенджере человек включает " +
                    "фильтр «только непрочитанные». Это состояние меняет сама ViewModel, и после поворота " +
                    "экрана оно тоже должно сохраниться.\n" +
                    "`stateIn` здесь не поможет: у фильтра нет flow, из которого его взять. Нужен " +
                    "`StateFlow`, в который ViewModel пишет сама.",
            ),
        ),
        Own(
            TheoryCard(
                id = "mutable-state-flow",
                title = "MutableStateFlow",
                subtitle = "StateFlow, в который можно записать",
                definition = "`MutableStateFlow` — `StateFlow`, в который ViewModel пишет сама: новое значение " +
                    "кладут в `value`, и подписчики его получают. Экрану отдают `asStateFlow()` — только " +
                    "чтение, чтобы состояние менялось в одном месте.\n" +
                    "Значение, равное текущему, `StateFlow` подписчикам не отдаёт: сравнивает через `equals`. " +
                    "Так экран не перерисует то же самое.",
                code = """
                    private val _filter =
                        MutableStateFlow(Filter.All)
                    val filter = _filter.asStateFlow()

                    fun showUnread() {
                        _filter.value = Filter.Unread
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(15, "same-list"),
        Own(
            TheoryCard(
                id = "state-flow-update",
                title = "update { }",
                subtitle = "прочитать и записать одним шагом",
                definition = "Состояние экрана часто лежит в одном `MutableStateFlow`: чаты и фильтр. " +
                    "Подгрузка страницы читает `value`, ждёт сервер и записывает копию с новыми чатами. Если " +
                    "человек за это время сменил фильтр, подгрузка вернёт старый. Это гонка: две записи в одно " +
                    "значение, и одна затирает другую.\n" +
                    "`update { }` даёт блоку текущее `value` и перед записью проверяет, что оно не " +
                    "поменялось. Поменялось — блок считается заново. Так же работают atomic-переменные.\n" +
                    "`update` нужен, когда новое значение считают из старого. Простую замену, например " +
                    "`value = Filter.Unread`, пишут без него.",
                code = """
                    val page = repo.nextPage()
                    _state.update {
                        it.copy(chats = it.chats + page)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(15, "state-update"),
        Own(
            TheoryCard(
                id = "analytics-in-update-check",
                title = "Два события like",
                subtitle = "проверь себя",
                question = "Человек поставил один лайк, а в аналитику иногда уходит два события «like». Почему?",
                code = """
                    _message.update {
                        analytics.track("like")
                        it.copy(likes = it.likes + 1)
                    }
                """.trimIndent(),
                definition = "Блок `update` повторяется, если `value` поменяли, пока блок работал. Вместе с " +
                    "ним повторяется и `track`.\n" +
                    "В блоке `update` — только вычисление нового значения, а аналитику отправляют после " +
                    "`update`.",
            ),
        ),
    ),
)

/*
 * Урок 36. Ситуация «сообщения из сокета» → SharedFlow (StateFlow — его частный случай) → опыт: поздний подписчик →
 * shareIn для сокета, Eagerly и WhileSubscribed → опыт: сокет на двоих → проверь себя.
 */
private val sharedFlowLesson = Lesson(
    number = 36,
    id = "shared-flow",
    title = "SharedFlow и shareIn",
    question = "Какой горячий flow взять, когда у данных нет текущего значения?",
    goal = "отличать SharedFlow от StateFlow и раздавать один источник всем через shareIn.",
    introduces = listOf(Concepts.sharedFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "socket-messages-situation",
                title = "Сообщения из сокета",
                subtitle = "ситуация",
                definition = "Мессенджер: новые сообщения приходят из сокета. Их ждут два подписчика — " +
                    "открытый чат и счётчик непрочитанных.\n" +
                    "`StateFlow` сюда не подходит. У потока сообщений нет текущего значения: новому " +
                    "подписчику последнее сообщение не нужно. А хранит `StateFlow` одно значение: если два " +
                    "сообщения пришли быстрее, чем чат их показал, чат увидит только второе.\n" +
                    "Нужен горячий flow, который передаёт каждое значение.",
            ),
        ),
        Own(
            TheoryCard(
                id = "shared-flow-first-look",
                title = "SharedFlow",
                subtitle = "общий горячий flow",
                definition = "`SharedFlow` — горячий flow, который раздаёт каждое значение всем, кто подписан " +
                    "в момент `emit`. Текущего `value` нет. `emit` — suspend: он ждёт, пока медленный " +
                    "подписчик заберёт значение, поэтому тот получит каждое.\n" +
                    "Параметр `replay = 2` " +
                    "запоминает два последних значения и сразу отдаёт их новому подписчику. Если подписчиков " +
                    "нет, а replay не задан, значение пропадает.\n" +
                    "`StateFlow` — частный случай `SharedFlow` с `replay = 1`, но он никого не ждёт: новое " +
                    "значение заменяет старое.",
                code = """
                    private val _messages =
                        MutableSharedFlow<Message>(
                            replay = 2,
                        )
                    val messages = _messages.asSharedFlow()
                    _messages.emit(message)
                """.trimIndent(),
            ),
        ),
        Experiment(15, "late-subscriber"),
        Own(
            TheoryCard(
                id = "state-in-share-in-first-look",
                title = "shareIn(…)",
                subtitle = "один источник на всех",
                definition = "Свои значения кладут в `MutableSharedFlow` через `emit`. Если источник уже " +
                    "flow, как сокет, его делают `SharedFlow` оператором `shareIn`: сокет запускается один " +
                    "раз, сообщения получают все подписчики. Это пара к `stateIn`, только без `value`.\n" +
                    "`Eagerly` держит сокет, пока жива ViewModel. `WhileSubscribed(5000)` запускает его с " +
                    "первым подписчиком и останавливает через 5s после ухода последнего. При повороте новый " +
                    "экран подписывается через долю секунды, и сокет не переоткрывается. Поэтому " +
                    "`WhileSubscribed(5000)` обычно ставят и в `stateIn`, а `Eagerly` — когда источник нужен " +
                    "всегда.",
                code = """
                    val incoming = socket.messages()
                        .shareIn(
                            viewModelScope,
                            WhileSubscribed(5000),
                        )
                """.trimIndent(),
            ),
        ),
        Experiment(15, "cold-vs-hot"),
        Own(
            TheoryCard(
                id = "shared-flow-while-away",
                title = "Пока экрана нет",
                subtitle = "что SharedFlow не сохранит",
                definition = "Свернули чат на минуту — экран отписался. С `WhileSubscribed` сокет через 5s " +
                    "остановится. С `Eagerly` он будет работать, но сообщения без подписчиков пропадут: " +
                    "`replay` вернёт только несколько последних.\n" +
                    "Поэтому историю чата хранят в базе: сокет записывает сообщения туда, а экран берёт " +
                    "список из базы через `stateIn`. После переподключения пропущенное догружают с сервера.\n" +
                    "`SharedFlow` от сокета оставляют для того, что не жалко потерять: «собеседник печатает», " +
                    "всплывающее «новое сообщение».",
            ),
        ),
        Own(
            TheoryCard(
                id = "state-or-shared-check",
                title = "StateFlow или SharedFlow",
                subtitle = "проверь себя",
                question = "Какой горячий flow взять в ViewModel мессенджера?\n" +
                    "1. список чатов из flow репозитория;\n" +
                    "2. новые сообщения из flow сокета для чата и счётчика;\n" +
                    "3. признак «собеседник печатает», который ViewModel ставит и снимает сама.",
                definition = "1. `stateIn`: у списка есть текущее значение, а поворот не перезапустит " +
                    "загрузку.\n" +
                    "2. `shareIn` с `WhileSubscribed`: текущего значения нет, соединение одно на всех. " +
                    "Историю чата при этом хранят в базе.\n" +
                    "3. `MutableStateFlow`: это состояние, новому экрану нужно текущее.\n" +
                    "Другие сценарии `SharedFlow` и их ловушки — в «На практике».",
            ),
        ),
    ),
)

/*
 * Урок 37. Ситуация «колбэк зовётся много раз» → callbackFlow и awaitClose → опыт: когда снимается слушатель →
 * без awaitClose → опыт: падает → проверь себя.
 */
private val callbackFlowLesson = Lesson(
    number = 37,
    id = "callback-flow",
    title = "callbackFlow",
    question = "Как сделать flow из слушателя, который зовётся много раз?",
    goal = "обернуть слушателя в callbackFlow и снимать его в awaitClose.",
    introduces = listOf(Concepts.callbackFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "many-callbacks-situation",
                title = "Колбэк много раз",
                subtitle = "ситуация",
                definition = "Старые SDK отдают данные через слушателя (listener). Когда ответ один — " +
                    "например, загрузка файла, — колбэк оборачивают в suspend-функцию: корутина ждёт, а " +
                    "колбэк один раз вызывает `resume` с результатом.\n" +
                    "GPS устроен иначе: зарегистрировал слушателя, и он получает новую точку снова и снова, " +
                    "пока его не снимешь. `resume` можно вызвать только один раз, поэтому здесь нужен flow: " +
                    "каждая точка — новое значение. А когда экран карты закрыли, слушателя надо снять, " +
                    "иначе GPS будет работать впустую.",
                code = """
                    // один ответ:
                    suspendCancellableCoroutine { … }
                    // много ответов, пока не снимут:
                    gps.register(listener) // точка…
                    gps.unregister(listener)
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "callback-flow-first-look",
                title = "callbackFlow { }",
                subtitle = "flow из слушателя",
                definition = "`callbackFlow { }` превращает слушателя во flow: каждый вызов колбэка " +
                    "становится значением. В блоке регистрируют слушателя, а в колбэке зовут `trySend`. " +
                    "Колбэк — обычная функция, не suspend, поэтому `emit` в нём вызвать нельзя.\n" +
                    "`awaitClose { }` в конце блока ждёт, пока flow не закроют: коллектора отменили или " +
                    "`take` взял сколько нужно. Тогда выполняется блок `awaitClose` — в нём слушателя " +
                    "снимают.",
                code = """
                    fun locations() = callbackFlow {
                        val onPoint = Listener { trySend(it) }
                        gps.register(onPoint)
                        awaitClose {
                            gps.unregister(onPoint)
                        }
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(16, "callback-flow"),
        Own(
            TheoryCard(
                id = "await-close-required",
                title = "awaitClose обязателен",
                subtitle = "иначе слушатель повиснет",
                definition = "Без `awaitClose` блок `callbackFlow` доходит до конца сразу после `register`, " +
                    "а слушатель остаётся зарегистрированным навсегда. Чтобы такую утечку заметили сразу, " +
                    "`callbackFlow` в этом случае падает с `IllegalStateException`.\n" +
                    "Снимать слушателя надо в `awaitClose`: он выполнится, когда сбор закончится, — экран " +
                    "отменили или `take` взял сколько нужно.",
                analogy = "Подписка без способа отписаться — спам до конца жизни.",
            ),
        ),
        Experiment(16, "no-await-close"),
        Own(
            TheoryCard(
                id = "forgot-unregister-check",
                title = "Забыли снять",
                subtitle = "проверь себя",
                question = "`awaitClose` есть, но пустой. Экран карты собирает flow, потом его закрыли. Что " +
                    "будет?",
                code = """
                    callbackFlow {
                        gps.register { trySend(it) }
                        awaitClose { }
                    }
                """.trimIndent(),
                definition = "Flow закроется, а GPS продолжит звать слушателя: батарея тратится зря. GPS " +
                    "держит ссылку на слушателя, поэтому слушатель и всё, что он захватил, не освободятся из " +
                    "памяти — это утечка.\n" +
                    "Слушателя сохраняют в переменную, чтобы в `awaitClose` передать тот же объект в " +
                    "`unregister`.",
            ),
        ),
    ),
)
