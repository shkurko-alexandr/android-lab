package shkurko.lab.coroutines.theory.content.pitfalls

import shkurko.lab.coroutines.theory.TheoryCard
import shkurko.lab.coroutines.theory.TheoryTopic
import shkurko.lab.coroutines.theory.lesson

/*
 * Ошибки, которые встречаются только в Android: жизненный цикл → события → работа дольше экрана →
 * главный поток → утечки.
 */
val androidMistakesTopic = TheoryTopic(
    id = "mistakes-android",
    title = "Android",
    subtitle = "жизненный цикл, события, главный поток, утечки",
    cards = listOf(
        TheoryCard(
            id = "collect-bez-repeatonlifecycle",
            title = "collect без repeatOnLifecycle",
            subtitle = "Flow собирается в фоне",
            definition = "`launch` { `collect` } в `lifecycleScope` работает до `onDestroy` — и в фоне тоже: " +
                "тратит батарею и обновляет невидимый UI.",
            analogy = "Телевизор, который работает в пустой комнате.",
            bad = """
                lifecycleScope.launch {
                    vm.state.collect(::render)
                }
            """.trimIndent(),
            good = """
                lifecycleScope.launch {
                    repeatOnLifecycle(STARTED) {
                        vm.state.collect(::render)
                    }
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "repeatOnLifecycle: сбор останавливается в фоне"),
            ),
        ),
        TheoryCard(
            id = "sobytiya-cherez-stateflow-ili-sharedflow",
            title = "События через StateFlow или SharedFlow",
            subtitle = "повтор после поворота или потеря",
            definition = "StateFlow хранит последнее: после поворота Snackbar покажется снова. " +
                "SharedFlow без подписчика событие теряет. Надёжно — событие в UiState и сброс после показа.",
            analogy = "Записка на холодильнике: висит, пока её не снимут.",
            bad = """
                val toast = MutableSharedFlow<String>()
            """.trimIndent(),
            good = """
                data class UiState(val message: String?)
                fun onMessageShown() = _state.update {
                    it.copy(message = null)
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "One-shot события: потеря, повтор и надёжный вариант"),
            ),
        ),
        TheoryCard(
            id = "vazhnaya-rabota-v-viewmodelscope",
            title = "Важная работа в viewModelScope",
            subtitle = "отменится при закрытии экрана",
            definition = "`viewModelScope` отменяется в `onCleared`. Отправка файла или оплата, запущенная " +
                "в нём, оборвётся, если пользователь ушёл с экрана.",
            analogy = "Отправить письмо, но уйти с почты до того, как его приняли.",
            bad = """
                fun send() = viewModelScope.launch {
                    api.upload(file)
                }
            """.trimIndent(),
            good = """
                fun send() = WorkManager
                    .getInstance(ctx)
                    .enqueue(uploadRequest)
            """.trimIndent(),
            lessons = listOf(
                lesson(19, "Что выбрать: viewModelScope, applicationScope или WorkManager"),
            ),
        ),
        TheoryCard(
            id = "runblocking-na-main",
            title = "runBlocking на main",
            subtitle = "фриз, ANR или deadlock",
            definition = "`runBlocking` блокирует главный поток до конца корутины: долгая работа — ANR, " +
                "а если внутри нужен Main — deadlock.",
            analogy = "Остановить весь конвейер, чтобы подождать одну деталь.",
            bad = """
                val user = runBlocking { repo.user() }
            """.trimIndent(),
            good = """
                viewModelScope.launch {
                    val user = repo.user()
                }
            """.trimIndent(),
            lessons = listOf(
                lesson(2, "runBlocking на main: таймлайн замирает"),
            ),
        ),
        TheoryCard(
            id = "ssylka-na-view-v-dolgoy-korutine",
            title = "Ссылка на View в долгой корутине",
            subtitle = "утечка Activity",
            definition = "Корутина в долгоживущем scope держит лямбду, а лямбда — View или Activity. " +
                "Экран закрыли, а память не освобождается.",
            analogy = "Уехать из квартиры, а ключи оставить соседу навсегда.",
            bad = """
                appScope.launch {
                    textView.text = repo.load()
                }
            """.trimIndent(),
            good = """
                viewModelScope.launch {
                    _state.value = repo.load()
                } // UI собирает state сам
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "UI только подписывается на состояние ViewModel"),
            ),
        ),
        TheoryCard(
            id = "collect-v-onresume",
            title = "collect в onResume",
            subtitle = "подписчики копятся",
            definition = "Каждый `onResume` запускает ещё один `collect`, а прежние продолжают работать: " +
                "события обрабатываются по нескольку раз.",
            analogy = "Каждый раз, заходя домой, включать ещё одно радио.",
            bad = """
                override fun onResume() {
                    super.onResume()
                    lifecycleScope.launch { collect() }
                }
            """.trimIndent(),
            good = """
                // в onCreate — один раз:
                repeatOnLifecycle(STARTED) { … }
            """.trimIndent(),
            lessons = listOf(
                lesson(17, "repeatOnLifecycle: сбор останавливается в фоне"),
            ),
        ),
    ),
)
