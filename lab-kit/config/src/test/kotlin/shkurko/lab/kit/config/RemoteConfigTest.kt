package shkurko.lab.kit.config

import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

    private val offline: suspend (String) -> ByteArray = { throw IOException("нет сети") }

    private fun TestScope.config(fetch: suspend (String) -> ByteArray, file: File = cache, folder: String = "folder") =
        RemoteConfig(file, folder, StandardTestDispatcher(testScheduler), fetch)

    private suspend fun RemoteConfig.release() = load()?.updates?.release

    @Test
    fun freshConfigIsUsedAndSurvivesRestart() = runTest {
        assertEquals("A", config(drive(releaseA)).release())
        assertEquals("A", config(offline).release(), "без сети — последний удачный")
    }

    @Test
    fun cacheIsReadOnLoadNotInConstructor() = runTest {
        val created = config(offline)
        cache.writeText(releaseA)
        assertEquals("A", created.release(), "файл прочитан в конструкторе — это main в Application.onCreate")
    }

    @Test
    fun brokenConfigDoesNotReplacePrevious() = runTest {
        config(drive(releaseA)).load()
        assertEquals("A", config(drive("<html>Войдите в аккаунт</html>")).release())
        assertEquals(releaseA, cache.readText())
    }

    @Test
    fun missingFileInFolderKeepsPrevious() = runTest {
        config(drive(releaseA)).load()
        assertEquals("A", config(drive(releaseA, listed = false)).release())
    }

    @Test
    fun withoutFolderNothingIsRead() = runTest {
        assertNull(config(drive(releaseA), folder = "").load())
    }

    @Test
    fun interruptedWriteKeepsPreviousCache() = runTest {
        config(drive(releaseA)).load()
        // вторая ссылка на тот же файл: видит запись поверх него, но не подмену новым
        val before = Files.createLink(File(dir, "before").toPath(), cache.toPath()).toFile()
        config(drive(releaseB)).load()

        assertEquals(releaseA, before.readText(), "прежний файл переписан на месте: обрыв записи оставил бы обрезанный")
        assertEquals(releaseB, cache.readText())
    }

    @Test
    fun cacheThatCannotBeWrittenDoesNotStopUsingFreshConfig() = runTest {
        val notADirectory = File(dir, "file").apply { writeText("") }
        assertEquals("A", config(drive(releaseA), file = File(notADirectory, "config.json")).release())
    }
}
