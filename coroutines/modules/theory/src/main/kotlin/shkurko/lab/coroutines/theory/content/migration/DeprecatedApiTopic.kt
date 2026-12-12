package shkurko.lab.coroutines.theory.content.migration

import shkurko.lab.kit.theory.CodePair
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

/*
 * Старое API, которое встречается в больших проектах. Каждая карточка — «было → стало»: чем старое мешало и что
 * изменится в поведении при замене. Версии сверены с исходниками kotlinx.coroutines 1.11 и lifecycle 2.11.
 */
val deprecatedApiTopic = TheoryTopic(
    id = "deprecated-api",
    title = "Устаревшее API",
    subtitle = "что встретишь в старом коде и чем заменить",
    about = "Что встретишь в старом коде, чем это заменить и что при замене изменится.",
    cards = listOf(
        TheoryCard(
            id = "launch-when-started",
            title = "launchWhenStarted { }",
            subtitle = "теперь repeatOnLifecycle",
            definition = "В фоне `launchWhenStarted` не отменял сбор, а ставил на паузу. Экрана не видно, а " +
                "источник работает: GPS включён и тратит батарею.\n" +
                "`repeatOnLifecycle` в фоне отменяет сбор, а при возврате запускает блок заново. Показ " +
                "диалога в нём повторится — для разовой работы есть `withStarted`.",
            bad = """
                lifecycleScope.launchWhenStarted {
                    vm.route.collect { draw(it) }
                }
            """.trimIndent(),
            good = """
                lifecycleScope.launch {
                    repeatOnLifecycle(STARTED) {
                        vm.route.collect { draw(it) }
                    }
                }
            """.trimIndent(),
            pair = CodePair.Replacement,
            experiments = listOf(
                lessonLink(41, "repeatOnLifecycle: сбор останавливается в фоне"),
            ),
        ),
        TheoryCard(
            id = "run-blocking-test",
            title = "runBlockingTest { }",
            subtitle = "теперь runTest",
            definition = "`runBlockingTest` падал, если код теста уходил на другой поток: не дожидался его. " +
                "`runTest` дожидается.\n" +
                "При замене часть тестов упадёт. Раньше `launch` внутри теста выполнялся сразу, а в " +
                "`runTest` он встаёт в очередь. Перед проверкой очередь надо выполнить: " +
                "`advanceUntilIdle()`.",
            bad = """
                @Test fun sends() = runBlockingTest {
                    launch { chat.send("Привет") }
                    chat.sentCount shouldBe 1
                }
            """.trimIndent(),
            good = """
                @Test fun sends() = runTest {
                    launch { chat.send("Привет") }
                    advanceUntilIdle()
                    chat.sentCount shouldBe 1
                }
            """.trimIndent(),
            pair = CodePair.Replacement,
            experiments = listOf(
                lessonLink(43, "advanceTimeBy и advanceUntilIdle: время двигает тест"),
            ),
        ),
        TheoryCard(
            id = "test-coroutine-dispatcher",
            title = "TestCoroutineDispatcher",
            subtitle = "теперь диспетчеров два",
            definition = "Старый тестовый диспетчер запускал корутину сразу. Теперь выбираешь сам:\n" +
                "• `UnconfinedTestDispatcher` запускает сразу. С ним старые тесты меньше чинить.\n" +
                "• `StandardTestDispatcher` ставит в очередь, как настоящий Main. Он — для новых тестов.",
            bad = """
                val main = TestCoroutineDispatcher()
                Dispatchers.setMain(main)
                // после теста
                main.cleanupTestCoroutines()
            """.trimIndent(),
            good = """
                val main = UnconfinedTestDispatcher()
                Dispatchers.setMain(main)
                // cleanup не нужен
            """.trimIndent(),
            pair = CodePair.Replacement,
            experiments = listOf(
                lessonLink(44, "Порядок запуска на Standard и Unconfined"),
            ),
        ),
        TheoryCard(
            id = "offer-and-poll",
            title = "offer(…) и poll()",
            subtitle = "теперь trySend и tryReceive",
            definition = "`offer` клал значение в канал и отвечал `true` или `false`. Но на закрытом канале он " +
                "мог бросить исключение. Экран закрыли, GPS прислал ещё одну точку — приложение упало.\n" +
                "`trySend` исключений не бросает: об успехе скажет `isSuccess`.\n" +
                "Так же `poll` заменяют на `tryReceive`.",
            bad = """
                callbackFlow {
                    gps.register { offer(it) }
                    awaitClose { gps.unregister() }
                }
            """.trimIndent(),
            good = """
                callbackFlow {
                    gps.register { trySend(it) }
                    awaitClose { gps.unregister() }
                }
            """.trimIndent(),
            pair = CodePair.Replacement,
            experiments = listOf(
                lessonLink(37, "callbackFlow и awaitClose: когда снимается слушатель"),
            ),
        ),
        TheoryCard(
            id = "broadcast-channel",
            title = "BroadcastChannel",
            subtitle = "теперь SharedFlow и StateFlow",
            definition = "`BroadcastChannel` рассылал значение всем подписчикам, когда горячих flow ещё не было. " +
                "Теперь его заменяет `SharedFlow`.\n" +
                "`ConflatedBroadcastChannel` хранил последнее значение — его заменяет `StateFlow`. " +
                "Разница: ему нужно начальное значение, а повтор того же самого он не отдаёт.",
            bad = """
                val theme =
                    ConflatedBroadcastChannel(Theme.Light)
                theme.offer(Theme.Dark)
                theme.asFlow().collect { apply(it) }
            """.trimIndent(),
            good = """
                val theme =
                    MutableStateFlow(Theme.Light)
                theme.value = Theme.Dark
                theme.collect { apply(it) }
            """.trimIndent(),
            pair = CodePair.Replacement,
            experiments = listOf(
                lessonLink(36, "shareIn: один источник на несколько подписчиков"),
            ),
        ),
        TheoryCard(
            id = "underscore-state-pair",
            title = "_state и asStateFlow()",
            subtitle = "не устарело, но есть короче",
            definition = "Состояние меняет ViewModel, экран только читает. Раньше заводили два свойства: " +
                "`_loading` и `loading`.\n" +
                "С Kotlin 2.4 хватает одного: экран видит `StateFlow`, а ViewModel — `MutableStateFlow`.\n" +
                "Старая пара работает, специально переписывать её не нужно.",
            bad = """
                private val _loading =
                    MutableStateFlow(false)
                val loading = _loading.asStateFlow()
                // во ViewModel
                _loading.value = true
            """.trimIndent(),
            good = """
                val loading: StateFlow<Boolean>
                    field = MutableStateFlow(false)
                // во ViewModel
                loading.value = true
            """.trimIndent(),
            pair = CodePair.Replacement,
            experiments = listOf(
                lessonLink(35, "MutableStateFlow внутри, StateFlow наружу"),
            ),
        ),
    ),
)
