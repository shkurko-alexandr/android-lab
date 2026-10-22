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
    fun `разбирает все поля, комментарии и пробелы не мешают`() {
        assertEquals(
            UpdateMeta("0.3.0", 1761134400, "a1b2c3d", "abcdef0123", "compose-lab-latest-debug.apk", buildNumber = 126),
            UpdateMeta.parse(text),
        )
    }

    @Test
    fun `без версии, времени, суммы или имени APK — null`() {
        listOf("version=", "buildTime=", "sha256=", "apk=").forEach { key ->
            val broken = text.lines().filterNot { it.startsWith(key) }.joinToString("\n")
            assertNull(UpdateMeta.parse(broken), "без $key")
        }
    }

    @Test
    fun `старый файл без номера сборки — номер 0, а не ошибка`() {
        val old = text.lines().filterNot { it.startsWith("buildNumber") }.joinToString("\n")
        assertEquals(0, UpdateMeta.parse(old)?.buildNumber)
    }

    @Test
    fun `после строки --- — что нового, как в CHANGELOG`() {
        val withNotes = text + "\n---\n### Features\n- Автообновление: при запуске\n  и по тапу на версию.\n"
        assertEquals(
            "### Features\n- Автообновление: при запуске\n  и по тапу на версию.",
            UpdateMeta.parse(withNotes)?.notes,
        )
        assertEquals(126, UpdateMeta.parse(withNotes)?.buildNumber)
    }

    @Test
    fun `без раздела изменений — пустые заметки`() {
        assertEquals("", UpdateMeta.parse(text)?.notes)
    }

    @Test
    fun `заметки для экрана — без разметки, пункты с точкой, перенос строки склеен`() {
        assertEquals(
            "Новое\n• Автообновление: при запуске и по тапу на версию.\n\nИзменения\n• Без тоста.",
            notesText(
                "### Features\n- Автообновление: при запуске\n  и по тапу на версию.\n\n### Changes\n- Без тоста.",
            ),
        )
    }

    @Test
    fun `время не число — null`() {
        assertNull(UpdateMeta.parse(text.replace("1761134400", "вчера")))
    }

    @Test
    fun `HTML вместо файла — null`() {
        assertNull(UpdateMeta.parse("<!DOCTYPE html><title>Google Drive - Virus scan warning</title>"))
    }

    @Test
    fun `sha256 — как у shasum -a 256`() {
        // echo -n abc | shasum -a 256
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256("abc".toByteArray()))
    }
}
