package shkurko.lab.coroutines.theory.content.practices

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Порядок: где запускать (viewModelScope, lifecycleScope) → почему именно там (configuration change) →
 * как собирать (lifecycle-aware) → что хранить (UI state, события) → работа вне экрана (WorkManager).
 */
val androidTopic = TheoryTopic(
    id = "practices-android",
    title = "Android",
    subtitle = "ViewModel, жизненный цикл, состояние экрана, фоновая работа",
    about = "Корутины в Android: ViewModel, жизненный цикл, состояние экрана и фоновая работа.",
    cards = listOf(
        TheoryCard(
            id = "viewmodelscope",
            title = "viewModelScope",
            subtitle = "scope ViewModel",
            definition = "Scope ViewModel: SupervisorJob + `Dispatchers.Main.immediate`.\n" +
                "Отменяется в `onCleared()` — когда экран закрыт насовсем, но не при повороте. " +
                "Главное место для корутин экрана.",
            analogy = "Сотрудник на постоянном контракте: переживает ремонт офиса и уходит, когда закрывают отдел.",
            code = """
                class Vm(val repo: Repo) : ViewModel() {
                    fun sync() = viewModelScope.launch {
                        repo.sync()
                    }
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "Поворот экрана: загрузка во ViewModel продолжается"),
            ),
        ),
        TheoryCard(
            id = "lifecyclescope",
            title = "lifecycleScope",
            subtitle = "scope жизненного цикла",
            definition = "Scope Activity или Fragment. Отменяется в `onDestroy` — в том числе при повороте экрана.\n" +
                "Подходит для работы, привязанной к самому UI: анимации, подсказки, диалоги.",
            analogy = "Работник на одну смену: смена закончилась — ушёл, даже если дело не доделал.",
            code = """
                lifecycleScope.launch {
                    delay(2_000)
                    hint.isVisible = false
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "Та же загрузка в lifecycleScope обрывается при повороте"),
            ),
        ),
        TheoryCard(
            id = "configuration-change",
            title = "Configuration Change",
            subtitle = "смена конфигурации",
            definition = "Поворот экрана, смена темы или языка пересоздают Activity: её поля и `lifecycleScope` " +
                "пропадают.\n" +
                "Поэтому загрузку держат во ViewModel, а UI только подписывается на её состояние.",
            analogy = "Переезд в новый кабинет: документы из сейфа (ViewModel) едут с тобой, бумажки со стола — нет.",
            code = """
                // новая Activity → подписались снова
                // и сразу получили последнее состояние,
                // без повторной загрузки
                vm.state.collectAsStateWithLifecycle()
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "Поверни эмулятор во время загрузки и сравни ViewModel с lifecycleScope"),
            ),
        ),
        TheoryCard(
            id = "lifecycle-aware-collection",
            title = "Lifecycle-Aware Collection",
            subtitle = "сбор с учётом жизненного цикла",
            definition = "Собирать Flow, только пока экран виден (STARTED), и останавливать в фоне: экономит " +
                "батарею и не обновляет невидимый UI.\n" +
                "Простой `launch` { `collect` } в `lifecycleScope` продолжает собирать и в фоне.",
            analogy = "Свет с датчиком движения: горит, только пока ты в комнате.",
            code = """
                lifecycleScope.launch {
                    repeatOnLifecycle(STARTED) {
                        vm.state.collect { render(it) }
                    }
                }
                // или collectAsStateWithLifecycle()
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "Сверни приложение: какой сбор остановился, а какой нет"),
            ),
        ),
        TheoryCard(
            id = "statein-whilesubscribed-5000",
            title = "stateIn + WhileSubscribed",
            subtitle = "UI-состояние во ViewModel",
            definition = "Источник работает, пока есть подписчики, и засыпает через 5 с после ухода " +
                "последнего: в фоне батарея цела, а поворот экрана не перезапускает загрузку.",
            analogy = "Свет в коридоре с датчиком: гаснет не сразу, а если долго никого нет.",
            code = """
                val state = repo.items()
                    .map(::toUi)
                    .stateIn(viewModelScope,
                        WhileSubscribed(5_000), Loading)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(15, "WhileSubscribed: источник засыпает после ухода подписчиков"),
                experimentTopic(17, "Поворот экрана не перезапускает загрузку"),
            ),
        ),
        TheoryCard(
            id = "ui-state-udf",
            title = "UI State / UDF",
            subtitle = "однонаправленный поток данных",
            definition = "ViewModel хранит состояние экрана в одном StateFlow<UiState>.\n" +
                "• Данные идут вниз: UI только рисует состояние.\n" +
                "• События идут вверх: UI сообщает о действиях.",
            analogy = "Пульт и телевизор: ты жмёшь кнопку (событие), а картинку меняет сам телевизор (состояние).",
            code = """
                data class UiState(
                    val query: String = "",
                    val items: List<Item> = emptyList(),
                    val loading: Boolean = false,
                )
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "один UiState вместо разрозненных полей"),
                experimentTopic(18, "экран поиска целиком на UDF"),
            ),
        ),
        TheoryCard(
            id = "stateflow-vs-livedata",
            title = "StateFlow vs LiveData",
            subtitle = "что выбрать в новом коде",
            definition = "Оба хранят последнее значение для UI. StateFlow:\n" +
                "• чистый Kotlin — живёт в domain и data, тестируется без Android;\n" +
                "• все операторы Flow; значение есть всегда.\n" +
                "Жизненный цикл учитывает `collectAsStateWithLifecycle`.",
            analogy = "LiveData — розетка только для Android, StateFlow — стандартная вилка для всех.",
            code = """
                // LiveData → StateFlow
                val state: StateFlow<UiState> =
                    _state.asStateFlow()
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "Экран собирает StateFlow через collectAsStateWithLifecycle"),
            ),
        ),
        TheoryCard(
            id = "who-launches-coroutines",
            title = "Кто запускает корутины",
            subtitle = "ViewModel запускает, данные отдают suspend и Flow",
            definition = "Репозиторий и use\u00A0case сами корутины не запускают — они отдают `suspend`-функции и " +
                "Flow.\n" +
                "Запускает ViewModel в `viewModelScope`: закрыли экран — отменилось всё, что для него делалось.",
            analogy = "Кухня готовит по заказу, а заказывает официант — когда гость за столом.",
            code = """
                // Repo: только suspend и Flow
                suspend fun load(): User
                // ViewModel решает, когда:
                viewModelScope.launch {
                    _state.value = repo.load().toUi()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "ViewModel и репозиторий: кто запускает, кто отменяет"),
            ),
        ),
        TheoryCard(
            id = "libraries-already-main-safe",
            title = "Библиотеки уже main-safe",
            subtitle = "Room, Retrofit, DataStore",
            definition = "`suspend`-функции Room, Retrofit и DataStore сами уходят с main-потока.\n" +
                "Оборачивать их в `withContext(IO)` не нужно — это лишнее переключение потоков.\n" +
                "Свой блокирующий код (файлы, старые SDK) — оборачивай.",
            bad = """
                withContext(IO) { api.user(id) }
            """.trimIndent(),
            good = """
                api.user(id) // Retrofit, main-safe
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(4, "Main-safety: кто отвечает за переключение потока"),
            ),
        ),
        TheoryCard(
            id = "one-off-events",
            title = "One-Off Events",
            subtitle = "одноразовые события",
            definition = "Snackbar или переход на экран — это не состояние, а событие.\n" +
                "• Надёжнее всего: держать событие в UiState и сбрасывать после показа.\n" +
                "• `Channel(BUFFERED)` проще: событие ждёт экран в буфере, теряется — только при гибели экрана в " +
                "момент доставки.",
            analogy = "Уведомление о посылке: его должны увидеть ровно один раз — не ноль и не два.",
            code = """
                data class UiState(val error: String?)
                // UI показал ошибку → сообщил ViewModel
                fun errorShown() = _state.update {
                    it.copy(error = null)
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "Ошибка загрузки → Snackbar ровно один раз, даже после поворота"),
            ),
        ),
        TheoryCard(
            id = "workmanager-coroutineworker",
            title = "WorkManager / CoroutineWorker",
            subtitle = "фоновая работа с гарантией",
            definition = "Для работы, которая должна выполниться, даже если приложение закрыли: синхронизация, " +
                "отправка файлов.\n" +
                "CoroutineWorker — Worker с `suspend`-функцией `doWork()`. При сбое система сама перезапустит работу.",
            analogy = "Курьерская служба: отдал посылку — её доставят, даже если ты ушёл домой.",
            code = """
                // class Sync(…) : CoroutineWorker(…)
                override suspend fun doWork(): Result {
                    repo.sync()
                    return Result.success()
                }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(19, "Прогресс и отмена фоновой работы"),
            ),
        ),
        TheoryCard(
            id = "applicationscope",
            title = "applicationScope",
            subtitle = "работа дольше экрана, но не дольше процесса",
            definition = "Короткая работа, которая должна закончиться, даже если экран закрыли " +
                "(сохранить черновик, отправить аналитику).\n" +
                "Scope из Application (SupervisorJob + Default) внедряют туда, где нужен. " +
                "Должна пережить и закрытие приложения — WorkManager.",
            analogy = "Дежурный в офисе: доделает, когда все ушли, но не после закрытия здания.",
            code = """
                val appScope = CoroutineScope(
                    SupervisorJob() + Default
                )
                appScope.launch { drafts.save(text) }
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(19, "Что выбрать: viewModelScope, applicationScope или WorkManager"),
            ),
        ),
    ),
)
