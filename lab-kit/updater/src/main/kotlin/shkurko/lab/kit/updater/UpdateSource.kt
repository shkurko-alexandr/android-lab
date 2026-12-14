package shkurko.lab.kit.updater

import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import shkurko.lab.kit.config.DriveFolder

/**
 * Папка обновлений на Диске: какая сборка в ней лежит ([latest]) и сама сборка ([download]).
 *
 * @param course код курса: по нему имена файлов в папке (`compose-lab-latest-debug.update`).
 * @param debug debug-сборка следит за debug-сборками в папке, release — за release: подписи разные.
 * @param buildTime время сборки установленного приложения (BuildConfig), секунды.
 * @param fetch GET по адресу, проценты — в колбэк; не 200 и нет сети — [IOException].
 */
internal class UpdateSource(
    private val course: String,
    private val debug: Boolean,
    private val buildTime: Long,
    private val cache: ApkCache,
    private val io: CoroutineDispatcher,
    private val fetch: suspend (url: String, onProgress: (Int) -> Unit) -> ByteArray,
) {
    /** Новее ли сборка в папке [folder], чем установленная. */
    suspend fun latest(folder: String): UpdateState = try {
        val files = DriveFolder.parseListing(text(DriveFolder.listingUrl(folder)))
        val metaId = files[UpdatePolicy.metaName(course, debug)]
        val meta = metaId?.let { UpdateMeta.parse(text(DriveFolder.downloadUrl(it))) }
        val apkId = meta?.let { files[it.apk] }
        when {
            // не «последняя версия»: так же выглядит папка, страницу которой мы не смогли разобрать
            metaId == null -> UpdateState.Failed("Не удалось проверить обновления: на сервере нет описания сборки")

            meta == null -> UpdateState.Failed("Не удалось прочитать описание сборки на сервере обновлений")

            apkId == null -> UpdateState.Failed("На сервере обновлений нет файла сборки")

            UpdatePolicy.isNewer(meta, buildTime) -> UpdateState.Available(meta, apkId)

            else -> UpdateState.UpToDate
        }
    } catch (ignored: IOException) {
        UpdateState.Failed("Не удалось проверить обновления: нет сети или сервер недоступен")
    }

    /** Скачать APK и сверить: это архив и сумма та же, что в описании сборки. Уже скачан — взять из кэша. */
    suspend fun download(available: UpdateState.Available, onProgress: (Int) -> Unit): UpdateState = try {
        val sha256 = available.meta.sha256
        val cached = withContext(io) { cache.find(sha256) }
        if (cached != null) {
            UpdateState.Ready(cached)
        } else {
            val bytes = fetch(DriveFolder.downloadUrl(available.apkId), onProgress)
            when {
                // Диск отдал страницу (предупреждение, вход) вместо файла
                !isZip(bytes) -> UpdateState.Failed("Сервер вернул не сборку — попробуй позже")

                sha256(bytes) != sha256 -> UpdateState.Failed("Файл скачался с ошибкой (не совпала сумма)")

                else -> UpdateState.Ready(withContext(io) { cache.save(bytes) })
            }
        }
    } catch (ignored: IOException) {
        UpdateState.Failed("Не удалось скачать: нет сети или сервер недоступен")
    }

    private suspend fun text(url: String) = String(fetch(url) {})
}

/** APK — это zip, он начинается с «PK». */
private fun isZip(bytes: ByteArray): Boolean =
    bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()
