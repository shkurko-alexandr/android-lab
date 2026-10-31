package shkurko.lab.kit.updater

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Свой класс FileProvider — только чтобы не конфликтовать в манифесте с провайдером отзывов. */
class UpdateFileProvider : FileProvider()

/**
 * Автообновление из папки курса на Google Диске (docs/DEPLOY.md).
 * Правила — в [UpdatePolicy], [UpdateMeta], [DriveFolder]; здесь сеть, файлы и системный установщик.
 *
 * @param folderId id папки Диска (`update.folder` в local.properties курса); null — обновление выключено.
 * @param course код курса: по нему имена файлов в папке (`compose-lab-latest-debug.update`).
 * @param debug debug-сборка следит за debug-сборками в папке, release — за release: подписи разные.
 * @param buildTime время сборки установленного приложения (BuildConfig), секунды.
 */
class Updater(
    private val context: Context,
    private val folderId: String?,
    private val course: String,
    private val debug: Boolean,
    private val buildTime: Long,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    sealed interface State {
        data object Idle : State

        data object Checking : State

        data object UpToDate : State

        data class Available(val meta: UpdateMeta, val apkId: String) : State

        data class Downloading(val percent: Int) : State

        data class Ready(val file: File) : State

        data class Failed(val message: String) : State
    }

    private val prefs = context.getSharedPreferences("updater", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    val enabled: Boolean get() = !folderId.isNullOrBlank()

    /** Закрыть диалог: вернуться в покой. */
    fun dismiss() {
        _state.value = State.Idle
    }

    /**
     * Проверить папку. На старте ([manual] = false) — не чаще раза в час и молча, если обновлений нет;
     * вручную (тап по версии) — всегда и с ответом «Последняя версия» или ошибкой.
     */
    suspend fun check(manual: Boolean) {
        val folder = folderId?.takeIf { it.isNotBlank() } ?: return
        val now = System.currentTimeMillis()
        if (!UpdatePolicy.shouldCheck(now, prefs.getLong(LAST_CHECK, 0), manual)) return
        prefs.edit { putLong(LAST_CHECK, now) }
        if (manual) _state.value = State.Checking
        // ловим только сеть: отмена (ушли с экрана) должна пройти дальше, а не стать «нет сети»
        val result = try {
            latest(folder)
        } catch (ignored: IOException) {
            State.Failed("Не удалось проверить обновления: нет сети или сервер недоступен")
        }
        // на старте молчим, если нечего показать
        _state.value = if (!manual && result !is State.Available) State.Idle else result
    }

    /** Скачать APK и проверить контрольную сумму; дальше — [install]. */
    suspend fun download(available: State.Available) {
        _state.value = State.Downloading(0)
        _state.value = try {
            fetch(available)
        } catch (ignored: IOException) {
            State.Failed("Не удалось скачать: нет сети или сервер недоступен")
        }
    }

    /** Что лежит в папке обновлений: новее ли сборка, чем эта. */
    private suspend fun latest(folder: String): State {
        val files = DriveFolder.parseListing(String(get(DriveFolder.listingUrl(folder))))
        val metaId = files[UpdatePolicy.metaName(course, debug)] ?: return State.UpToDate
        val meta = UpdateMeta.parse(String(get(DriveFolder.downloadUrl(metaId))))
            ?: return State.Failed("Не удалось прочитать описание сборки на сервере обновлений")
        val apkId = files[meta.apk] ?: return State.Failed("На сервере обновлений нет файла сборки")
        return if (UpdatePolicy.isNewer(meta, buildTime)) State.Available(meta, apkId) else State.UpToDate
    }

    /** Скачать APK и сверить: это архив и сумма та же, что в описании сборки. */
    private suspend fun fetch(available: State.Available): State {
        val bytes = get(DriveFolder.downloadUrl(available.apkId)) { _state.value = State.Downloading(it) }
        return when {
            // Диск отдал страницу (предупреждение, вход) вместо файла
            !(bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) ->
                State.Failed("Сервер вернул не сборку — попробуй позже")

            sha256(bytes) != available.meta.sha256 -> State.Failed("Файл скачался с ошибкой (не совпала сумма)")

            else -> State.Ready(
                File(context.cacheDir, "updates/update.apk").apply {
                    parentFile?.mkdirs()
                    writeBytes(bytes)
                },
            )
        }
    }

    /** Разрешено ли приложению ставить APK; нет — [openInstallPermission]. */
    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Экран настройки «Установка из этого источника» для нашего приложения. */
    fun openInstallPermission() {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Отдать APK системному установщику: дальше пользователь подтверждает установку. */
    fun install(file: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** GET с переходами по редиректам; [onProgress] — проценты, если сервер сказал размер. */
    private suspend fun get(url: String, onProgress: (Int) -> Unit = {}): ByteArray = withContext(io) {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = true
        // без сжатия: со сжатием сервер не сообщает размер, и шкала загрузки стоит на 0 %
        connection.setRequestProperty("Accept-Encoding", "identity")
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            if (connection.responseCode !=
                HttpURLConnection.HTTP_OK
            ) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var read = input.read(buffer)
                while (read >= 0) {
                    out.write(buffer, 0, read)
                    if (total > 0) onProgress((out.size() * 100 / total).toInt())
                    read = input.read(buffer)
                }
            }
            out.toByteArray()
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val LAST_CHECK = "last_check_ms"
        const val TIMEOUT_MS = 20_000
    }
}
