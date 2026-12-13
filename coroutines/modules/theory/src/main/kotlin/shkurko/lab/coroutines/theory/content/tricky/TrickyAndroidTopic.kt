package shkurko.lab.coroutines.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic
import shkurko.lab.kit.theory.lessonLink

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
            id = "whilesubscribed-5000",
            title = "Почему 5000",
            subtitle = "таймаут WhileSubscribed",
            question = "Почему в `stateIn` пишут 5000, а не 0?",
            definition = "При повороте экрана подписчик уходит и через долю секунды возвращается. С 0 источник " +
                "успел бы остановиться и начал бы загрузку заново.\n" +
                "5s — порог ANR: поворот дольше этого — уже зависшее приложение. Это договорённость, а не " +
                "точный расчёт.\n" +
                "Ушли в фон надолго — источник остановится.",
            analogy = "Свет с датчиком движения гаснет не сразу, а через паузу после последнего движения.",
            experiments = listOf(
                lessonLink(41, "Поворот экрана не перезапускает загрузку"),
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
                lessonLink(41, "Сверни приложение: какой сбор остановился, а какой нет"),
            ),
        ),
    ),
)
