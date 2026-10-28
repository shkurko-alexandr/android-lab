package shkurko.lab.kit.designsystem.component

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PageTapTest {

    @Test
    fun leftThirdGoesBackRestGoesForwardWithoutDeadZone() {
        assertEquals(PageTap.Back, pageTap(0.32f, page = 2, lastPage = 5))
        assertEquals(PageTap.Next, pageTap(0.34f, page = 2, lastPage = 5))
    }

    @Test
    fun startScreenIgnoresLeftThirdAndStartsOnTheRest() {
        assertEquals(PageTap.None, pageTap(0.1f, page = 0, lastPage = 5))
        assertEquals(PageTap.Start, pageTap(0.9f, page = 0, lastPage = 5))
    }

    @Test
    fun forwardOnLastPageFinishesTopic() {
        assertEquals(PageTap.Finish, pageTap(0.5f, page = 5, lastPage = 5))
        assertEquals(PageTap.Back, pageTap(0.1f, page = 5, lastPage = 5))
    }
}
