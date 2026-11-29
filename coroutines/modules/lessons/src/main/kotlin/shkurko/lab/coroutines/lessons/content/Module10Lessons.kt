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
 * Урок 35. Ситуация «тост после поворота и два GPS» → SharedFlow → опыт: поздний подписчик → shareIn и stateIn →
 * опыты: один источник на двоих, WhileSubscribed → проверь себя.
 */
private val sharedFlowLesson = Lesson(
    number = 35,
    id = "shared-flow",
    title = "SharedFlow, stateIn, shareIn",
    question = "Как раздать события и один источник нескольким подписчикам?",
    goal = "выбрать SharedFlow для событий и превратить холодный поток в общий через stateIn или shareIn.",
    introduces = listOf(Concepts.sharedFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "toast-twice-situation",
                title = "Тост дважды",
                subtitle = "ситуация",
                definition = "Событие \"сохранено\" положили в `StateFlow` — после поворота экран подписался " +
                    "заново и снова показал тост.\n" +
                    "А три экрана собирают один холодный поток локации — и GPS запущен трижды.",
                analogy = "Объявление по радио записали на табло — и оно висит, хотя поезд ушёл.",
            ),
        ),
        Own(
            TheoryCard(
                id = "shared-flow-first-look",
                title = "SharedFlow",
                subtitle = "поток событий",
                definition = "`MutableSharedFlow` — горячий поток без текущего значения. `emit` получают те, " +
                    "кто подписан сейчас; кто пришёл позже — не увидит.\n" +
                    "`replay = n` — новый подписчик сразу получит n последних.\n" +
                    "`StateFlow` — для состояния, `SharedFlow` — для событий.",
                analogy = "Радио: слышит тот, кто включил; запись последних новостей — replay.",
            ),
        ),
        Experiment(15, "late-subscriber"),
        Own(
            TheoryCard(
                id = "state-in-share-in-first-look",
                title = "stateIn и shareIn",
                subtitle = "один источник на всех",
                definition = "`shareIn(scope, …)` запускает холодный поток один раз в `scope` и раздаёт его " +
                    "всем подписчикам. `stateIn(scope, …, initial)` — то же, но сразу `StateFlow`.\n" +
                    "`SharingStarted.WhileSubscribed(5000)` — источник работает, пока есть подписчики, и ещё " +
                    "5s после: поворот экрана его не перезапустит.",
                analogy = "Одна трансляция на весь зал вместо телевизора каждому.",
                code = """
                    val ui = repo.feed()
                        .map { Ui(it) }
                        .stateIn(viewModelScope,
                            WhileSubscribed(5000), Ui())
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
                question = "Что взять?\n" +
                    "1. состояние экрана из репозитория;\n" +
                    "2. событие \"показать тост\";\n" +
                    "3. один сокет на три экрана.",
                definition = "1. `stateIn(viewModelScope, WhileSubscribed(5000), начальное)` — есть текущее, " +
                    "поворот не перезапустит.\n" +
                    "2. `SharedFlow` без replay — после поворота тост не повторится.\n" +
                    "3. `shareIn` — один источник на всех.",
            ),
        ),
    ),
)

/*
 * Урок 36. Ситуация «колбэк зовётся много раз» → callbackFlow и awaitClose → опыт: GPS → без awaitClose → опыт: падает
 * → проверь себя. Мост для одного ответа — урок 22.
 */
private val callbackFlowLesson = Lesson(
    number = 36,
    id = "callback-flow",
    title = "callbackFlow",
    question = "Как сделать поток из слушателя, который зовётся много раз?",
    goal = "обернуть слушателя в callbackFlow и снимать его в awaitClose.",
    introduces = listOf(Concepts.callbackFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "many-callbacks-situation",
                title = "Колбэк много раз",
                subtitle = "ситуация",
                definition = "GPS зовёт слушателя раз в секунду, пока его не снимут. Мост из урока " +
                    "${lessonNumber("callback-bridge")} не " +
                    "подходит: продолжить корутину можно только один раз.\n" +
                    "Нужен поток: каждая точка — значение, а когда экран ушёл — слушателя снять.",
                analogy = "Не разовый звонок, а подписка на новости: приходят, пока не отпишешься.",
            ),
        ),
        Own(
            TheoryCard(
                id = "callback-flow-first-look",
                title = "callbackFlow",
                subtitle = "поток из слушателя",
                definition = "Внутри `callbackFlow { }` регистрируют слушателя, а в колбэке зовут " +
                    "`trySend(x)` — колбэк не suspend, ждать он не может.\n" +
                    "`awaitClose { … }` держит поток открытым и выполняется, когда поток кончился или " +
                    "коллектора отменили: тут слушателя снимают.",
                analogy = "Оформил подписку — и сразу оставил адрес, куда прислать отказ.",
                code = """
                    fun locations() = callbackFlow {
                        val l = Listener { trySend(it) }
                        gps.register(l)
                        awaitClose { gps.unregister(l) }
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
                definition = "Без `awaitClose` блок `callbackFlow` кончается сразу, а слушатель остаётся " +
                    "зарегистрированным навсегда. Поэтому `callbackFlow` проверяет и падает с " +
                    "`IllegalStateException`.\n" +
                    "Снять слушателя в `awaitClose` — единственное надёжное место: он выполнится при любом " +
                    "конце потока.",
                analogy = "Подписка без способа отписаться — спам до конца жизни.",
            ),
        ),
        Experiment(16, "no-await-close"),
        Own(
            TheoryCard(
                id = "forgot-unregister-check",
                title = "Забыли снять",
                subtitle = "проверь себя",
                question = "`awaitClose` есть, но пустой. Экран собирает поток и уходит. Что будет?",
                code = """
                    callbackFlow {
                        gps.register { trySend(it) }
                        awaitClose { }
                    }
                """.trimIndent(),
                definition = "Поток закончится, а GPS будет звать слушателя дальше: батарея тратится, а " +
                    "слушатель держит ссылку на поток — и на экран, если его захватили. Утечка.\n" +
                    "В `awaitClose` — `gps.unregister(l)`.",
            ),
        ),
    ),
)
