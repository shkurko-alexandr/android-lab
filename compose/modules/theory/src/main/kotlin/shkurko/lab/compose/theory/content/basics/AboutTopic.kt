package shkurko.lab.compose.theory.content.basics

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: что это за приложение → как читать карточки. План разделов — docs/THEORY_PLAN.md.
 */
val aboutTopic = TheoryTopic(
    id = "about",
    title = "О курсе",
    subtitle = "что здесь будет и как читать карточки",
    about = "Что за курс и как читать карточки.",
    cards = listOf(
        TheoryCard(
            id = "compose-lab",
            title = "Compose Lab",
            subtitle = "Jetpack Compose на практике",
            definition = "Jetpack Compose — UI-toolkit Android от Google: экран пишется Kotlin-функциями " +
                "вместо XML и View.\n" +
                "Курс по нему в формате карточек:\n" +
                "• как Compose рисует экран и когда перерисовывает;\n" +
                "• как хранить состояние и не терять его;\n" +
                "• частые ошибки, тесты и производительность.\n" +
                "Каждая карточка отвечает на вопрос \"как это помогает писать и чинить UI\".",
            analogy = "Учебник и лаборатория: прочитал про реакцию — проверь её сам.",
        ),
        TheoryCard(
            id = "how-to-read-cards",
            title = "Как читать карточки",
            subtitle = "одна мысль на экран",
            definition = "Карточка — одна мысль: суть, бытовая аналогия и короткий пример кода.\n" +
                "• Листай тапом по левому или правому краю карточки.\n" +
                "• Непонятно или есть идея — нажми \"Оценить карточку\": отзыв уходит автору.\n" +
                "• \"Каверзные вопросы\" в конце — необязательные, ответ открывается по кнопке.",
            analogy = "Как шпаргалка перед экзаменом: на листке одна тема, всё главное видно сразу.",
            code = """
                @Composable
                fun Greeting(name: String) {
                    Text("Привет, ${'$'}name")
                }
            """.trimIndent(),
        ),
    ),
)
