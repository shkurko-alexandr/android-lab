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
        "search-as-you-type",
        "lifecycle-aware-collection",
        "one-off-events",
        "side-effect-in-update",
        "stale-cache-over-fresh",
        "test-dispatcher-own-clock",
        "endless-collect-in-run-test",
        "turbine-unconsumed-events",
        "limitedparallelism-is-not-lock",
        "launch-when-started",
        "run-blocking-test",
        "test-coroutine-dispatcher",
        "offer-and-poll",
        "broadcast-channel",
        "underscore-state-pair",
        "job-lifecycle",
        "channel-types",
        "sharedflow-buffer",
    )
}
