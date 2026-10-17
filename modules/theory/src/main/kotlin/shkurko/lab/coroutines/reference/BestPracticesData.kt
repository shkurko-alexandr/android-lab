package shkurko.lab.coroutines.reference

/** Правило: короткая формулировка, почему так, и пример «плохо / хорошо». */
data class Practice(
    val title: String,
    val why: String,
    val bad: String? = null,
    val good: String? = null,
    val lesson: String? = null,
)

data class PracticeSection(val title: String, val practices: List<Practice>)

val bestPractices: List<PracticeSection> = listOf(
    PracticeSection(
        "Scope и структура",
        listOf(
            Practice(
                "Не используй GlobalScope",
                "Корутина в GlobalScope ни к чему не привязана: её никто не отменит, она утечёт вместе со " +
                    "ссылками на экран. Запускай в scope с жизненным циклом.",
                bad = "GlobalScope.launch { loadData() }",
                good = "viewModelScope.launch { loadData() }",
                lesson = "5",
            ),
            Practice(
                "Не передавай Job() / SupervisorJob() в launch и async",
                "Новый Job в контексте разрывает связь с родителем: корутина перестаёт отменяться вместе с ним.",
                bad = "scope.launch(SupervisorJob()) { … }",
                good = "scope.launch { supervisorScope { … } }",
                lesson = "5, 7",
            ),
            Practice(
                "suspend-функция не оставляет «хвостов»",
                "Когда suspend-функция вернулась, вся её работа закончена. Если внутри нужны параллельные " +
                    "задачи — оберни их в coroutineScope. Если функция запускает работу «в фоне» и сразу " +
                    "возвращается — сделай её расширением CoroutineScope и не помечай suspend.",
                bad = "suspend fun sync() { scope.launch { upload() } } // вернулись, а upload ещё идёт",
                good = "suspend fun sync() = coroutineScope {\n    launch { upload() }\n    launch { download() }\n}",
                lesson = "2, 5",
            ),
            Practice(
                "Параллельно — только явно, через async",
                "Код в корутине последовательный по умолчанию, и это хорошо. Нужен параллелизм — " +
                    "coroutineScope + async + awaitAll.",
                good = "val (user, orders) = coroutineScope {\n    val u = async { api.user() }\n" +
                    "    val o = async { api.orders() }\n    u.await() to o.await()\n}",
                lesson = "2, 8",
            ),
            Practice(
                "Корутины дешёвые, ресурсы — нет",
                "10 000 корутин — нормально. 10 000 одновременных запросов к серверу — нет. " +
                    "Ограничивай параллелизм к внешним ресурсам: Semaphore или limitedParallelism.",
                good = "val gate = Semaphore(3)\nurls.map { async { gate.withPermit { download(it) } } }.awaitAll()",
                lesson = "8",
            ),
        ),
    ),
    PracticeSection(
        "Диспетчеры и потоки",
        listOf(
            Practice(
                "Делай suspend-функции main-safe",
                "Переключение потока — ответственность того, кто знает про блокирующую работу (репозиторий, " +
                    "DAO), а не того, кто вызывает. Тогда ViewModel просто вызывает функцию без withContext.",
                bad = "// во ViewModel\nwithContext(Dispatchers.IO) { repo.readFile() }",
                good = "// в репозитории\nsuspend fun readFile() = withContext(io) { file.readText() }",
                lesson = "4",
            ),
            Practice(
                "Не хардкодь Dispatchers.IO — передавай снаружи",
                "Диспетчер в конструкторе позволяет подставить TestDispatcher и управлять временем в тестах.",
                bad = "class Repo { suspend fun load() = withContext(Dispatchers.IO) { … } }",
                good = "class Repo(private val io: CoroutineDispatcher) {\n" +
                    "    suspend fun load() = withContext(io) { … }\n}",
                lesson = "4, 20",
            ),
            Practice(
                "Блокирующий код — только на IO",
                "Thread.sleep, обычный File/JDBC/OkHttp execute() держат поток. На Default это забирает " +
                    "потоки у вычислений, на Main — фризит UI.",
                lesson = "4",
            ),
            Practice(
                "Не вызывай runBlocking в Android-коде",
                "runBlocking блокирует поток. На main — фриз или deadlock. Его место — main() консольной " +
                    "программы и редкие мосты к синхронному API. В тестах — runTest.",
                lesson = "2",
            ),
            Practice(
                "delay, а не Thread.sleep",
                "delay приостанавливает корутину и отпускает поток. " +
                    "Thread.sleep держит поток и не реагирует на отмену.",
                lesson = "1",
            ),
        ),
    ),
    PracticeSection(
        "Отмена",
        listOf(
            Practice(
                "Не глотай CancellationException",
                "catch (e: Exception) и runCatching ловят и CancellationException. Корутина «забывает», " +
                    "что её отменили, и продолжает работать. Перебрасывай его или лови конкретные типы.",
                bad = "try { api.load() } catch (e: Exception) { showError(e) }",
                good = "try { api.load() }\ncatch (e: CancellationException) { throw e }\n" +
                    "catch (e: IOException) { showError(e) }",
                lesson = "6",
            ),
            Practice(
                "Долгие вычисления проверяют отмену",
                "Отмена кооперативная. Цикл без точек приостановки её не заметит.",
                good = "for (item in bigList) {\n    ensureActive() // или yield()\n    process(item)\n}",
                lesson = "6",
            ),
            Practice(
                "suspend-очистка — в withContext(NonCancellable)",
                "В finally отменённой корутины любой suspend-вызов сразу бросит CancellationException. " +
                    "Если очистке нужно приостанавливаться — оберни её.",
                good = "finally {\n    withContext(NonCancellable) { db.markAborted() }\n}",
                lesson = "6",
            ),
            Practice(
                "Для колбэков — suspendCancellableCoroutine",
                "suspendCoroutine не умеет отменяться: корутина будет ждать колбэк, даже если её отменили.",
                good = "suspendCancellableCoroutine { cont ->\n    val call = api.load { cont.resume(it) }\n" +
                    "    cont.invokeOnCancellation { call.cancel() }\n}",
                lesson = "1",
            ),
            Practice(
                "Таймауты — withTimeout / withTimeoutOrNull",
                "withTimeout бросает TimeoutCancellationException. Его легко принять за обычную отмену. " +
                    "Если таймаут — нормальный исход, удобнее withTimeoutOrNull.",
                lesson = "6",
            ),
        ),
    ),
    PracticeSection(
        "Исключения",
        listOf(
            Practice(
                "Оборачивай в try/catch coroutineScope, а не async",
                "Ошибка в async сразу отменяет родителя, даже если await обёрнут в try. " +
                    "Ловить нужно на границе scope.",
                bad = "val d = async { fail() }\ntry { d.await() } catch (e: Exception) { } // родитель уже отменён",
                good = "try {\n    coroutineScope { async { fail() }.await() }\n} catch (e: IOException) { … }",
                lesson = "7",
            ),
            Practice(
                "CoroutineExceptionHandler — только для логов в корне",
                "Он срабатывает лишь в корневой launch-корутине и не спасает её. Для бизнес-логики — try/catch.",
                lesson = "7",
            ),
        ),
    ),
    PracticeSection(
        "Flow",
        listOf(
            Practice(
                "Наружу — read-only",
                "Изменять состояние должен только владелец. Наружу отдай StateFlow, внутри держи MutableStateFlow.",
                good = "private val _state = MutableStateFlow(UiState())\n" +
                    "val state: StateFlow<UiState> = _state.asStateFlow()",
                lesson = "15",
            ),
            Practice(
                "Поток меняй через flowOn, не через withContext внутри flow { }",
                "emit из другого контекста запрещён (сломает collect). flowOn меняет контекст всего, что ВЫШЕ него.",
                bad = "flow { withContext(IO) { emit(read()) } } // IllegalStateException",
                good = "flow { emit(read()) }.flowOn(io)",
                lesson = "11",
            ),
            Practice(
                "UI-состояние — stateIn(WhileSubscribed(5000))",
                "Источник останавливается через 5 с после ухода подписчиков (экран в фоне), но переживает поворот " +
                    "экрана без перезапуска.",
                good = "val state = repo.items()\n    .map(::toUi)\n" +
                    "    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)",
                lesson = "15",
            ),
            Practice(
                "«Отменить предыдущее» — flatMapLatest / collectLatest",
                "Поиск при вводе текста: новый запрос должен отменять старый, иначе старые ответы перезапишут новые.",
                good = "query.debounce(300).distinctUntilChanged().flatMapLatest { repo.search(it) }",
                lesson = "13, 18",
            ),
            Practice(
                "Один горячий Flow на всех",
                "shareIn/stateIn внутри функции создаёт новый горячий Flow при каждом вызове. Держи его в свойстве.",
                bad = "fun prices() = source.shareIn(scope, SharingStarted.Lazily)",
                good = "val prices = source.shareIn(scope, SharingStarted.Lazily)",
                lesson = "15",
            ),
        ),
    ),
    PracticeSection(
        "Android",
        listOf(
            Practice(
                "Собирай Flow с учётом жизненного цикла",
                "lifecycleScope.launch { flow.collect {} } продолжит работать, когда приложение в фоне.",
                bad = "lifecycleScope.launch { vm.state.collect(::render) }",
                good = "// Compose\nval state by vm.state.collectAsStateWithLifecycle()\n// View\n" +
                    "lifecycleScope.launch {\n" +
                    "    repeatOnLifecycle(Lifecycle.State.STARTED) { vm.state.collect(::render) }\n}",
                lesson = "17",
            ),
            Practice(
                "Корутины запускает ViewModel, слой данных отдаёт suspend и Flow",
                "Репозиторию не нужен свой scope для обычных запросов. Решать, когда запускать и отменять, " +
                    "должен владелец жизненного цикла.",
                lesson = "17, 18",
            ),
            Practice(
                "Работа должна пережить экран → WorkManager или applicationScope",
                "viewModelScope отменится при закрытии экрана. Отправка аналитики или синхронизация — " +
                    "в WorkManager или во внедрённый applicationScope.",
                lesson = "19",
            ),
        ),
    ),
    PracticeSection(
        "Тесты и отладка",
        listOf(
            Practice(
                "runTest + один TestDispatcher на тест",
                "Все тестовые диспетчеры должны делить один testScheduler, иначе виртуальное время разъедется.",
                good = "@JvmField @RegisterExtension\nval main = MainDispatcherExtension()\n\n" +
                    "@Test fun x() = runTest {\n" +
                    "    val repo = Repo(io = StandardTestDispatcher(testScheduler))\n}",
                lesson = "20",
            ),
            Practice(
                "Flow тестируй через Turbine",
                "Проверяет значения по одному и ловит лишние события.",
                good = "vm.state.test {\n    assertEquals(Loading, awaitItem())\n" +
                    "    assertEquals(Data(…), awaitItem())\n}",
                lesson = "20",
            ),
            Practice(
                "Давай корутинам имена",
                "CoroutineName + debug-режим (-Dkotlinx.coroutines.debug) → в логах и отладчике видно, " +
                    "какая корутина что делает. В Android Studio есть вкладка Coroutines в отладчике.",
                good = "scope.launch(CoroutineName(\"sync-photos\")) { … }",
                lesson = "3",
            ),
        ),
    ),
)
