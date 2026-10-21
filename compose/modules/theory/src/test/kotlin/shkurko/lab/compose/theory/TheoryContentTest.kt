package shkurko.lab.compose.theory

import shkurko.lab.kit.theory.testing.TheoryContentRules

/** Общие правила карточек (влезает в экран, коды, длина кода…) — из lab-kit/theory-testing. */
class TheoryContentTest : TheoryContentRules() {
    override val theory = composeTheory
    override val lastLesson = 0 // уроков пока нет: ссылка на любой урок — ошибка
}
