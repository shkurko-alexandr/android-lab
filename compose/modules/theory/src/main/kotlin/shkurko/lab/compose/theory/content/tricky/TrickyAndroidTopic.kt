package shkurko.lab.compose.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Необязательно: тонкости Compose в Android. Каждая карточка — вопрос со свёрнутым ответом.
 */
val trickyAndroidTopic = TheoryTopic(
    id = "tricky-android",
    title = "Android",
    subtitle = "Bundle, поворот, окна",
    about = "Тонкости Compose в Android: Bundle, поворот экрана, окна диалогов.",
    cards = listOf(
        TheoryCard(
            id = "saveable-size-limit",
            title = "Большой rememberSaveable",
            subtitle = "что может пойти не так",
            question = "Можно ли положить в `rememberSaveable` список из тысячи писем?",
            definition = "Не стоит. Он сохраняется в `Bundle` вместе с состоянием Activity, " +
                "а у Bundle лимит около 1 МБ. Превысил — `TransactionTooLargeException` при уходе в фон.\n" +
                "В `rememberSaveable` — мелочи: текст, id, номер вкладки. Данные — в базе или ViewModel.",
            analogy = "Гиря в кармане джинсов: карман порвётся. Он — для ключей и телефона.",
        ),
        TheoryCard(
            id = "recreate-vs-recomposition",
            title = "Поворот — это recomposition?",
            subtitle = "или что-то большее",
            question = "При повороте экрана Compose просто делает recomposition с новыми размерами?",
            definition = "Нет. По умолчанию Activity пересоздаётся: старая Composition уничтожается, " +
                "новая строится с нуля. Поэтому `remember` теряется, а `rememberSaveable` и ViewModel — нет.\n" +
                "С `configChanges` в манифесте Activity не пересоздастся — тогда будет именно recomposition.",
            analogy = "Не переставить мебель, а переехать в такую же квартиру и расставить вещи по описи.",
        ),
        TheoryCard(
            id = "dialog-own-window",
            title = "Dialog — отдельное окно",
            subtitle = "куда пропал fillMaxSize",
            question = "Почему `fillMaxSize()` у контента `Dialog` не растягивает его на весь экран?",
            definition = "`Dialog` открывает отдельное окно, и его ширину по умолчанию ограничивает платформа. " +
                "`fillMaxSize` заполняет это окно, а не экран.\n" +
                "На весь экран — `DialogProperties(usePlatformDefaultWidth = false)`.",
            analogy = "Растянуть картину на всю раму — не то же самое, что на всю стену.",
        ),
    ),
)
