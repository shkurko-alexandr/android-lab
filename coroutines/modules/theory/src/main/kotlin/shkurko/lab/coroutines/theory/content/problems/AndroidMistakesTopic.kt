package shkurko.lab.coroutines.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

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
            bad = """
                // собирает и в фоне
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
            experiments = listOf(
                experimentTopic(17, "repeatOnLifecycle: сбор останавливается в фоне"),
            ),
        ),
        TheoryCard(
            id = "important-work-in-viewmodelscope",
            title = "Важная работа в viewModelScope",
            subtitle = "отменится при закрытии экрана",
            definition = "`viewModelScope` отменяется в `onCleared`. Отправка файла или оплата, запущенная " +
                "в нём, оборвётся, если пользователь ушёл с экрана.",
            bad = """
                // оборвётся, когда закроют экран
                fun send() = viewModelScope.launch {
                    api.upload(file)
                }
            """.trimIndent(),
            good = """
                fun send() = WorkManager
                    .getInstance(ctx)
                    .enqueue(uploadRequest)
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(19, "Что выбрать: viewModelScope, applicationScope или WorkManager"),
            ),
        ),
        TheoryCard(
            id = "view-reference-in-long-coroutine",
            title = "Ссылка на View в долгой корутине",
            subtitle = "утечка Activity",
            definition = "Корутина в долгоживущем scope держит лямбду, а лямбда — View или Activity. " +
                "Экран закрыли, а память не освобождается.",
            bad = """
                // держит View после закрытия
                appScope.launch {
                    textView.text = repo.load()
                }
            """.trimIndent(),
            good = """
                viewModelScope.launch {
                    _state.value = repo.load()
                } // UI собирает state сам
            """.trimIndent(),
            experiments = listOf(
                experimentTopic(17, "UI только подписывается на состояние ViewModel"),
            ),
        ),
    ),
)
