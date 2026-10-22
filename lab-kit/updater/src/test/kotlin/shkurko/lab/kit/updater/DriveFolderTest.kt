package shkurko.lab.kit.updater

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DriveFolderTest {

    /** Страница папки CPL, сохранённая curl 2026-10-22 (embeddedfolderview). */
    private val html = javaClass.getResource("/drive-folder.html")!!.readText()

    @Test
    fun `из страницы папки — имена файлов и их id`() {
        assertEquals(
            mapOf(
                "compose-lab-latest.apk" to "1OqLKh4EPKweDnZ3Y8-eGa11Dy34s0H0Y",
                "compose-lab-latest.md" to "1McJygSiqM4MvEZEJG8xMB1ITlIP3WlD7",
            ),
            DriveFolder.parseListing(html),
        )
    }

    @Test
    fun `чужая страница — пустой список, а не падение`() {
        assertEquals(emptyMap<String, String>(), DriveFolder.parseListing("<html>Войдите в аккаунт</html>"))
    }

    @Test
    fun `APK качаем с подтверждением — иначе Диск отдаёт страницу предупреждения`() {
        assertEquals(
            "https://drive.usercontent.google.com/download?id=abc&export=download&confirm=t",
            DriveFolder.downloadUrl("abc"),
        )
    }
}
