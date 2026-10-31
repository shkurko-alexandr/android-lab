package shkurko.lab.kit.designsystem.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PluralTest {

    @Test
    fun cardPluralForms() {
        val cases = mapOf(
            1 to "1 карточка",
            2 to "2 карточки",
            4 to "4 карточки",
            5 to "5 карточек",
            11 to "11 карточек",
            12 to "12 карточек",
            14 to "14 карточек",
            21 to "21 карточка",
            22 to "22 карточки",
            25 to "25 карточек",
            111 to "111 карточек",
        )
        cases.forEach { (n, text) -> assertEquals(text, plural(n, "карточка", "карточки", "карточек"), "для $n") }
    }
}
