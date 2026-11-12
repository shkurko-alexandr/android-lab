package shkurko.lab.kit.shell

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ConfirmTapTest {
    private var time = 0L
    private val confirm = ConfirmTap(windowMs = 2_000) { time }

    @Test
    fun secondTapWithinWindowConfirms() {
        assertFalse(confirm.tap())
        time = 2_000
        assertTrue(confirm.tap())
    }

    @Test
    fun lateSecondTapArmsAgain() {
        assertFalse(confirm.tap())
        time = 2_001
        assertFalse(confirm.tap(), "опоздал — снова первое нажатие")
        time = 3_000
        assertTrue(confirm.tap())
    }

    @Test
    fun afterConfirmNextTapStartsOver() {
        confirm.tap()
        assertTrue(confirm.tap())
        assertFalse(confirm.tap(), "третье нажатие не сбрасывает ещё раз")
    }
}
