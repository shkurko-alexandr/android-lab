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
 * Урок 34. Ситуация «пусто после поворота» → холодный и горячий flow → StateFlow и stateIn → опыты: два экрана,
 * поворот → проверь себя: код после collect.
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
                    "Горячий flow работает сам по себе, независимо от `collect`: его запускают заранее, " +
                    "например в ViewModel. Источник у него один на всех, а подписчик подключается к тому, что " +
                    "идёт сейчас.\n" +
                    "Поэтому `collect` горячего flow из этого модуля сам не заканчивается: источник работает " +
                    "не для одного подписчика, а для всех. Подписчик уходит, когда отменяют его корутину.",
                analogy = "Холодный flow — видео по запросу: каждый зритель смотрит с начала. Горячий — прямой " +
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
                    "Сделать `StateFlow` из flow репозитория можно оператором `stateIn`. `stateIn` запускает " +
                    "источник в `viewModelScope`, поэтому поворот экрана запрос не повторяет. Последний параметр — " +
                    "значение до первого ответа.\n" +
                    "`Eagerly` — источник стартует сразу и работает, пока жива ViewModel. Другие режимы — позже.",
                code = """
                    // ChatsViewModel
                    val chats = repo.chats().stateIn(
                        viewModelScope,
                        SharingStarted.Eagerly,
                        emptyList(),
                    )
                """.trimIndent(),
            ),
        ),
        Experiment(15, "cold-vs-state"),
        Experiment(15, "state-flow"),
        Own(
            TheoryCard(
                id = "code-after-collect-check",
                title = "Код после collect",
                subtitle = "проверь себя",
                question = "`vm.chats` — `StateFlow`. Почему «готово» не появляется в логе?",
                code = """
                    lifecycleScope.launch {
                        vm.chats.collect { show(it) }
                        log("готово")
                    }
                """.trimIndent(),
                definition = "`StateFlow` — горячий flow, он не завершается, поэтому `collect` не вернёт " +
                    "управление. Код после него не выполнится, пока корутину не отменят.\n" +
                    "Поэтому для каждого горячего flow — свой `launch`, а код после `collect` не пишут.",
            ),
        ),
    ),
)

/*
 * Урок 35. Ситуация «фильтр и лайки» → MutableStateFlow → опыт: тот же список → update → опыт: лайки с четырёх
 * потоков → проверь себя: аналитика в update.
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
                title = "Фильтр и лайки",
                subtitle = "ситуация",
                definition = "Не всё состояние экрана приходит из репозитория. В мессенджере человек включает " +
                    "фильтр «только непрочитанные» и ставит лайк сообщению. Это состояние меняет сама " +
                    "ViewModel, и после поворота экрана оно тоже должно сохраниться.\n" +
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
                definition = "Состояние часто меняют так: читают `value`, делают копию с правкой и " +
                    "записывают обратно. Это два шага. Если состояние меняют сразу несколько корутин, " +
                    "две из них прочитают одно и то же, и одна правка пропадёт — это гонка.\n" +
                    "`update { }` защищает от гонки без замка `Mutex`: он записывает новое значение, только " +
                    "если `value` с момента чтения не поменялся. Если поменялся, `update` читает `value` " +
                    "заново и повторяет блок. Так же работает atomic из урока " +
                    "${lessonNumber("mutex-and-atomic")}.",
                code = """
                    // ChatViewModel
                    _message.update {
                        it.copy(likes = it.likes + 1)
                    }
                """.trimIndent(),
            ),
        ),
        Experiment(15, "state-update"),
        Own(
            TheoryCard(
                id = "analytics-in-update-check",
                title = "Два лайка в аналитике",
                subtitle = "проверь себя",
                question = "Человек поставил один лайк, а аналитика иногда получает два. Почему?",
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
 * Урок 36. Ситуация «удалено дважды и сокет на каждый экран» → SharedFlow → опыт: поздний подписчик → shareIn и
 * WhileSubscribed → опыт: сокет на двоих → проверь себя.
 */
private val sharedFlowLesson = Lesson(
    number = 36,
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
                    "Нужны горячий flow для разовых событий и способ раздать один источник всем подписчикам.",
            ),
        ),
        Own(
            TheoryCard(
                id = "shared-flow-first-look",
                title = "SharedFlow",
                subtitle = "горячий flow событий",
                definition = "`SharedFlow` — горячий flow без текущего значения: событие получают те, кто " +
                    "подписан в момент `emit`. Поэтому новый экран после поворота старое событие не увидит.\n" +
                    "Параметр `replay = 2` запоминает два последних значения и сразу отдаёт их новому " +
                    "подписчику — например, последние сообщения чата.\n" +
                    "Граница: событие без подписчиков пропадёт. Как его сохранить — в следующем модуле.",
                analogy = "Прямой эфир без записи: «удалено» видит тот, кто смотрит сейчас. `replay` — повтор " +
                    "последних минут для тех, кто включил позже.",
                code = """
                    private val _events =
                        MutableSharedFlow<Event>()
                    val events = _events.asSharedFlow()

                    // после удаления, в корутине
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
                    "`SharedFlow`: без `value`, он раздаёт новые значения всем подписчикам. Так у всех " +
                    "экранов одно соединение с сокетом.\n" +
                    "С `Eagerly` сокет работает, пока жива ViewModel, даже когда все экраны закрыты. " +
                    "`WhileSubscribed(5000)` запускает источник с первым подписчиком и останавливает через " +
                    "5s после ухода последнего. 5s хватает, чтобы пережить поворот экрана, поэтому " +
                    "`WhileSubscribed(5000)` ставят и в `stateIn` вместо `Eagerly`.",
                code = """
                    // ChatViewModel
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
                question = "Какой flow взять в ViewModel мессенджера?\n" +
                    "1. список чатов из репозитория;\n" +
                    "2. событие «сообщение удалено»;\n" +
                    "3. один сокет новых сообщений на три экрана.",
                definition = "1. `stateIn`: у списка есть текущее значение, а поворот не перезапустит " +
                    "загрузку.\n" +
                    "2. `SharedFlow` без replay: после поворота «удалено» не покажется ещё раз.\n" +
                    "3. `shareIn` с `WhileSubscribed`: соединение одно на всех и закрывается, когда экраны " +
                    "ушли.",
            ),
        ),
    ),
)

/*
 * Урок 37. Ситуация «колбэк зовётся много раз» → callbackFlow и awaitClose → опыт: геопозиция в чате → без
 * awaitClose → опыт: падает → проверь себя. Мост для одного ответа — урок 22.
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
                definition = "Человек делится в чате своей геопозицией: экран карты показывает, где он " +
                    "сейчас. GPS телефона зовёт слушателя с каждой новой точкой, пока слушателя не снимут.\n" +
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
                    "держит ссылку на слушателя, поэтому слушатель и всё, что он захватил, не освободятся из " +
                    "памяти — это утечка.\n" +
                    "Слушателя сохраняют в переменную, чтобы в `awaitClose` передать тот же объект в " +
                    "`unregister`.",
            ),
        ),
    ),
)
