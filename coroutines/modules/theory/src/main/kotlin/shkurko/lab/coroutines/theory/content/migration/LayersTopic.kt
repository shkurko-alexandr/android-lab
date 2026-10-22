package shkurko.lab.coroutines.theory.content.migration

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Что меняется в каждом слое: data (сеть, база, настройки) → domain (типы, операторы, Subjects) → UI.
 */
val layersTopic = TheoryTopic(
    id = "migration-layers",
    title = "По слоям",
    subtitle = "data, domain и UI: что на что меняется",
    about = "Что на что меняется в каждом слое: data, domain и UI.",
    cards = listOf(
        TheoryCard(
            id = "data-network-and-database",
            title = "Data: сеть и база",
            subtitle = "Retrofit и Room",
            definition = "• Retrofit: Call и Single → `suspend fun`.\n" +
                "• Room: Single, Flowable и LiveData → `suspend fun` и Flow.\n" +
                "Обе библиотеки main-safe. Старые методы держи рядом, пока у них есть клиенты.",
            analogy = "Новый кран на старой трубе: вода та же, открывать удобнее.",
            code = """
                @GET("user") suspend fun user(): User

                @Query("SELECT * FROM item")
                fun items(): Flow<List<Item>>
            """.trimIndent(),
        ),
        TheoryCard(
            id = "data-settings-and-sdk",
            title = "Data: настройки и SDK",
            subtitle = "SharedPreferences → DataStore, колбэки",
            definition = "• SharedPreferences → DataStore: чтение через Flow, main не блокируется.\n" +
                "• Колбэки SDK — один раз обернуть (см. \"Мосты\") и спрятать в репозиторий.",
            analogy = "Шкаф с ящиками вместо кучи на полу: всё на месте и не мешает ходить.",
            code = """
                val dark: Flow<Boolean> = dataStore.data
                    .map { it[DARK_THEME] ?: false }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "domain-rx-types-to-coroutines",
            title = "Domain: типы Rx → корутины",
            subtitle = "Single, Maybe, Completable, Observable",
            definition = "• `Single<T>` → `suspend fun(): T`\n" +
                "• `Maybe<T>` → `suspend fun(): T?`\n" +
                "• `Completable` → `suspend fun()`\n" +
                "• `Observable` / `Flowable<T>` → `Flow<T>`\n" +
                "`onError` → обычное исключение.",
            analogy = "Перевод с языка на язык: слова разные, смысл тот же.",
            code = """
                // было
                fun user(id: Int): Single<User>
                // стало
                suspend fun user(id: Int): User
            """.trimIndent(),
        ),
        TheoryCard(
            id = "domain-rx-operators-to-flow",
            title = "Domain: операторы Rx → Flow",
            subtitle = "шпаргалка",
            definition = "• `map`, `filter` — так же\n" +
                "• `flatMap` → `flatMapMerge`\n" +
                "• `concatMap` → `flatMapConcat`\n" +
                "• `switchMap` → `flatMapLatest`\n" +
                "• `combineLatest` → `combine`\n" +
                "• `subscribeOn` / `observeOn` → `flowOn`\n" +
                "• `doOnNext` → `onEach`",
            analogy = "Словарик туриста: самые нужные фразы на одной странице.",
        ),
        TheoryCard(
            id = "domain-subjects-and-schedulers",
            title = "Domain: Subjects и Schedulers",
            subtitle = "горячие источники и потоки",
            definition = "• BehaviorSubject → MutableStateFlow\n" +
                "• PublishSubject → MutableSharedFlow\n" +
                "• ReplaySubject → `MutableSharedFlow(replay = n)`\n" +
                "• `Schedulers.io` / computation → `Dispatchers.IO` / Default\n" +
                "• `AndroidSchedulers.mainThread` → `Dispatchers.Main`",
            analogy = "Те же должности в новой компании, только названия другие.",
        ),
        TheoryCard(
            id = "ui-livedata-stateflow",
            title = "UI: LiveData → StateFlow",
            subtitle = "ViewModel и экран",
            definition = "ViewModel отдаёт StateFlow<UiState>, экран собирает его через `repeatOnLifecycle` " +
                "или `collectAsStateWithLifecycle`.\n" +
                "По шагам: сначала StateFlow во ViewModel и `asLiveData()` для старого экрана.",
            analogy = "Поменять двигатель, оставив пока старую приборную панель.",
            code = """
                val state: StateFlow<UiState> = …
                // старый экран пока не трогаем
                val stateLive = state.asLiveData()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "ui-subscriptions-and-events",
            title = "UI: подписки и события",
            subtitle = "CompositeDisposable, SingleLiveEvent",
            definition = "• CompositeDisposable и `dispose()` в `onCleared` → `viewModelScope`: отменится сам.\n" +
                "• SingleLiveEvent → событие в UiState со сбросом после показа.",
            analogy = "Автоматический выключатель вместо памятки \"не забудь выключить свет\".",
            code = """
                // было
                disposables += api.load()
                    .subscribe(::show)
                // стало
                viewModelScope.launch {
                    show(api.load())
                }
            """.trimIndent(),
        ),
    ),
)
