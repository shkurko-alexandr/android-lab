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
 * Урок 35. Ситуация «после поворота экран пуст» → StateFlow → опыт: повторы и затёртое → update → опыт: гонка и
 * update → проверь себя: тот же список.
 */
private val stateFlowLesson = Lesson(
    number = 35,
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
                definition = "ViewModel отдаёт экрану холодный `flow { }` со списком. Повернули телефон — " +
                    "экран подписался заново, и поток пошёл в сеть с начала: секунду экран пустой.\n" +
                    "Нужно что-то, что хранит текущее состояние и сразу отдаёт его новому подписчику.",
                analogy = "Табло на вокзале: подошёл — сразу видишь расписание, не ждёшь объявления.",
            ),
        ),
        Own(
            TheoryCard(
                id = "state-flow-first-look",
                title = "StateFlow",
                subtitle = "поток состояния",
                definition = "`StateFlow` — горячий поток, у которого всегда есть `value`. Новый подписчик " +
                    "сразу получает текущее, потом — изменения.\n" +
                    "Повторы пропускает, быстрые изменения — отдаёт последнее. `collect` по нему не кончается.\n" +
                    "Внутри — `MutableStateFlow`, наружу — `StateFlow` только для чтения.",
                analogy = "Табло показывает последнее: что было между двумя взглядами — не важно.",
                code = """
                    private val _ui = MutableStateFlow(Ui())
                    val ui = _ui.asStateFlow()

                    _ui.value = Ui(loading = true)
                """.trimIndent(),
            ),
        ),
        Experiment(15, "state-flow"),
        Own(
            TheoryCard(
                id = "state-flow-update",
                title = "update",
                subtitle = "менять целым шагом",
                definition = "`_ui.value = _ui.value.copy(…)` — два шага: прочитать и записать. С двух потоков " +
                    "одно изменение затрёт другое (урок 25).\n" +
                    "`_ui.update { it.copy(…) }` записывает, только если значение не поменяли, иначе " +
                    "повторяет блок с новым — как atomic (урок 26).",
                analogy = "Правку в табло принимают, только если оно не обновилось, пока ты писал.",
                code = """
                    _ui.update {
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
                question = "Почему экран не показал новое сообщение?",
                code = """
                    val items = mutableListOf<Msg>()
                    _state.value = items
                    items += msg
                    _state.value = items
                """.trimIndent(),
                definition = "StateFlow пропускает значение, равное текущему, а это тот же самый список.\n" +
                    "Нужна новая копия неизменяемого списка (урок 27): `_state.update { it + msg }`.",
                analogy = "На табло повесили тот же лист с дописанной строкой — никто не заметил замены.",
            ),
        ),
    ),
)

/*
 * Урок 36. Ситуация «тост после поворота и два GPS» → SharedFlow → опыт: поздний подписчик → shareIn и stateIn →
 * опыты: один источник на двоих, WhileSubscribed → проверь себя.
 */
private val sharedFlowLesson = Lesson(
    number = 36,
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
                    "5 с после: поворот экрана его не перезапустит.",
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
                analogy = "Табло, радио и одна трансляция на зал.",
            ),
        ),
    ),
)

/*
 * Урок 37. Ситуация «колбэк зовётся много раз» → callbackFlow и awaitClose → опыт: GPS → без awaitClose → опыт: падает
 * → проверь себя. Мост для одного ответа — урок 22.
 */
private val callbackFlowLesson = Lesson(
    number = 37,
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
                definition = "GPS зовёт слушателя раз в секунду, пока его не снимут. Мост из урока 22 не " +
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
                analogy = "Переехал, а газету всё носят на старый адрес.",
            ),
        ),
    ),
)
