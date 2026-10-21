package shkurko.lab.compose.theory.content.effects

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: три этапа жизни функции → когда стартуют эффекты → Android: события Activity.
 */
val composableLifecycleTopic = TheoryTopic(
    id = "composable-lifecycle",
    title = "Жизненный цикл",
    subtitle = "от входа на экран до ухода",
    about = "Когда функция появляется на экране и уходит с него и в какой момент запускаются эффекты.",
    cards = listOf(
        TheoryCard(
            id = "enter-recompose-leave",
            title = "Вход, recomposition, выход",
            subtitle = "жизнь функции на экране",
            definition = "1. Вход в Composition: создаются `remember`, стартуют эффекты.\n" +
                "2. Recomposition — от нуля до многих раз.\n" +
                "3. Выход: `remember` забыт, эффекты отменены, вызван `onDispose`.\n" +
                "Выход — это `if`, который стал ложным, закрытый экран или удалённый элемент списка.",
            analogy = "Гость на вечеринке: пришёл, общается сколько угодно, ушёл — и место за столом свободно.",
            code = """
                if (showHint) {
                    Hint() // false → Hint выходит,
                }          // его remember забыт
            """.trimIndent(),
        ),
        TheoryCard(
            id = "effects-after-apply",
            title = "Когда запускаются эффекты",
            subtitle = "после того, как UI применён",
            definition = "Эффекты не выполняются во время вызова функции. " +
                "Compose сначала заканчивает recomposition, применяет изменения к дереву " +
                "и только потом запускает эффекты.\n" +
                "Если recomposition отменили, её эффекты не запустятся вовсе.",
            analogy = "Новоселье празднуют после переезда, а не пока несут коробки.",
            code = """
                Text("A")
                LaunchedEffect(Unit) {
                    log("2") // после применения
                }
                log("1")     // во время вызова
            """.trimIndent(),
        ),
        TheoryCard(
            id = "lifecycle-event-effect",
            title = "LifecycleEventEffect",
            subtitle = "Android · события Activity в Compose",
            definition =
                "Жизнь функции и Activity — разные вещи: функция на экране, а приложение может быть в фоне.\n" +
                    "`LifecycleEventEffect(ON_RESUME) { … }` выполнит код на событие Activity " +
                    "или экрана навигации. Для пар начало-конец есть `LifecycleStartEffect` " +
                    "и `LifecycleResumeEffect`.",
            analogy = "Витрина магазина на месте и ночью, а сам магазин закрыт.",
            code = """
                LifecycleEventEffect(
                    Lifecycle.Event.ON_RESUME,
                ) {
                    vm.refresh()
                }
            """.trimIndent(),
        ),
    ),
)
