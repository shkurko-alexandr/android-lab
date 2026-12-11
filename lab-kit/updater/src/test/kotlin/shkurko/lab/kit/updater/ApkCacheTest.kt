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
}
