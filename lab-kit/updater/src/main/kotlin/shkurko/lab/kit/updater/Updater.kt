package shkurko.lab.kit.updater

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import shkurko.lab.kit.config.httpGet

/** Свой класс FileProvider — только чтобы не конфликтовать в манифесте с FileProvider других библиотек. */
class UpdateFileProvider : FileProvider()

/**
 * Автообновление из папки курса на Google Диске (docs/setup/DEPLOY.md).
 * Что лежит в папке и скачивание — [UpdateSource], правила — [UpdatePolicy]; здесь состояние и системный установщик.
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
    course: String,
    debug: Boolean,
    buildTime: Long,
    io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val prefs = context.getSharedPreferences("updater", Context.MODE_PRIVATE)
    private val source =
        UpdateSource(course, debug, buildTime, ApkCache(File(context.cacheDir, "updates")), io) { url, onProgress ->
            httpGet(url, io, onProgress)
        }
    val state: StateFlow<UpdateState>
        field = MutableStateFlow<UpdateState>(UpdateState.Idle)

    /** Закрыть диалог: вернуться в покой. */
    fun dismiss() {
        state.value = UpdateState.Idle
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
        if (manual) state.value = UpdateState.Checking
        val result = folder()?.let { source.latest(it) } ?: UpdateState.Failed("Не задана папка обновлений")
        if (UpdatePolicy.countsAsCheck(result)) prefs.edit { putLong(LAST_CHECK, now) }
        // на старте молчим, если нечего показать
        state.value = if (!manual && result !is UpdateState.Available) UpdateState.Idle else result
    }

    /** Скачать APK и проверить контрольную сумму; уже скачан — взять из кэша. Дальше — [install]. */
    suspend fun download(available: UpdateState.Available) {
        state.value = UpdateState.Downloading(0)
        state.value = source.download(available) { state.value = UpdateState.Downloading(it) }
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
