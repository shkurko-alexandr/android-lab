package shkurko.lab.kit.designsystem.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NightPaletteTest {

    @Test
    fun `сохранённый ключ возвращает свою палитру`() {
        NightPalette.entries.forEach { assertEquals(it, NightPalette.fromKey(it.key)) }
    }

    @Test
    fun `нет выбора или неизвестный ключ — янтарь по умолчанию`() {
        assertEquals(NightPalette.Amber, NightPalette.fromKey(null))
        assertEquals(NightPalette.Amber, NightPalette.fromKey("lavender"))
    }

    @Test
    fun `ключи не повторяются — иначе выбор перепутается`() {
        assertEquals(NightPalette.entries.size, NightPalette.entries.map { it.key }.toSet().size)
    }
}
