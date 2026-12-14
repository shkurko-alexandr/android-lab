package shkurko.lab.kit.updater

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class ApkCacheTest {

    @TempDir
    lateinit var dir: File

    private val apk = "PK apk".toByteArray()

    private fun ApkCache.save(bytes: ByteArray): File {
        prepare()
        part.writeBytes(bytes)
        return keep()
    }

    @Test
    fun savedApkIsFoundByItsChecksum() {
        val cache = ApkCache(File(dir, "updates"))
        val saved = cache.save(apk)

        assertEquals(saved, cache.find(sha256(apk)))
    }

    @Test
    fun otherChecksumIsNotFound() {
        val cache = ApkCache(File(dir, "updates"))
        cache.save(apk)

        assertNull(cache.find(sha256("PK newer apk".toByteArray())))
    }

    @Test
    fun emptyCacheFindsNothing() {
        assertNull(ApkCache(File(dir, "updates")).find(sha256(apk)))
    }

    @Test
    fun newApkReplacesPrevious() {
        val cache = ApkCache(File(dir, "updates"))
        val newer = "PK newer apk".toByteArray()
        cache.save(apk)
        cache.save(newer)

        assertNull(cache.find(sha256(apk)))
        assertEquals(newer.toList(), cache.find(sha256(newer))?.readBytes()?.toList())
    }

    @Test
    fun sha256MatchesShasum() {
        // echo -n abc | shasum -a 256
        val file = File(dir, "abc").apply { writeText("abc") }
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", file.sha256())
    }
}
