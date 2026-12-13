package shkurko.lab.coroutines.theory

import shkurko.lab.coroutines.theory.content.migration.bridgesTopic
import shkurko.lab.coroutines.theory.content.migration.deprecatedApiTopic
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
import shkurko.lab.coroutines.theory.content.problems.testMistakesTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyAndroidTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyCoroutinesTopic
import shkurko.lab.coroutines.theory.content.tricky.trickyFlowTopic
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryPart

/**
 * «На практике» — книга практик поверх уроков: как применять, чинить и переводить проект на корутины. Понятия
 * объясняют уроки, карточки ссылаются на них («Урок 26»).
 * План — docs/THEORY_PLAN.md; прежние разделы-дубли уроков — в пакете `unused`.
 */
val coroutinesTheory = Theory(
    title = "На практике",
    letter = "П",
    parts = listOf(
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
                testMistakesTopic,
                syncTopic,
                debuggingTopic,
            ),
        ),
        TheoryPart(
            id = "migration",
            title = "Миграция",
            subtitle = "внедрение в существующий проект",
            about = "Как перевести проект на корутины: стратегия, мосты к старому коду, слои, устаревшее API.",
            topics = listOf(
                strategyTopic,
                bridgesTopic,
                layersTopic,
                migrationMistakesTopic,
                deprecatedApiTopic,
            ),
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
