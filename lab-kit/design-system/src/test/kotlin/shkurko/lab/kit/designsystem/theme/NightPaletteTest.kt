package shkurko.lab.kit.designsystem.theme

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NightPaletteTest {

    @Test
    fun savedKeyReturnsItsPalette() {
        NightPalette.entries.forEach { assertEquals(it, NightPalette.fromKey(it.key)) }
    }

    @Test
    fun noChoiceOrUnknownKeyDefaultsToAmber() {
        assertEquals(NightPalette.Amber, NightPalette.fromKey(null))
        assertEquals(NightPalette.Amber, NightPalette.fromKey("lavender"))
    }

    @Test
    fun keysAreUniqueSoChoicesDoNotMixUp() {
        assertEquals(NightPalette.entries.size, NightPalette.entries.map { it.key }.toSet().size)
    }
}
