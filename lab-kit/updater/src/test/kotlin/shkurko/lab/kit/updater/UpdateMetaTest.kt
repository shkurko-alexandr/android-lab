package shkurko.lab.kit.updater

import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UpdateMetaTest {

    private val text = """
        version=0.3.0
        buildTime=1761134400   # 22.10.2026
        buildNumber=126
        commit=a1b2c3d
        sha256=ABCDEF0123
        apk=compose-lab-latest-debug.apk
    """.trimIndent()

    @Test
    fun parsesAllFieldsIgnoringCommentsAndSpaces() {
        assertEquals(
            UpdateMeta("0.3.0", 1761134400, "a1b2c3d", "abcdef0123", "compose-lab-latest-debug.apk", buildNumber = 126),
            UpdateMeta.parse(text),
        )
    }

    @Test
    fun missingVersionTimeChecksumOrApkNameIsNull() {
        listOf("version=", "buildTime=", "sha256=", "apk=").forEach { key ->
            val broken = text.lines().filterNot { it.startsWith(key) }.joinToString("\n")
            assertNull(UpdateMeta.parse(broken), "без $key")
        }
    }

    @Test
    fun fileWithoutBuildNumberGivesZeroSoNumberIsNotShown() {
        val without = text.lines().filterNot { it.startsWith("buildNumber") }.joinToString("\n")
        assertEquals(0, UpdateMeta.parse(without)?.buildNumber)
    }

    @Test
    fun textAfterSeparatorIsWhatsNewLikeChangelog() {
        val withNotes = text + "\n---\n### Features\n- Автообновление: при запуске\n  и по тапу на версию.\n"
        assertEquals(
            "### Features\n- Автообновление: при запуске\n  и по тапу на версию.",
            UpdateMeta.parse(withNotes)?.notes,
        )
        assertEquals(126, UpdateMeta.parse(withNotes)?.buildNumber)
    }

    @Test
    fun noChangesSectionGivesEmptyNotes() {
        assertEquals("", UpdateMeta.parse(text)?.notes)
    }

    @Test
    fun nonNumericTimeIsNull() {
        assertNull(UpdateMeta.parse(text.replace("1761134400", "вчера")))
    }

    @Test
    fun htmlInsteadOfFileIsNull() {
        assertNull(UpdateMeta.parse("<!DOCTYPE html><title>Google Drive - Virus scan warning</title>"))
    }

    @Test
    fun buildLabelHasNumberAndTimeInPhoneZone() {
        val meta = UpdateMeta.parse(text)!!
        val zone = ZoneId.of("Asia/Yekaterinburg")
        assertEquals("Сборка 126 от 22.10, 17:00", meta.buildLabel(zone))
        assertEquals("Сборка от 22.10, 17:00", meta.copy(buildNumber = 0).buildLabel(zone))
    }
}
