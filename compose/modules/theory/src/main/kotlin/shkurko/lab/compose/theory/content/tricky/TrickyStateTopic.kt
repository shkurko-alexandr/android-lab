package shkurko.lab.compose.theory.content.tricky

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Необязательно: тонкости State. Каждая карточка — вопрос со свёрнутым ответом.
 */
val trickyStateTopic = TheoryTopic(
    id = "tricky-state",
    title = "State",
    subtitle = "потоки, derivedStateOf, equals",
    about = "Тонкости State: потоки, derivedStateOf и equals.",
    cards = listOf(
        TheoryCard(
            id = "state-from-background",
            title = "State из фонового потока",
            subtitle = "можно ли",
            question = "Можно ли записать в `mutableStateOf` из корутины на `Dispatchers.Default`?",
            definition = "Можно: Snapshot потокобезопасен, и Compose подхватит изменение на следующем кадре. " +
                "Но запись из нескольких потоков сразу — гонка: одно из изменений потеряется.\n" +
                "Надёжнее держать UI-состояние в `StateFlow` во ViewModel и менять через `update { }`.",
            analogy = "Записку на доску может повесить кто угодно, но двое одновременно закроют записки друг друга.",
        ),
        TheoryCard(
            id = "derived-vs-remember-key",
            title = "derivedStateOf от параметра",
            subtitle = "почему не обновляется",
            question = "`a` — обычный параметр функции. Чем отличаются эти две строки?",
            code = """
                val x = remember(a) { a * 2 }
                val y by remember {
                    derivedStateOf { a * 2 }
                }
            """.trimIndent(),
            definition = "`derivedStateOf` следит только за чтением State. Обычный параметр он не видит: " +
                "`y` посчитается один раз и больше не обновится.\n" +
                "Для параметров — `remember(a)`. `derivedStateOf` — когда вход сам State и меняется чаще результата.",
            analogy = "Подписка на рассылку работает, только если источник умеет рассылать.",
        ),
        TheoryCard(
            id = "equals-and-skipping",
            title = "equals всегда true",
            subtitle = "сломанный пропуск",
            question = "У стабильного класса `equals` всегда возвращает `true`. " +
                "Что будет с функцией, которая его получает?",
            definition = "Compose решит, что параметр не менялся, и пропустит функцию — " +
                "новые данные не появятся на экране.\n" +
                "Пропуск доверяет `equals`. `@Stable` и `@Immutable` — обещание, что `equals` честный. " +
                "Нарушил его — получил устаревший UI.",
            analogy = "Охранник, которому велели пропускать всех со словом \"свой\".",
        ),
    ),
)
