package shkurko.lab.kit.shell

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class BuildTimeLabelTest {
    private val zone = ZoneId.of("Asia/Yekaterinburg")

    @Test
    fun showsDateAndTimeInLocalZone() {
        val built = ZonedDateTime.of(2026, 11, 3, 9, 5, 0, 0, zone).toEpochSecond()
        assertEquals("2026.11.03 09:05", buildTimeLabel(built, zone))
    }

    @Test
    fun noTimeForIdeBuild() {
        assertNull(buildTimeLabel(0, zone))
    }

    @Test
    fun buildPlaqueOnlyInDebugWithNumber() {
        val debug = LabBuildInfo(course = "test", versionName = "0.1.0", buildNumber = 646, debug = true)
        assertEquals("сборка 646", buildLabel(debug))
        assertNull(buildLabel(debug.copy(buildNumber = 0)), "сборка из IDE")
        assertNull(buildLabel(debug.copy(debug = false)), "release")
    }
}
