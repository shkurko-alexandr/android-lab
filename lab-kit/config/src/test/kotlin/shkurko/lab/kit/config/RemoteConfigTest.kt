package shkurko.lab.kit.config

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class RemoteConfigTest {

    @TempDir
    lateinit var dir: File

    private val cache get() = File(dir, "config.json")

    /** Папка Диска: страница списка с config.json и сам файл с текстом [config]. */
    private fun drive(config: String, listed: Boolean = true): suspend (String) -> ByteArray = { url ->
        when (url) {
            DriveFolder.listingUrl("folder") ->
                (if (listed) """<div id="entry-cfg1"><div class="flip-entry-title">config.json</div>""" else "")
                    .toByteArray()

            DriveFolder.downloadUrl("cfg1") -> config.toByteArray()

            else -> throw IOException("нет $url")
        }
    }

    private val releaseA = """{"updates": {"release": "A"}}"""
    private val releaseB = """{"updates": {"release": "B"}}"""

    @Test
    fun freshConfigIsUsedAndSurvivesRestart() = runTest {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val afterRestart = RemoteConfig(cache, "folder") { throw IOException("нет сети") }
        assertEquals("A", afterRestart.current?.updates?.release)
    }

    @Test
    fun withoutNetworkPreviousConfigStays() = runTest {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val offline = RemoteConfig(cache, "folder") { throw IOException("нет сети") }
        offline.refresh()
        assertEquals("A", offline.current?.updates?.release)
    }

    @Test
    fun brokenConfigDoesNotReplacePrevious() = runTest {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val broken = RemoteConfig(cache, "folder", drive("<html>Войдите в аккаунт</html>"))
        broken.refresh()
        assertEquals("A", broken.current?.updates?.release)
        assertEquals(releaseA, cache.readText())
    }

    @Test
    fun missingFileInFolderKeepsPrevious() = runTest {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val renamed = RemoteConfig(cache, "folder", drive(releaseA, listed = false))
        renamed.refresh()
        assertEquals("A", renamed.current?.updates?.release)
    }

    @Test
    fun withoutFolderNothingIsRead() = runTest {
        val config = RemoteConfig(cache, folderId = "", fetch = drive(releaseA))
        config.refresh()
        assertNull(config.current)
    }

    @Test
    fun interruptedWriteKeepsPreviousCache() = runTest {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        // вторая ссылка на тот же файл: видит запись поверх него, но не подмену новым
        val before = Files.createLink(File(dir, "before").toPath(), cache.toPath()).toFile()
        RemoteConfig(cache, "folder", drive(releaseB)).refresh()

        assertEquals(releaseA, before.readText(), "прежний файл переписан на месте: обрыв записи оставил бы обрезанный")
        assertEquals(releaseB, cache.readText())
    }

    @Test
    fun cacheThatCannotBeWrittenDoesNotStopUsingFreshConfig() = runTest {
        val notADirectory = File(dir, "file").apply { writeText("") }
        val config = RemoteConfig(File(notADirectory, "config.json"), "folder", drive(releaseA))
        config.refresh()
        assertEquals("A", config.current?.updates?.release)
    }
}
