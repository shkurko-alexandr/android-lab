package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule
import shkurko.lab.coroutines.lessons.model.LessonStep.Experiment
import shkurko.lab.coroutines.lessons.model.LessonStep.Own
import shkurko.lab.kit.theory.TheoryCard

/** Модуль 10 — горячие потоки: состояние, события, общий источник и мост из многоразового колбэка. */
internal val hotFlowsModule: LessonModule by lazy {
    LessonModule(
        number = 10,
        title = "Горячие потоки",
        subtitle = "StateFlow, SharedFlow, stateIn и shareIn, callbackFlow",
        lessons = listOf(stateFlowLesson, sharedFlowLesson, callbackFlowLesson),
    )
}

/*
 * Урок 34. Ситуация «после поворота экран пуст» → StateFlow → опыт: поворот экрана → update → опыт: лайки с четырёх
 * потоков → проверь себя: тот же список.
 */
private val stateFlowLesson = Lesson(
    number = 34,
    id = "state-flow",
    title = "StateFlow",
    question = "Как хранить состояние экрана, чтобы новый подписчик сразу видел текущее?",
    goal = "держать состояние в MutableStateFlow и менять его через update новой копией.",
    introduces = listOf(Concepts.stateFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "empty-after-rotation-situation",
                title = "Пусто после поворота",
                subtitle = "ситуация",
                definition = "Мессенджер показывает список чатов. ViewModel отдаёт его экрану холодным " +
                    "`flow { }`, поэтому каждый `collect` заново идёт в сеть. Повернули телефон — Android " +
                    "пересоздал экран, новый экран подписался, и запрос ушёл ещё раз. Секунду экран пустой, " +
                    "хотя список загрузили минуту назад.\n" +
                    "Нужно, чтобы ViewModel сама хранила последнее состояние, а новый экран сразу его получал.",
                code = """
                    // каждый collect — новый запрос
                    val chats = flow {
                        emit(api.chats())
                    }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "state-flow-first-look",
                title = "StateFlow",
                subtitle = "flow с текущим значением",
                definition = "`StateFlow` хранит в ViewModel текущее состояние экрана — `value`. Новый " +
                    "подписчик сразу получает `value`, а потом — новые значения. Поэтому экран после поворота " +
                    "ничего не ждёт. Значение, равное текущему, `StateFlow` второй раз не отдаёт.\n" +
                    "Такой flow называют горячим: он работает в ViewModel сам по себе, есть подписчики или " +
                    "нет. `StateFlow` никогда не завершается, поэтому `collect` по нему не кончается — его " +
                    "останавливает отмена корутины экрана.",
                code = """
                    private val _chats =
                        MutableStateFlow(emptyList<Chat>())
                    // экран читает, но поменять не может
                    val chats = _chats.asStateFlow()
                    _chats.value = api.chats()
                """.trimIndent(),
            ),
        ),
        Experiment(15, "state-flow"),
        Own(
            TheoryCard(
                id = "state-flow-update",
                title = "update { }",
                subtitle = "прочитать и записать одним шагом",
                definition = "Состояние обычно меняют так: читают `value`, делают копию с правкой и " +
                    "записывают обратно. Это два шага. Если состояние меняют корутины на разных потоках, " +
                    "две из них прочитают одно и то же, и одна правка пропадёт — это гонка.\n" +
                    "`update { }` защищает от гонки без замка `Mutex`: он записывает новое значение, только " +
                    "если `value` с момента чтения не поменялся. Если поменялся, `update` читает `value` " +
                    "заново и повторяет блок. Так же работает atomic из урока " +
                    "${lessonNumber("mutex-and-atomic")}.\n" +
                    "Блок может выполниться несколько раз, поэтому в нём только вычисление нового значения, " +
                    "без запросов в сеть.",
                code = """
                    // _chat: MutableStateFlow<Chat>
                    _chat.update {
                        it.copy(likes = it.likes + 1)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(15, "state-update"),
        Own(
            TheoryCard(
                id = "same-list-check",
                title = "Тот же список",
                subtitle = "проверь себя",
                question = "Пришло новое сообщение, его добавили в список и записали в `StateFlow`. Почему " +
                    "экран его не показал?",
                code = """
                    val items = mutableListOf<Msg>()
                    _state.value = items
                    // пришло новое сообщение
                    items += msg
                    _state.value = items
                """.trimIndent(),
                definition = "`StateFlow` не отдаёт значение, равное текущему. Второй раз в `value` кладут " +
                    "тот же объект `items`: он уже изменён на месте и поэтому равен текущему. Экран нового " +
                    "значения не получит.\n" +
                    "Нужен новый список на каждое изменение. В `StateFlow` хранят неизменяемый `List`, а " +
                    "сообщение добавляют копией: `update { it + msg }`.",
            ),
        ),
    ),
)

/*
 * Урок 35. Ситуация «удалено дважды и сокет на каждый экран» → SharedFlow → опыт: поздний подписчик → shareIn и
 * stateIn → опыты: одно соединение на двоих, сокет после ухода экрана → проверь себя.
 */
private val sharedFlowLesson = Lesson(
    number = 35,
    id = "shared-flow",
    title = "SharedFlow, stateIn, shareIn",
    question = "Как раздать события и один источник нескольким подписчикам?",
    goal = "выбрать SharedFlow для событий и превратить холодный flow в общий через stateIn или shareIn.",
    introduces = listOf(Concepts.sharedFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "toast-twice-situation",
                title = "Удалено дважды",
                subtitle = "ситуация",
                definition = "Мессенджер: человек удалил сообщение, и экран показал «Сообщение удалено». " +
                    "Событие положили в `StateFlow`. Повернули телефон — новый экран подписался, сразу " +
                    "получил текущее значение и показал «удалено» ещё раз.\n" +
                    "Вторая беда — новые сообщения приходят из сокета холодным flow. Его собирают и список " +
                    "чатов, и значок непрочитанных, поэтому каждый `collect` открывает своё соединение.\n" +
                    "Нужны flow для разовых событий и способ раздать один источник всем подписчикам.",
            ),
        ),
        Own(
            TheoryCard(
                id = "shared-flow-first-look",
                title = "SharedFlow",
                subtitle = "flow событий",
                definition = "`SharedFlow` раздаёт события: значение получают те, кто подписан в момент " +
                    "`emit`. Текущего значения у него нет, поэтому новый экран после поворота старое событие " +
                    "не увидит.\n" +
                    "Параметр `replay = 2` запоминает два последних значения и сразу отдаёт их новому " +
                    "подписчику — например, последние сообщения чата.\n" +
                    "Граница: событие без подписчиков пропадёт. Как его сохранить — в следующем модуле.",
                analogy = "Радио: слышит тот, кто включил приёмник сейчас. `replay` — запись последних " +
                    "новостей для тех, кто включил позже.",
                code = """
                    private val _events =
                        MutableSharedFlow<Event>()
                    val events = _events.asSharedFlow()

                    _events.emit(Event.Deleted)
                """.trimIndent(),
            ),
        ),
        Experiment(15, "late-subscriber"),
        Own(
            TheoryCard(
                id = "state-in-share-in-first-look",
                title = "shareIn(…) и stateIn(…)",
                subtitle = "один источник на всех",
                definition = "`shareIn` и `stateIn` делают из холодного flow горячий: источник работает в " +
                    "`scope` ViewModel, а его значения получают все подписчики. Так у всех экранов одно " +
                    "соединение с сокетом. `stateIn` возвращает `StateFlow` с начальным значением, " +
                    "`shareIn` — `SharedFlow`.\n" +
                    "Когда источнику работать, решает параметр `started`. `WhileSubscribed(5000)` запускает " +
                    "источник с первым подписчиком и останавливает через 5s после ухода последнего. Поворот " +
                    "экрана короче 5s, поэтому источник не перезапустится.",
                code = """
                    val chats = repo.chats()
                        .map { ChatsUi(it) }
                        .stateIn(
                            viewModelScope,
                            WhileSubscribed(5000),
                            ChatsUi.Loading,
                        )
                """.trimIndent(),
            ),
        ),
        Experiment(15, "cold-vs-hot"),
        Experiment(15, "while-subscribed"),
        Own(
            TheoryCard(
                id = "state-or-shared-check",
                title = "Состояние или событие",
                subtitle = "проверь себя",
                question = "Что взять в ViewModel мессенджера?\n" +
                    "1. список чатов из репозитория;\n" +
                    "2. событие «сообщение удалено»;\n" +
                    "3. один сокет новых сообщений на три экрана.",
                definition = "1. `stateIn` с `WhileSubscribed(5000)`: у списка есть текущее значение, а " +
                    "поворот не перезапустит загрузку.\n" +
                    "2. `SharedFlow` без replay: после поворота «удалено» не покажется ещё раз.\n" +
                    "3. `shareIn`: соединение одно на всех подписчиков.",
            ),
        ),
    ),
)

/*
 * Урок 36. Ситуация «колбэк зовётся много раз» → callbackFlow и awaitClose → опыт: геопозиция в чате → без
 * awaitClose → опыт: падает → проверь себя. Мост для одного ответа — урок 22.
 */
private val callbackFlowLesson = Lesson(
    number = 36,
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
                definition = "Друг делится в чате геопозицией, и экран показывает его точку на карте. GPS " +
                    "зовёт слушателя раз в секунду, пока слушателя не снимут.\n" +
                    "Колбэк с одним ответом уже оборачивали в suspend-функцию: корутина ждёт, а колбэк " +
                    "один раз её продолжает (урок ${lessonNumber("callback-bridge")}). Здесь так не " +
                    "выйдет: продолжить корутину можно только один раз, а точек много.\n" +
                    "Нужен flow: каждая точка — значение, а когда экран закрыли — слушателя снять.",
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
                analogy = "Оформил подписку на новости — и сразу оставил адрес, куда прислать отказ.",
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
                    "Снимать слушателя надо в `awaitClose`: он выполнится при любом конце flow — отмене, " +
                    "`take` или ошибке.",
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
                    "хранит слушателя, а слушатель — всё, что захватил: flow и экран. Экран не освободится " +
                    "из памяти — это утечка.\n" +
                    "Слушателя сохраняют в переменную, а в `awaitClose` снимают через `unregister`.",
            ),
        ),
    ),
)
