package shkurko.lab.compose.theory.content.migration

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: с чего начать → как переводить старый экран → общая тема → навигация.
 */
val strategyTopic = TheoryTopic(
    id = "strategy",
    title = "Стратегия",
    subtitle = "переход с View по шагам",
    about = "Как переводить приложение с View на Compose по шагам, не переписывая всё сразу.",
    cards = listOf(
        TheoryCard(
            id = "new-screens-first",
            title = "Сначала новые экраны",
            subtitle = "не переписывать всё сразу",
            definition = "Переписать всё приложение разом — долго и рискованно. Обычный путь:\n" +
                "1. Новые экраны — сразу на Compose.\n" +
                "2. Старые — когда их всё равно меняют.\n" +
                "3. Общие компоненты — по мере надобности.\n" +
                "Приложение долго живёт смешанным, и это нормально.",
            analogy = "Ремонт по комнате, а не снос дома: жить в нём можно всё время.",
        ),
        TheoryCard(
            id = "leaf-components-first",
            title = "Снизу вверх",
            subtitle = "от мелких компонентов к экрану",
            definition = "На старом экране начинай с листьев дерева: кнопка, карточка, элемент списка. " +
                "Потом — целые блоки, в конце — весь экран.\n" +
                "Каждый шаг маленький: его легко проверить и откатить.",
            analogy = "Менять паркет по дощечке, а не снимать весь пол.",
            code = """
                // в старом Fragment
                binding.rating.setContent {
                    AppTheme { RatingBar(stars) }
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "one-theme-source",
            title = "Одна тема",
            subtitle = "XML и Compose выглядят одинаково",
            definition = "В смешанном приложении две темы: XML для View и `MaterialTheme` для Compose. " +
                "Если цвета заданы в двух местах, они разойдутся.\n" +
                "Заведи цвета и шрифты один раз и строй из них обе темы. " +
                "Когда View почти не останется, главной станет Compose-тема.",
            analogy = "Один брендбук и для сайта, и для бумажных листовок.",
            code = """
                // цвета — из тех же ресурсов, что у XML
                val brand = colorResource(R.color.brand)
                MaterialTheme(
                    lightColorScheme(primary = brand),
                ) { content() }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "mixed-navigation",
            title = "Навигация в смешанном приложении",
            subtitle = "Fragment и Compose рядом",
            definition = "Пока экраны разные, навигацию оставь как есть: новый экран — Fragment с Compose внутри.\n" +
                "Когда на Compose переедет большинство экранов, переходи на Navigation 3 целиком. " +
                "Переписывать навигацию первой — частая ошибка: она задевает всё сразу.",
            analogy = "Пересаживаться на новый поезд на станции, а не на ходу.",
            code = """
                class ProfileFragment : Fragment() {
                    override fun onCreateView(…) =
                        content { ProfileRoute() }
                }
            """.trimIndent(),
        ),
    ),
)
