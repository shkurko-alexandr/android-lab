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
 * Урок 34. Ситуация «после поворота экран пуст» → stateIn и StateFlow → опыт: поворот экрана → MutableStateFlow для
 * своего состояния → update → опыт: лайки с четырёх потоков → проверь себя: тот же список.
 */
private val stateFlowLesson = Lesson(
    number = 34,
    id = "state-flow",
    title = "StateFlow",
    question = "Как держать в ViewModel последнее состояние экрана, чтобы после поворота не грузить его заново?",
    goal = "превратить flow репозитория в StateFlow через stateIn и менять своё состояние через update.",
    introduces = listOf(Concepts.stateFlow),
    steps = listOf(
        Own(
            TheoryCard(
                id = "empty-after-rotation-situation",
                title = "Пусто после поворота",
                subtitle = "ситуация",
                definition = "Мессенджер: репозиторий отдаёт список чатов flow `chats()`, ViewModel передаёт " +
                    "его экрану как есть. Повернули телефон — Android пересоздал экран, новый экран снова " +
                    "вызвал `collect`. Холодный flow начинает работу заново на каждый `collect`, поэтому " +
                    "запрос ушёл в сеть ещё раз. Секунду экран пустой, а сервер получил лишний запрос.\n" +
                    "Нужно, чтобы ViewModel держала последний список у себя, а новый экран сразу его получал.",
                code = """
                    // ViewModel
                    val chats = repo.chats()

                    // экран: каждый collect — запрос
                    vm.chats.collect { show(it) }
                """.trimIndent(),
            ),
        ),
        Own(
            TheoryCard(
                id = "state-flow-first-look",
                title = "stateIn(…) и StateFlow",
                subtitle = "flow с текущим значением",
                definition = "`stateIn` превращает flow репозитория в `StateFlow` — flow с текущим значением " +
                    "`value`. Источник работает в `viewModelScope` один на всех, а не на каждый `collect`. " +
                    "Поэтому новый экран после поворота сразу получает `value`, и запрос не повторяется.\n" +
                    "Такой flow называют горячим. `StateFlow` никогда не завершается, поэтому `collect` по " +
                    "нему останавливают отменой корутины экрана.\n" +
                    "Второй параметр `stateIn` — когда источнику работать. `WhileSubscribed(5000)` держит " +
                    "его, пока экран подписан, и ещё 5000ms после ухода: поворот экрана занимает меньше. " +
                    "Третий параметр — значение до первого ответа.",
                code = """
                    val chats = repo.chats().stateIn(
                        viewModelScope,
                        WhileSubscribed(5000),
                        emptyList(),
                    )
                """.trimIndent(),
            ),
        ),
        Experiment(15, "state-flow"),
        Own(
            TheoryCard(
                id = "mutable-state-flow",
                title = "MutableStateFlow",
                subtitle = "своё состояние ViewModel",
                definition = "Не всё состояние приходит из репозитория. Фильтр «только непрочитанные» или " +
                    "черновик сообщения меняет сама ViewModel. Для такого состояния берут " +
                    "`MutableStateFlow` и записывают новое значение в `value`.\n" +
                    "Экрану отдают `asStateFlow()` — только чтение, чтобы состояние менялось в одном месте.\n" +
                    "Значение, равное текущему, `StateFlow` второй раз не отдаёт: экран не перерисует то же " +
                    "самое.",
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
        Own(
            TheoryCard(
                id = "state-flow-update",
                title = "update { }",
                subtitle = "прочитать и записать одним шагом",
                definition = "Состояние часто меняют так: читают `value`, делают копию с правкой и " +
                    "записывают обратно. Это два шага. Если состояние меняют корутины на разных потоках, " +
                    "две из них прочитают одно и то же, и одна правка пропадёт — это гонка.\n" +
                    "`update { }` защищает от гонки без замка `Mutex`: он записывает новое значение, только " +
                    "если `value` с момента чтения не поменялся. Если поменялся, `update` читает `value` " +
                    "заново и повторяет блок. Так же работает atomic из урока " +
                    "${lessonNumber("mutex-and-atomic")}.\n" +
                    "Блок может выполниться несколько раз, поэтому в нём только вычисление нового значения, " +
                    "без запросов в сеть.",
                code = """
                    // _message: MutableStateFlow<Message>
                    _message.update {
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
                    // _state: MutableStateFlow<List<Msg>>
                    val items = mutableListOf<Msg>()
                    _state.value = items
                    // пришло новое сообщение
                    items += msg
                    _state.value = items
                """.trimIndent(),
                definition = "`StateFlow` не отдаёт значение, равное текущему. Второй раз в `value` кладут " +
                    "тот же самый объект `items`, что уже там лежит, только изменённый на месте. Сравнивать " +
                    "его не с чем — это одно и то же, поэтому экран нового значения не получит.\n" +
                    "Нужен новый список на каждое изменение. В `StateFlow` хранят неизменяемый `List`, а " +
                    "сообщение добавляют копией: `update { it + msg }`.",
            ),
        ),
    ),
)

/*
 * Урок 35. Ситуация «удалено дважды и сокет на каждый экран» → SharedFlow → опыт: поздний подписчик → shareIn →
 * опыт: сокет на двоих → проверь себя.
 */
private val sharedFlowLesson = Lesson(
    number = 35,
    id = "shared-flow",
    title = "SharedFlow и shareIn",
    question = "Как раздать события и один источник нескольким подписчикам?",
    goal = "выбрать SharedFlow для событий и раздать один источник всем через shareIn.",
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
                code = """
                    private val _events =
                        MutableSharedFlow<Event>()
                    val events = _events.asSharedFlow()

                    // после удаления, в корутине ViewModel
                    _events.emit(Event.Deleted)
                """.trimIndent(),
            ),
        ),
        Experiment(15, "late-subscriber"),
        Own(
            TheoryCard(
                id = "state-in-share-in-first-look",
                title = "shareIn(…)",
                subtitle = "один источник на всех",
                definition = "`shareIn` делает из холодного flow горячий, как `stateIn`, но возвращает " +
                    "`SharedFlow`: без `value` и начального значения, он просто раздаёт новые значения всем " +
                    "подписчикам. Так у всех экранов одно соединение с сокетом.\n" +
                    "`WhileSubscribed(5000)` запускает источник с первым подписчиком и останавливает через " +
                    "5s после ухода последнего. Новый подписчик после остановки запустит источник заново.",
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
                id = "state-or-shared-check",
                title = "Состояние или событие",
                subtitle = "проверь себя",
                question = "Что взять в ViewModel мессенджера?\n" +
                    "1. список чатов из репозитория;\n" +
                    "2. событие «сообщение удалено»;\n" +
                    "3. один сокет новых сообщений на три экрана.",
                definition = "1. `stateIn`: у списка есть текущее значение, а поворот не перезапустит " +
                    "загрузку.\n" +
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
