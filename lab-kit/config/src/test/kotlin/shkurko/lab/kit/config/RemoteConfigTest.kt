package shkurko.lab.kit.config

import java.io.File
import java.io.IOException
import kotlinx.coroutines.runBlocking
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

    @Test
    fun freshConfigIsUsedAndSurvivesRestart() = runBlocking {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val afterRestart = RemoteConfig(cache, "folder") { throw IOException("нет сети") }
        assertEquals("A", afterRestart.current?.updates?.release)
    }

    @Test
    fun withoutNetworkPreviousConfigStays() = runBlocking {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val offline = RemoteConfig(cache, "folder") { throw IOException("нет сети") }
        offline.refresh()
        assertEquals("A", offline.current?.updates?.release)
    }

    @Test
    fun brokenConfigDoesNotReplacePrevious() = runBlocking {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val broken = RemoteConfig(cache, "folder", drive("<html>Войдите в аккаунт</html>"))
        broken.refresh()
        assertEquals("A", broken.current?.updates?.release)
        assertEquals(releaseA, cache.readText())
    }

    @Test
    fun missingFileInFolderKeepsPrevious() = runBlocking {
        RemoteConfig(cache, "folder", drive(releaseA)).refresh()
        val renamed = RemoteConfig(cache, "folder", drive(releaseA, listed = false))
        renamed.refresh()
        assertEquals("A", renamed.current?.updates?.release)
    }

    @Test
    fun withoutFolderNothingIsRead() = runBlocking {
        val config = RemoteConfig(cache, folderId = "", fetch = drive(releaseA))
        config.refresh()
        assertNull(config.current)
    }
}
