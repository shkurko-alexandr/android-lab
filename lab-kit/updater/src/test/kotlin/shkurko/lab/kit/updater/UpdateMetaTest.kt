package shkurko.lab.kit.updater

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
    fun oldFileWithoutBuildNumberGivesZeroNotError() {
        val old = text.lines().filterNot { it.startsWith("buildNumber") }.joinToString("\n")
        assertEquals(0, UpdateMeta.parse(old)?.buildNumber)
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
    fun screenNotesHaveNoMarkupBulletsAndJoinedLines() {
        assertEquals(
            "Новое\n• Автообновление: при запуске и по тапу на версию.\n\nИзменения\n• Без тоста.",
            notesText(
                "### Features\n- Автообновление: при запуске\n  и по тапу на версию.\n\n### Changes\n- Без тоста.",
            ),
        )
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
    fun sha256MatchesShasum() {
        // echo -n abc | shasum -a 256
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256("abc".toByteArray()))
    }
}
