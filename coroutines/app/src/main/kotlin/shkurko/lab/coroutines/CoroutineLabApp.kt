package shkurko.lab.coroutines

import android.app.Application
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DEBUG_PROPERTY_NAME
import kotlinx.coroutines.DEBUG_PROPERTY_VALUE_ON
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import shkurko.lab.kit.feedback.FeedbackOutbox
import shkurko.lab.kit.feedback.FeedbackStore
import shkurko.lab.kit.feedback.FeedbackUser
import shkurko.lab.kit.feedback.SheetsFeedbackSender
import shkurko.lab.kit.theory.ReadProgress

class CoroutineLabApp : Application() {
    /** Статус прочтения карточек теории — один на всё приложение. */
    val readProgress: ReadProgress by lazy { ReadProgress(this) }

    /**
     * Scope приложения: работа, которая должна пережить экран (отправка отзывов).
     * SupervisorJob — сбой одной отправки не отменяет остальные. Карточка «applicationScope» в теории.
     */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineName("app"))

    val feedbackUser: FeedbackUser by lazy { FeedbackUser(this) }

    /** Отзывы: очередь в файлах приложения; адрес таблицы — из local.properties (docs/FEEDBACK.md). */
    val feedback: FeedbackOutbox by lazy {
        FeedbackOutbox(
            store = FeedbackStore(filesDir),
            sender = BuildConfig.FEEDBACK_URL.takeIf { it.isNotBlank() }?.let(::SheetsFeedbackSender),
        )
    }

    override fun onCreate() {
        // Debug-режим корутин: к имени потока дописывается имя корутины ("main @screen#3"),
        // а в toString() Job'а видно имя и id. Очень помогает в Logcat и отладчике.
        // Включать нужно ДО первого использования корутин. В релизе обычно не включают.
        System.setProperty(DEBUG_PROPERTY_NAME, DEBUG_PROPERTY_VALUE_ON)
        super.onCreate()
        // Отзывы, не ушедшие в прошлый раз (не было сети), — отправить при запуске
        appScope.launch(CoroutineName("feedback-flush")) { feedback.flush() }
    }
}
