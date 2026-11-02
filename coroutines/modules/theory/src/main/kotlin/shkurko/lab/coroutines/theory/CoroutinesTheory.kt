package shkurko.lab.coroutines.theory

import shkurko.lab.coroutines.theory.content.basics.aboutTopic
import shkurko.lab.coroutines.theory.content.basics.introTopic
import shkurko.lab.coroutines.theory.content.basics.threadProblemsTopic
import shkurko.lab.coroutines.theory.content.basics.threadsTopic
import shkurko.lab.coroutines.theory.content.coroutines.cancellationTopic
import shkurko.lab.coroutines.theory.content.coroutines.coroutinesBasicsTopic
import shkurko.lab.coroutines.theory.content.coroutines.coroutinesDownsidesTopic
import shkurko.lab.coroutines.theory.content.coroutines.coroutinesInsideTopic
import shkurko.lab.coroutines.theory.content.flow.flowBasicsTopic
import shkurko.lab.coroutines.theory.content.flow.flowInsideTopic
import shkurko.lab.coroutines.theory.content.flow.flowOperatorsTopic
import shkurko.lab.coroutines.theory.content.flow.hotFlowTopic
import shkurko.lab.coroutines.theory.content.migration.bridgesTopic
import shkurko.lab.coroutines.theory.content.migration.layersTopic
import shkurko.lab.coroutines.theory.content.migration.migrationMistakesTopic
import shkurko.lab.coroutines.theory.content.migration.strategyTopic
import shkurko.lab.coroutines.theory.content.practices.androidTopic
import shkurko.lab.coroutines.theory.content.practices.coroutinesPracticesTopic
import shkurko.lab.coroutines.theory.content.practices.flowPracticesTopic
import shkurko.lab.coroutines.theory.content.problems.androidMistakesTopic
import shkurko.lab.coroutines.theory.content.problems.coroutinesMistakesTopic
import shkurko.lab.coroutines.theory.content.problems.debuggingTopic
import shkurko.lab.coroutines.theory.content.problems.flowMistakesTopic
import shkurko.lab.coroutines.theory.content.problems.syncTopic
import shkurko.lab.coroutines.theory.content.testing.testingFlowTopic
import shkurko.lab.coroutines.theory.content.testing.testingTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyAndroidTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyCoroutinesTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyFlowTopic
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart

/** Теория курса: разделы в порядке изучения, от простого к сложному. План — docs/THEORY_PLAN.md. */
val coroutinesTheory = Theory(
    listOf(
        TheoryPart(
            id = "basics",
            title = "Основы",
            subtitle = "многопоточность: ликбез",
            about = "Как устроено приложение и ликбез по многопоточности: потоки, главный поток и что ломается, " +
                "когда потоков несколько.",
            topics = listOf(aboutTopic, introTopic, threadsTopic, threadProblemsTopic),
        ),
        TheoryPart(
            id = "coroutines",
            title = "Корутины",
            subtitle = "suspend, scope, отмена, ошибки",
            about = "Корутины от инструментов до устройства: как запускать, отменять, " +
                "ловить ошибки и чем за это платить.",
            topics = listOf(coroutinesBasicsTopic, cancellationTopic, coroutinesInsideTopic, coroutinesDownsidesTopic),
        ),
        TheoryPart(
            id = "flow",
            title = "Flow",
            subtitle = "потоки значений",
            about = "Потоки значений: холодные и горячие, операторы для реальных задач и как всё устроено внутри.",
            topics = listOf(flowBasicsTopic, flowOperatorsTopic, hotFlowTopic, flowInsideTopic),
        ),
        TheoryPart(
            id = "practices",
            title = "Лучшие практики",
            subtitle = "как применять",
            about = "Рецепты: как писать на корутинах и Flow так, чтобы код был понятным и не тёк.",
            topics = listOf(coroutinesPracticesTopic, flowPracticesTopic, androidTopic),
        ),
        TheoryPart(
            id = "problems",
            title = "Устранение проблем",
            subtitle = "частые ошибки, гонки, отладка",
            about = "Частые ошибки в формате \"плохо → так лучше\", синхронизация общих данных и отладка.",
            topics = listOf(
                coroutinesMistakesTopic,
                flowMistakesTopic,
                androidMistakesTopic,
                syncTopic,
                debuggingTopic,
            ),
        ),
        TheoryPart(
            id = "testing",
            title = "Тестирование",
            subtitle = "проверка кодом",
            about = "Как проверить асинхронный код тестами — быстро и без sleep.",
            topics = listOf(testingTopic, testingFlowTopic),
        ),
        TheoryPart(
            id = "migration",
            title = "Миграция",
            subtitle = "внедрение в существующий проект",
            about = "Как перевести существующий проект на корутины: стратегия, мосты к старому коду, слои.",
            topics = listOf(strategyTopic, bridgesTopic, layersTopic, migrationMistakesTopic),
        ),
        TheoryPart(
            id = "tricky",
            title = "Каверзные вопросы",
            subtitle = "тонкие детали — необязательно",
            about = "Необязательно: тонкие детали для любопытных и для собеседований.",
            topics = listOf(trickyCoroutinesTopic, trickyFlowTopic, trickyAndroidTopic),
            optional = true,
        ),
    ),
)
