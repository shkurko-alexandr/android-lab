package shkurko.lab.kit.designsystem.menu

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OverflowMenuTest {

    @Test
    fun lightThemeWithoutResetHasNoMenu() {
        assertFalse(hasOverflowMenu(darkTheme = false, resetLabel = null))
    }

    @Test
    fun nightPaletteOrResetAloneIsEnoughForMenu() {
        assertTrue(hasOverflowMenu(darkTheme = true, resetLabel = null))
        assertTrue(hasOverflowMenu(darkTheme = false, resetLabel = "Сбросить прогресс темы"))
    }
}
