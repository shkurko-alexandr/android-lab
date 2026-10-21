package shkurko.lab.compose.theory

import shkurko.lab.compose.theory.content.basics.aboutTopic
import shkurko.lab.compose.theory.content.basics.composableTopic
import shkurko.lab.compose.theory.content.basics.declarativeTopic
import shkurko.lab.compose.theory.content.effects.composableLifecycleTopic
import shkurko.lab.compose.theory.content.effects.effectApiTopic
import shkurko.lab.compose.theory.content.effects.effectCoroutinesTopic
import shkurko.lab.compose.theory.content.layout.layoutInsideTopic
import shkurko.lab.compose.theory.content.layout.layoutsTopic
import shkurko.lab.compose.theory.content.layout.listsTopic
import shkurko.lab.compose.theory.content.layout.modifierTopic
import shkurko.lab.compose.theory.content.migration.interopTopic
import shkurko.lab.compose.theory.content.migration.strategyTopic
import shkurko.lab.compose.theory.content.practices.androidTopic
import shkurko.lab.compose.theory.content.practices.componentApiTopic
import shkurko.lab.compose.theory.content.practices.performanceTopic
import shkurko.lab.compose.theory.content.practices.statePracticesTopic
import shkurko.lab.compose.theory.content.problems.androidMistakesTopic
import shkurko.lab.compose.theory.content.problems.debuggingTopic
import shkurko.lab.compose.theory.content.problems.effectMistakesTopic
import shkurko.lab.compose.theory.content.problems.listMistakesTopic
import shkurko.lab.compose.theory.content.problems.stateMistakesTopic
import shkurko.lab.compose.theory.content.screen.navigationTopic
import shkurko.lab.compose.theory.content.screen.screenStructureTopic
import shkurko.lab.compose.theory.content.state.hoistingTopic
import shkurko.lab.compose.theory.content.state.stateBasicsTopic
import shkurko.lab.compose.theory.content.state.stateInsideTopic
import shkurko.lab.compose.theory.content.styling.animationTopic
import shkurko.lab.compose.theory.content.styling.compositionLocalTopic
import shkurko.lab.compose.theory.content.styling.gesturesCanvasTopic
import shkurko.lab.compose.theory.content.styling.themeTopic
import shkurko.lab.compose.theory.content.testing.testingApproachesTopic
import shkurko.lab.compose.theory.content.testing.testingBasicsTopic
import shkurko.lab.compose.theory.content.tricky.trickyAndroidTopic
import shkurko.lab.compose.theory.content.tricky.trickyRecompositionTopic
import shkurko.lab.compose.theory.content.tricky.trickyStateTopic
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart

/** Теория курса: разделы в порядке изучения, от простого к сложному. План — docs/THEORY_PLAN.md. */
val composeTheory = Theory(
    listOf(
        TheoryPart(
            id = "basics",
            title = "Основы",
            subtitle = "декларативный UI и @Composable",
            about = "С чего начинается Compose: экран как функция от данных и composable-функции.",
            topics = listOf(aboutTopic, declarativeTopic, composableTopic),
        ),
        TheoryPart(
            id = "layout",
            title = "Компоновка",
            subtitle = "Modifier, контейнеры, списки",
            about = "Как разложить элементы на экране: Modifier, контейнеры, списки и как Compose измеряет и рисует.",
            topics = listOf(modifierTopic, layoutsTopic, listsTopic, layoutInsideTopic),
        ),
        TheoryPart(
            id = "state",
            title = "Состояние",
            subtitle = "remember, hoisting, recomposition",
            about = "Состояние — сердце Compose: как хранить данные, кто ими владеет и как Compose " +
                "решает, что перерисовать.",
            topics = listOf(stateBasicsTopic, hoistingTopic, stateInsideTopic),
        ),
        TheoryPart(
            id = "effects",
            title = "Побочные эффекты",
            subtitle = "эффекты, корутины, жизненный цикл",
            about = "Как делать то, что не описание UI: запросы, подписки, корутины, — и не повторять их лишний раз.",
            topics = listOf(effectApiTopic, effectCoroutinesTopic, composableLifecycleTopic),
        ),
        TheoryPart(
            id = "styling",
            title = "Оформление",
            subtitle = "тема, анимации, жесты",
            about = "Как экран выглядит и двигается: тема, CompositionLocal, анимации, жесты и рисование.",
            topics = listOf(themeTopic, compositionLocalTopic, animationTopic, gesturesCanvasTopic),
        ),
        TheoryPart(
            id = "screen",
            title = "Экран и навигация",
            subtitle = "ViewModel, UiState, Navigation 3",
            about = "Как собрать экран приложения целиком и переходить между экранами.",
            topics = listOf(screenStructureTopic, navigationTopic),
        ),
        TheoryPart(
            id = "practices",
            title = "Лучшие практики",
            subtitle = "как применять",
            about = "Рецепты: как писать на Compose так, чтобы код был понятным, а UI — быстрым.",
            topics = listOf(statePracticesTopic, performanceTopic, componentApiTopic, androidTopic),
        ),
        TheoryPart(
            id = "problems",
            title = "Устранение проблем",
            subtitle = "частые ошибки и отладка",
            about = "Частые ошибки в формате \"плохо → так лучше\" и инструменты, чтобы их найти.",
            topics = listOf(
                stateMistakesTopic,
                effectMistakesTopic,
                listMistakesTopic,
                androidMistakesTopic,
                debuggingTopic,
            ),
        ),
        TheoryPart(
            id = "testing",
            title = "Тестирование",
            subtitle = "UI-тесты и что проверять",
            about = "Как проверить UI тестами и что тестировать без UI.",
            topics = listOf(testingBasicsTopic, testingApproachesTopic),
        ),
        TheoryPart(
            id = "migration",
            title = "Миграция",
            subtitle = "переход с View на Compose",
            about = "Как перейти с View на Compose в живом приложении.",
            topics = listOf(strategyTopic, interopTopic),
        ),
        TheoryPart(
            id = "tricky",
            title = "Каверзные вопросы",
            subtitle = "тонкие детали — необязательно",
            about = "Необязательно: тонкие детали для любопытных и для собеседований.",
            topics = listOf(trickyRecompositionTopic, trickyStateTopic, trickyAndroidTopic),
            optional = true,
        ),
    ),
)
