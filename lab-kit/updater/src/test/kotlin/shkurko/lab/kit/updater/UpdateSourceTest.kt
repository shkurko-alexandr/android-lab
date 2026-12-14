package shkurko.lab.kit.updater

import java.io.File
import java.io.IOException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import shkurko.lab.kit.config.DriveFolder

class UpdateSourceTest {

    @TempDir
    lateinit var dir: File

    private val apk = "PK apk".toByteArray()
    private val meta = UpdateMeta("0.3.0", buildTime = 200, "abc", sha256(apk), "compose-lab-latest.apk")
    private val available = UpdateState.Available(meta, apkId = "apk1")

    private val updateFile = """
        version=0.3.0
        buildTime=200
        commit=abc
        sha256=${sha256(apk)}
        apk=compose-lab-latest.apk
    """.trimIndent()

    private val bothFiles = mapOf("compose-lab-latest.update" to "meta1", "compose-lab-latest.apk" to "apk1")

    /** Что скачивали, по порядку. */
    private val requests = mutableListOf<String>()

    /** Приложение собрано в [buildTime]; в папке Диска — файлы [listed] (имя → id) с текстом [update] и сборкой [apk]. */
    private fun TestScope.source(
        buildTime: Long = 100,
        listed: Map<String, String> = bothFiles,
        update: String = updateFile,
        apk: ByteArray = this@UpdateSourceTest.apk,
    ) = UpdateSource(
        course = "compose",
        debug = false,
        buildTime = buildTime,
        cache = ApkCache(File(dir, "updates")),
        io = StandardTestDispatcher(testScheduler),
    ) { url, out, onProgress ->
        requests += url
        val answer = when (url) {
            DriveFolder.listingUrl("folder") -> listed.entries.joinToString("\n") { (name, id) ->
                """<div id="entry-$id"><div class="flip-entry-title">$name</div></div>"""
            }.toByteArray()

            DriveFolder.downloadUrl("meta1") -> update.toByteArray()

            DriveFolder.downloadUrl("apk1") -> apk.also { onProgress(100) }

            else -> throw IOException("нет $url")
        }
        out.write(answer)
    }

    @Test
    fun newerBuildInFolderIsAvailable() = runTest {
        assertEquals(available, source(buildTime = 100).latest("folder"))
    }

    @Test
    fun sameBuildIsUpToDate() = runTest {
        assertEquals(UpdateState.UpToDate, source(buildTime = 200).latest("folder"))
    }

    @Test
    fun folderWithoutUpdateFileIsFailureNotUpToDate() = runTest {
        assertInstanceOf(UpdateState.Failed::class.java, source(listed = emptyMap()).latest("folder"))
    }

    @Test
    fun brokenUpdateFileIsFailure() = runTest {
        assertEquals(
            UpdateState.Failed("Не удалось прочитать описание сборки на сервере обновлений"),
            source(update = "<html>Войдите в аккаунт</html>").latest("folder"),
        )
    }

    @Test
    fun updateFileWithoutItsApkIsFailure() = runTest {
        assertEquals(
            UpdateState.Failed("На сервере обновлений нет файла сборки"),
            source(listed = bothFiles - "compose-lab-latest.apk").latest("folder"),
        )
    }

    @Test
    fun noNetworkOnCheckIsFailureNotCrash() = runTest {
        assertEquals(
            UpdateState.Failed("Не удалось проверить обновления: нет сети или сервер недоступен"),
            source().latest("недоступная папка"),
        )
    }

    @Test
    fun downloadedApkIsReadyToInstallAndReportsProgress() = runTest {
        val progress = mutableListOf<Int>()
        val ready = assertInstanceOf(UpdateState.Ready::class.java, source().download(available) { progress += it })

        assertEquals(apk.toList(), ready.file.readBytes().toList())
        assertEquals(listOf(100), progress)
    }

    @Test
    fun secondDownloadTakesApkFromCache() = runTest {
        val source = source()
        val first = source.download(available) {}
        val second = source.download(available) {}

        assertEquals(first, second)
        assertEquals(1, requests.size)
    }

    @Test
    fun pageInsteadOfApkIsNotInstalled() = runTest {
        assertEquals(
            UpdateState.Failed("Сервер вернул не сборку — попробуй позже"),
            source(apk = "<html>Virus scan warning</html>".toByteArray()).download(available) {},
        )
    }

    @Test
    fun apkWithOtherChecksumIsNotInstalled() = runTest {
        assertEquals(
            UpdateState.Failed("Файл скачался с ошибкой (не совпала сумма)"),
            source(apk = "PK other".toByteArray()).download(available) {},
        )
    }

    @Test
    fun onlyCheckedApkStaysOnDisk() = runTest {
        source().download(available) {}
        val newer = available.copy(meta = meta.copy(sha256 = sha256("PK newer".toByteArray())))
        source(apk = "PK newe".toByteArray()).download(newer) {} // обрыв: последнего байта нет

        val files = File(dir, "updates").listFiles().orEmpty()
        assertEquals(listOf(apk.toList()), files.map { it.readBytes().toList() }, "на диске: ${files.toList()}")
    }

    @Test
    fun noNetworkOnDownloadIsFailureNotCrash() = runTest {
        assertEquals(
            UpdateState.Failed("Не удалось скачать: нет сети или сервер недоступен"),
            source().download(available.copy(apkId = "нет такого")) {},
        )
    }
}
