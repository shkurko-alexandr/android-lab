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
import kotlinx.coroutines.flow.StateFlow
import shkurko.lab.kit.config.httpGet

/** Свой класс FileProvider — только чтобы не конфликтовать в манифесте с FileProvider других библиотек. */
class UpdateFileProvider : FileProvider()

/**
 * Автообновление из папки курса на Google Диске (docs/product/specs/updates.md): здесь только Android —
 * настройки, кэш и системный установщик. Порядок действий — [UpdateController], папка — [UpdateSource].
 *
 * @param enabled есть ли откуда обновляться (у сборки есть конфиг курса); нет — плашка версии не нажимается.
 * @param folder id папки Диска со сборками этого типа — из конфига курса (LabServices); спрашиваем при каждой
 *   проверке: конфиг мог поменяться. null — проверять негде.
 * @param course код курса, [debug] — тип сборки, [buildTime] — когда собрано приложение, секунды ([UpdateSource]).
 */
class Updater(
    private val context: Context,
    val enabled: Boolean,
    folder: suspend () -> String?,
    course: String,
    debug: Boolean,
    buildTime: Long,
    io: CoroutineDispatcher = Dispatchers.IO,
) {
    private val source =
        UpdateSource(course, debug, buildTime, ApkCache(File(context.cacheDir, "updates")), io) {
                url,
                out,
                onProgress,
            ->
            httpGet(url, out, io, onProgress)
        }
    private val controller = UpdateController(
        latest = { folder()?.let { source.latest(it) } ?: UpdateState.Failed("Не задана папка обновлений") },
        fetch = source::download,
        lastCheck = PrefsLastCheck(context),
    )
    val state: StateFlow<UpdateState> get() = controller.state

    /** См. [UpdateController.check]. */
    suspend fun check(manual: Boolean) {
        if (enabled) controller.check(manual)
    }

    /** См. [UpdateController.download]; дальше — [install]. */
    suspend fun download(available: UpdateState.Available) {
        controller.download(available)
    }

    /** Закрыть диалог: вернуться в покой. */
    fun dismiss() {
        controller.dismiss()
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
}

private class PrefsLastCheck(context: Context) : LastCheck {
    private val prefs = context.getSharedPreferences("updater", Context.MODE_PRIVATE)

    override var ms: Long
        get() = prefs.getLong(KEY, 0)
        set(value) = prefs.edit { putLong(KEY, value) }

    private companion object {
        const val KEY = "last_check_ms"
    }
}
