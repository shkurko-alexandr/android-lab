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
            topics = listOf(aboutTopic, declarativeTopic, composableTopic),
        ),
        TheoryPart(
            id = "layout",
            title = "Компоновка",
            subtitle = "контейнеры, Modifier, списки",
            topics = listOf(layoutsTopic, modifierTopic, listsTopic, layoutInsideTopic),
        ),
        TheoryPart(
            id = "state",
            title = "Состояние",
            subtitle = "remember, hoisting, recomposition",
            topics = listOf(stateBasicsTopic, hoistingTopic, stateInsideTopic),
        ),
        TheoryPart(
            id = "effects",
            title = "Побочные эффекты",
            subtitle = "эффекты, корутины, жизненный цикл",
            topics = listOf(effectApiTopic, effectCoroutinesTopic, composableLifecycleTopic),
        ),
        TheoryPart(
            id = "styling",
            title = "Оформление",
            subtitle = "тема, анимации, жесты",
            topics = listOf(themeTopic, compositionLocalTopic, animationTopic, gesturesCanvasTopic),
        ),
        TheoryPart(
            id = "screen",
            title = "Экран и навигация",
            subtitle = "ViewModel, UiState, Navigation 3",
            topics = listOf(screenStructureTopic, navigationTopic),
        ),
        TheoryPart(
            id = "practices",
            title = "Лучшие практики",
            subtitle = "как применять",
            topics = listOf(statePracticesTopic, performanceTopic, componentApiTopic, androidTopic),
        ),
        TheoryPart(
            id = "problems",
            title = "Устранение проблем",
            subtitle = "частые ошибки и отладка",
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
            topics = listOf(testingBasicsTopic, testingApproachesTopic),
        ),
        TheoryPart(
            id = "migration",
            title = "Миграция",
            subtitle = "переход с View на Compose",
            topics = listOf(strategyTopic, interopTopic),
        ),
        TheoryPart(
            id = "tricky",
            title = "Каверзные вопросы",
            subtitle = "тонкие детали — необязательно",
            topics = listOf(trickyRecompositionTopic, trickyStateTopic, trickyAndroidTopic),
            optional = true,
        ),
    ),
)
