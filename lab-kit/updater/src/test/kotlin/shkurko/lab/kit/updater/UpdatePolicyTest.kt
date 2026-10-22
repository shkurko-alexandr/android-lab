package shkurko.lab.kit.updater

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UpdatePolicyTest {

    private val minute = 60_000L
    private val start = 1_000_000_000L

    @Test
    fun `на старте — не чаще раза в час`() {
        assertFalse(UpdatePolicy.shouldCheck(nowMs = start + 59 * minute, lastCheckMs = start, manual = false))
        assertTrue(UpdatePolicy.shouldCheck(nowMs = start + 61 * minute, lastCheckMs = start, manual = false))
    }

    @Test
    fun `первая проверка — сразу`() {
        assertTrue(UpdatePolicy.shouldCheck(nowMs = start, lastCheckMs = 0, manual = false))
    }

    @Test
    fun `вручную — всегда, даже через минуту`() {
        assertTrue(UpdatePolicy.shouldCheck(nowMs = start + minute, lastCheckMs = start, manual = true))
    }

    private fun meta(buildTime: Long) = UpdateMeta("0.3.0", buildTime, "abc", "00", "x.apk")

    @Test
    fun `новее — только если собрана позже установленной`() {
        assertTrue(UpdatePolicy.isNewer(meta(200), localBuildTime = 100))
        assertFalse(UpdatePolicy.isNewer(meta(100), localBuildTime = 100))
        // сборка по кабелю свежее выложенной — назад не обновляем
        assertFalse(UpdatePolicy.isNewer(meta(100), localBuildTime = 200))
    }

    @Test
    fun `имя файла метаданных — по курсу и типу сборки`() {
        assertEquals("compose-lab-latest-debug.update", UpdatePolicy.metaName("compose", debug = true))
        assertEquals("coroutines-lab-latest.update", UpdatePolicy.metaName("coroutines", debug = false))
    }
}
