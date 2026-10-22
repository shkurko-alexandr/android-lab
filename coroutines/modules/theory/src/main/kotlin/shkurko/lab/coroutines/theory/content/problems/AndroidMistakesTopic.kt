package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lesson

/*
 * Ошибки, которые встречаются только в Android: жизненный цикл → события → работа дольше экрана → главный поток → утечки.
 */
val androidMistakesTopic = TheoryTopic(
    id = "mistakes-android",
    title = "Ошибки: Android",
    subtitle = "жизненный цикл, долгая работа, утечки",
    about = "Ошибки на стыке с Android: жизненный цикл, долгая работа на экране, утечки.",
    cards = listOf(
        TheoryCard(
            id = "collect-without-repeatonlifecycle",
            title = "collect без repeatOnLifecycle",
            subtitle = "Flow собирается в фоне",
            definition = "`launch` { `collect` } в `lifecycleScope` работает и в фоне: тратит батарею " +
                "и обновляет невидимый UI.\n" +
                "В `onResume` хуже: каждый возврат добавляет ещё один сбор.",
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
            id = "important-work-in-viewmodelscope",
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
            id = "view-reference-in-long-coroutine",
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
    ),
)
