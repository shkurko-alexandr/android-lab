package shkurko.lab.kit.updater

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import shkurko.lab.kit.config.DriveFolder
import shkurko.lab.kit.config.httpGet

/** Свой класс FileProvider — только чтобы не конфликтовать в манифесте с FileProvider других библиотек. */
class UpdateFileProvider : FileProvider()

/**
 * Автообновление из папки курса на Google Диске (docs/setup/DEPLOY.md).
 * Правила — в [UpdatePolicy], [UpdateMeta], [DriveFolder]; здесь сеть, файлы и системный установщик.
 *
 * @param enabled есть ли откуда обновляться (у сборки есть конфиг курса); нет — плашка версии не нажимается.
 * @param folder id папки Диска со сборками этого типа — из конфига курса (LabServices); спрашиваем при каждой
 *   проверке: конфиг мог поменяться. null — проверять негде.
 * @param course код курса: по нему имена файлов в папке (`compose-lab-latest-debug.update`).
 * @param debug debug-сборка следит за debug-сборками в папке, release — за release: подписи разные.
 * @param buildTime время сборки установленного приложения (BuildConfig), секунды.
 */
class Updater(
    private val context: Context,
    val enabled: Boolean,
    private val folder: suspend () -> String?,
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
    private val cache = ApkCache(File(context.cacheDir, "updates"))
    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()

    /** Закрыть диалог: вернуться в покой. */
    fun dismiss() {
        _state.value = State.Idle
    }

    /**
     * Проверить папку. На старте ([manual] = false) — не чаще раза в час после удачной проверки
     * ([UpdatePolicy.countsAsCheck]) и молча, если обновлений нет; вручную (тап по версии) — всегда
     * и с ответом «Последняя версия» или ошибкой.
     */
    suspend fun check(manual: Boolean) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (!UpdatePolicy.shouldCheck(now, prefs.getLong(LAST_CHECK, 0), manual)) return
        if (manual) _state.value = State.Checking
        // ловим только сеть: отмена (ушли с экрана) должна пройти дальше, а не стать «нет сети»
        val result = try {
            folder()?.let { latest(it) } ?: State.Failed("Не задана папка обновлений")
        } catch (ignored: IOException) {
            State.Failed("Не удалось проверить обновления: нет сети или сервер недоступен")
        }
        if (UpdatePolicy.countsAsCheck(result)) prefs.edit { putLong(LAST_CHECK, now) }
        // на старте молчим, если нечего показать
        _state.value = if (!manual && result !is State.Available) State.Idle else result
    }

    /** Скачать APK и проверить контрольную сумму; уже скачан — взять из кэша. Дальше — [install]. */
    suspend fun download(available: State.Available) {
        withContext(io) { cache.find(available.meta.sha256) }?.let { cached ->
            _state.value = State.Ready(cached)
            return
        }
        _state.value = State.Downloading(0)
        _state.value = try {
            fetch(available)
        } catch (ignored: IOException) {
            State.Failed("Не удалось скачать: нет сети или сервер недоступен")
        }
    }

    /** Что лежит в папке обновлений: новее ли сборка, чем эта. */
    private suspend fun latest(folder: String): State {
        val files = DriveFolder.parseListing(String(httpGet(DriveFolder.listingUrl(folder), io)))
        val metaId = files[UpdatePolicy.metaName(course, debug)] ?: return State.UpToDate
        val meta = UpdateMeta.parse(String(httpGet(DriveFolder.downloadUrl(metaId), io)))
            ?: return State.Failed("Не удалось прочитать описание сборки на сервере обновлений")
        val apkId = files[meta.apk] ?: return State.Failed("На сервере обновлений нет файла сборки")
        return if (UpdatePolicy.isNewer(meta, buildTime)) State.Available(meta, apkId) else State.UpToDate
    }

    /** Скачать APK и сверить: это архив и сумма та же, что в описании сборки. */
    private suspend fun fetch(available: State.Available): State {
        val bytes = httpGet(DriveFolder.downloadUrl(available.apkId), io) { _state.value = State.Downloading(it) }
        return when {
            // Диск отдал страницу (предупреждение, вход) вместо файла
            !(bytes.size > 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) ->
                State.Failed("Сервер вернул не сборку — попробуй позже")

            sha256(bytes) != available.meta.sha256 -> State.Failed("Файл скачался с ошибкой (не совпала сумма)")

            else -> State.Ready(withContext(io) { cache.save(bytes) })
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

    private companion object {
        const val LAST_CHECK = "last_check_ms"
    }
}
