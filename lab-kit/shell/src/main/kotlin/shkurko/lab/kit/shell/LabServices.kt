package shkurko.lab.kit.shell

import android.app.Application
import java.io.File
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import shkurko.lab.kit.config.RemoteConfig
import shkurko.lab.kit.feedback.FeedbackOutbox
import shkurko.lab.kit.feedback.FeedbackStore
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.feedback.SheetsFeedbackSender
import shkurko.lab.kit.theory.ReadProgress
import shkurko.lab.kit.updater.Updater

/**
 * Сервисы приложения курса — по одному на процесс: создаёт [LabApplication].
 */
class LabServices(private val app: Application, val buildInfo: LabBuildInfo) {
    /** Палитра тёмной темы, выбранная на главном экране. */
    val themeSettings: ThemeSettings by lazy { ThemeSettings(app) }

    internal val guideHint: GuideHint by lazy { GuideHint.of(app) }

    /** Конфиг курса с Диска: откуда брать обновления (docs/product/specs/updates.md). */
    private val config = RemoteConfig(File(app.filesDir, "config.json"), buildInfo.configFolder)

    internal val updater = Updater(
        context = app,
        enabled = buildInfo.configFolder.isNotBlank(),
        folder = { config.load()?.updateFolder(buildInfo.debug) },
        course = buildInfo.course,
        debug = buildInfo.debug,
        buildTime = buildInfo.buildTime,
    )

    /** Статус прочтения карточек теории. */
    internal val readProgress: ReadProgress by lazy { ReadProgress.of(app) }

    /**
     * Scope приложения: работа, которая должна пережить экран (отправка отзывов).
     * SupervisorJob — сбой одной отправки не отменяет остальные.
     */
    @Suppress("InjectDispatcher") // корень сборки сервисов: диспетчер выбирают здесь
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineName("app"))

    internal val feedbackUser: FeedbackUser by lazy { FeedbackUser(app) }

    /** Отзывы: очередь в файлах приложения и отправка в Google-таблицу (docs/setup/FEEDBACK.md). */
    internal val feedback: FeedbackOutbox by lazy {
        FeedbackOutbox(
            store = FeedbackStore(app.filesDir),
            sender = buildInfo.feedbackUrl.takeIf { it.isNotBlank() }?.let(::SheetsFeedbackSender),
        )
    }

    /**
     * Прочитать отзывы с диска и отправить не ушедшие в прошлый раз (не было сети). Вызывает LabApplication.onCreate.
     * На старте сеть может быть ещё не готова — поэтому очередь досылается и каждый раз, когда появился интернет.
     */
    internal fun start() {
        appScope.launch(CoroutineName("feedback-flush")) {
            feedback.load()
            feedback.flush()
        }
        NetworkWatcher { sendFeedbackNow() }.start(app)
    }

    /** Отправить очередь отзывов в scope приложения: «Отправить сейчас» на главном, появление сети, возврат в приложение. */
    internal fun sendFeedbackNow() {
        appScope.launch(CoroutineName("feedback-flush")) { feedback.flush() }
    }
}
