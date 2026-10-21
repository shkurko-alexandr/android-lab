package shkurko.lab.coroutines.theory

import shkurko.lab.kit.theory.testing.TheoryContentRules

/** Общие правила карточек (влезает в экран, коды, длина кода…) — из lab-kit/theory-testing. */
class TheoryContentTest : TheoryContentRules() {
    override val theory = coroutinesTheory
    override val lastLesson = 21
}
