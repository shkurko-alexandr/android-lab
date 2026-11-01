package shkurko.lab.kit.designsystem.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PageMoveTest {

    @Test
    fun leftThirdGoesBackRestGoesForwardWithoutDeadZone() {
        assertFalse(isForwardTap(0.32f))
        assertTrue(isForwardTap(0.34f))
    }

    @Test
    fun forwardOnStartScreenOpensFirstPageNotReadingPlace() {
        assertEquals(PageMove.NextPage, pageMove(forward = true, page = 0, lastPage = 5))
    }

    @Test
    fun backOnStartScreenGoesToPreviousTopic() {
        assertEquals(PageMove.PreviousTopic, pageMove(forward = false, page = 0, lastPage = 5))
    }

    @Test
    fun backFromFirstPageGoesToStartScreen() {
        assertEquals(PageMove.PreviousPage, pageMove(forward = false, page = 1, lastPage = 5))
    }

    @Test
    fun forwardOnLastPageGoesToNextTopic() {
        assertEquals(PageMove.NextTopic, pageMove(forward = true, page = 5, lastPage = 5))
        assertEquals(PageMove.PreviousPage, pageMove(forward = false, page = 5, lastPage = 5))
    }
}
