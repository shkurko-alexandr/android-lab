package shkurko.lab.coroutines.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.experimentTopic

/*
 * Необязательно: тонкости корутин и Flow в Android. Каждая карточка — вопрос со свёрнутым ответом.
 */
val trickyAndroidTopic = TheoryTopic(
    id = "tricky-android",
    title = "Android",
    subtitle = "жизненный цикл, процесс, Compose",
    about = "Тонкости корутин в Android: жизненный цикл, смерть процесса, Compose.",
    cards = listOf(
        TheoryCard(
            id = "launch-when-started",
            title = "launchWhenStarted",
            subtitle = "почему устарел",
            question = "Почему `lifecycleScope.launchWhenStarted { flow.collect { } }` объявили устаревшим?",
            definition = "В фоне он не отменяет корутину, а только приостанавливает. Подписка остаётся: " +
                "источник работает, данные копятся, GPS или сокет держатся открытыми.\n" +
                "`repeatOnLifecycle(STARTED)` отменяет сбор при уходе в фон и запускает заново при возврате.",
            analogy = "Поставить фильм на паузу вместо выключения: экран тёмный, а приставка греется.",
            experiments = listOf(
                experimentTopic(17, "repeatOnLifecycle: сбор останавливается в фоне"),
            ),
        ),
        TheoryCard(
            id = "whilesubscribed-5000",
            title = "Почему 5000",
            subtitle = "таймаут WhileSubscribed",
            question = "Почему в `stateIn` обычно пишут `WhileSubscribed(5000)`, а не 0?",
            definition = "`WhileSubscribed` — режим `SharingStarted` для `stateIn`/`shareIn`: источник работает, " +
                "пока есть подписчики, и ещё N мс после ухода последнего.\n" +
                "Поворот экрана пересоздаёт Activity: подписчик уходит и через долю секунды возвращается.\n" +
                "С 0 источник остановится и перезапустит загрузку. 5 секунд с запасом переживают поворот, " +
                "а при настоящем уходе в фон источник всё равно уснёт.",
            analogy = "Свет на лестнице гаснет не сразу: вышел за почтой — а ещё светло.",
            experiments = listOf(
                experimentTopic(17, "Поворот экрана не перезапускает загрузку"),
            ),
        ),
        TheoryCard(
            id = "process-death",
            title = "Смерть процесса",
            subtitle = "что станет с viewModelScope",
            question = "Приложение в фоне, и система убила процесс. Что стало с корутиной в `viewModelScope`?",
            definition = "Её больше нет — вместе с процессом и ViewModel. Ни `onCleared`, ни `finally` " +
                "при этом не выполнятся.\n" +
                "При возврате ViewModel создаётся заново: состояние восстанавливай из SavedStateHandle или базы. " +
                "Работа, которая обязана завершиться, — в WorkManager.",
            analogy = "Отключили электричество: документ без автосохранения пропал.",
        ),
        TheoryCard(
            id = "collect-as-state-with-lifecycle",
            title = "collectAsState",
            subtitle = "Compose и жизненный цикл",
            question = "`collectAsState()` или `collectAsStateWithLifecycle()` — в чём разница?",
            definition = "`collectAsState` собирает, пока Composable в композиции, — даже когда приложение " +
                "свёрнуто.\n" +
                "`collectAsStateWithLifecycle` останавливает сбор ниже STARTED: в фоне источник с " +
                "`WhileSubscribed` засыпает. Для Android-экранов — второй вариант.",
            analogy = "Умный кран: перекрывает воду, когда никого нет дома.",
            experiments = listOf(
                experimentTopic(17, "Сверни приложение: какой сбор остановился, а какой нет"),
            ),
        ),
    ),
)
