package shkurko.lab.kit.updater

import java.io.File

/**
 * Скачанный APK обновления — один файл в [dir]. Установка сорвалась (закрыли диалог, завис установщик) —
 * при повторе файл с той же суммой берём отсюда, а не качаем снова.
 */
class ApkCache(private val dir: File) {
    private val file get() = File(dir, "update.apk")

    /** Уже скачанный APK с суммой [sha256] или null. */
    fun find(sha256: String): File? = file.takeIf { it.isFile && sha256(it.readBytes()) == sha256 }

    /** Сохранить скачанный APK вместо прежнего. */
    fun save(bytes: ByteArray): File = file.apply {
        dir.mkdirs()
        writeBytes(bytes)
    }
}
