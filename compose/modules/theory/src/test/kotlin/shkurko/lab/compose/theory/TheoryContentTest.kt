package shkurko.lab.compose.theory

import shkurko.lab.kit.theorytesting.TheoryContentRules

/** Общие правила карточек (влезает в экран, коды, длина кода…) — из lab-kit/theory-testing. */
class TheoryContentTest : TheoryContentRules() {
    override val theory = composeTheory
    override val lastLesson = 0 // уроков пока нет: ссылка на любой урок — ошибка

    // labkit-047: что с ними делать, решает владелец
    override val knownTallCards = setOf(
        "unidirectional-data-flow",
        "compose-vs-views",
        "column-row-box",
        "state-collections",
        "skipped-lambda",
        "derived-vs-remember-key",
    )
}
