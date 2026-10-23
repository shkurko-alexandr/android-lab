package shkurko.lab.kit.shell

import android.app.Application
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import shkurko.lab.kit.feedback.FeedbackOutbox
import shkurko.lab.kit.feedback.FeedbackStore
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.feedback.SheetsFeedbackSender
import shkurko.lab.kit.theory.ReadProgress
import shkurko.lab.kit.updater.Updater

/** Параметры сборки из BuildConfig курса: папка Диска для обновлений, время и номер сборки, debug или release. */
data class UpdateConfig(
    val folderId: String = "",
    val buildTime: Long = 0,
    val debug: Boolean = false,
    val buildNumber: Int = 0,
)

/**
 * Сервисы приложения курса — по одному на процесс: создаёт Application курса.
 * [feedbackUrl] — адрес Apps Script таблицы отзывов (BuildConfig.FEEDBACK_URL); пустой — отзывы только копятся.
 * [update] — автообновление из папки Диска (BuildConfig.UPDATE_FOLDER, BUILD_TIME, DEBUG).
 */
class LabServices(app: Application, feedbackUrl: String, update: UpdateConfig = UpdateConfig()) {
    /** Палитра тёмной темы, выбранная на главном экране. */
    val themeSettings: ThemeSettings by lazy { ThemeSettings(app) }

    /** Номер сборки установленного приложения (число коммитов) — показывает главный экран; 0 — сборка из IDE. */
    val buildNumber: Int = update.buildNumber

    /** Автообновление: курс — последняя часть applicationId (shkurko.lab.compose → compose). */
    val updater = Updater(app, update.folderId, app.packageName.substringAfterLast('.'), update.debug, update.buildTime)

    /** Статус прочтения карточек теории. */
    val readProgress: ReadProgress by lazy { ReadProgress(app) }

    /**
     * Scope приложения: работа, которая должна пережить экран (отправка отзывов).
     * SupervisorJob — сбой одной отправки не отменяет остальные.
     */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineName("app"))

    val feedbackUser: FeedbackUser by lazy { FeedbackUser(app) }

    /** Отзывы: очередь в файлах приложения и отправка в Google-таблицу (docs/FEEDBACK.md). */
    val feedback: FeedbackOutbox by lazy {
        FeedbackOutbox(
            store = FeedbackStore(app.filesDir),
            sender = feedbackUrl.takeIf { it.isNotBlank() }?.let(::SheetsFeedbackSender),
        )
    }

    /** Отзывы, не ушедшие в прошлый раз (не было сети), — отправить. Вызывать из Application.onCreate. */
    fun start() {
        appScope.launch(CoroutineName("feedback-flush")) { feedback.flush() }
    }
}
