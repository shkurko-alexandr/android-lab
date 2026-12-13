package shkurko.lab.coroutines.theory

import shkurko.lab.kit.theorytesting.TheoryContentRules

/** Общие правила карточек (влезает в экран, коды, длина кода…) — из lab-kit/theory-testing. */
class TheoryContentTest : TheoryContentRules() {
    override val theory = coroutinesTheory
    override val lastLesson = 45

    // labkit-047: что с ними делать, решает владелец
    override val knownTallCards = setOf(
        "debug-mode",
        "dispatchers-main-immediate",
        "coroutine-suspended",
        "default-and-io-pool",
        "continuationinterceptor",
        "callbackflow-inside",
        "how-first-and-take-stop-source",
        "operator-is-wrapper",
        "whilesubscribed-5000",
    )
}
