package shkurko.lab.kit.updater

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest

/**
 * Скачанный APK обновления — один файл в [dir]. Установка сорвалась (закрыли диалог, завис установщик) —
 * при повторе файл с той же суммой берём отсюда, а не качаем снова.
 */
internal class ApkCache(private val dir: File) {
    private val apk = File(dir, "update.apk")

    /** Сюда качаем: в кэш файл попадёт, только когда его проверят ([keep]), — обрыв не оставит там половину. */
    val part = File(dir, "update.apk.part")

    /** Уже скачанный APK с суммой [sha256] или null. */
    fun find(sha256: String): File? = apk.takeIf { it.isFile && it.sha256() == sha256 }

    /** Папка для [part] есть; не создать — [IOException]. */
    fun prepare() {
        Files.createDirectories(dir.toPath())
    }

    /** Проверенный [part] — вместо прежнего APK. */
    fun keep(): File {
        Files.move(part.toPath(), apk.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        return apk
    }
}

/** Контрольная сумма файла — сверяем скачанный APK с [UpdateMeta.sha256]. Читает по частям: APK в память не берём. */
internal fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    forEachBlock(64 * 1024) { buffer, size -> digest.update(buffer, 0, size) }
    return digest.digest().toHexString()
}

/** APK — это zip, он начинается с «PK». */
internal fun File.isZip(): Boolean = inputStream().use { it.read() == 'P'.code && it.read() == 'K'.code }
