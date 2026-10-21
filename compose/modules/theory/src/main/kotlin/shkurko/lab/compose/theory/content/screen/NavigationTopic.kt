package shkurko.lab.compose.theory.content.screen

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Navigation 3 — рекомендуемая для нового кода; прежняя Navigation Compose — одной карточкой в конце.
 * Порядок: стек экранов → кто его показывает → ключи с аргументами → ViewModel экрана → старый API.
 */
val navigationTopic = TheoryTopic(
    id = "navigation",
    title = "Навигация",
    subtitle = "Navigation 3: стек экранов в твоих руках",
    about = "Навигация между экранами в Navigation 3: стек экранов — обычный список в твоих руках.",
    cards = listOf(
        TheoryCard(
            id = "back-stack",
            title = "Back Stack",
            subtitle = "стек экранов — обычный список",
            definition = "В Navigation 3 стек экранов — список ключей в состоянии: " +
                "`rememberNavBackStack(Inbox)`.\n" +
                "• Перейти — `add`.\n" +
                "• Назад — `removeLastOrNull`.\n" +
                "Стек твой: его можно прочитать, поменять как угодно и проверить в тесте.",
            analogy = "Стопка тарелок: кладёшь сверху и снимаешь сверху.",
            code = """
                val nav = rememberNavBackStack(Inbox)
                // открыть письмо
                nav.add(MailKey(id = "42"))
                // назад
                nav.removeLastOrNull()
            """.trimIndent(),
        ),
        TheoryCard(
            id = "nav-display",
            title = "NavDisplay",
            subtitle = "показывает верх стека",
            definition = "`NavDisplay` показывает экран для верхнего ключа и обрабатывает системный жест \"Назад\". " +
                "`entryProvider` сопоставляет тип ключа и экран.\n" +
                "Это замена `NavHost`: вместо графа маршрутов — правило \"ключ → экран\".",
            analogy = "Табло очереди: показывает номер того, кто сейчас у окна.",
            code = """
                NavDisplay(
                    backStack = nav,
                    onBack = { nav.removeLastOrNull() },
                    entryProvider = entryProvider {
                        entry<MailKey> { Mail(it.id) }
                    },
                )
            """.trimIndent(),
        ),
        TheoryCard(
            id = "nav-keys",
            title = "Ключи экранов",
            subtitle = "аргументы — в самом ключе",
            definition = "Ключ экрана — `@Serializable` класс с интерфейсом `NavKey`. " +
                "Аргументы — его поля: никаких строк-маршрутов и ручного разбора.\n" +
                "Ключи сериализуются, поэтому стек переживает поворот и выгрузку процесса.",
            analogy = "Билет с местом и датой: всё нужное для поездки уже на нём.",
            code = """
                @Serializable
                data object Inbox : NavKey
                @Serializable
                data class MailKey(
                    val id: String,
                ) : NavKey
            """.trimIndent(),
        ),
        TheoryCard(
            id = "nav-viewmodel-scope",
            title = "ViewModel экрана",
            subtitle = "живёт, пока экран в стеке",
            definition = "Чтобы у каждого экрана была своя ViewModel, добавь в `NavDisplay` декоратор " +
                "`rememberViewModelStoreNavEntryDecorator()`.\n" +
                "Тогда `viewModel()` внутри `entry` живёт, пока ключ в стеке, и очищается, когда экран закрыли. " +
                "Аргументы берутся из ключа.",
            analogy = "Номер в гостинице: твой, пока ты заселён; выехал — номер убрали.",
            code = """
                entry<MailKey> { key ->
                    val vm = viewModel {
                        MailVm(key.id)
                    }
                    MailRoute(vm)
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "navigation-compose",
            title = "Navigation Compose",
            subtitle = "прежний API в существующем коде",
            definition = "До Navigation 3 был `NavHost` с `NavController`: стек спрятан в контроллере, " +
                "экраны описаны графом. Такого кода много в живых проектах.\n" +
                "Для нового кода Google рекомендует Navigation 3, для старого есть гайд по миграции.",
            analogy = "Старая и новая схема метро: ездить можно по обеим, но новые линии рисуют на новой.",
            code = """
                NavHost(nav, startDestination = Inbox) {
                    composable<Inbox> { InboxRoute() }
                    composable<Mail> { MailRoute() }
                }
                nav.navigate(Mail(id = "42"))
            """.trimIndent(),
        ),
    ),
)
