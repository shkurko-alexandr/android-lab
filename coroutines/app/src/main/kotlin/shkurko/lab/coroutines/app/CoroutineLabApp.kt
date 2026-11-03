package shkurko.lab.coroutines.app

import kotlinx.coroutines.DEBUG_PROPERTY_NAME
import kotlinx.coroutines.DEBUG_PROPERTY_VALUE_ON
import shkurko.lab.coroutines.core.engine.progress.ExperimentProgress
import shkurko.lab.kit.shell.LabApplication
import shkurko.lab.kit.shell.LabBuildInfo

/**
 * Прогресс чтения, отзывы и scope приложения (карточка «applicationScope» в теории) — LabApplication
 * из ../lab-kit/shell. Адреса — local.properties (docs/FEEDBACK.md, docs/DEPLOY.md).
 */
class CoroutineLabApp : LabApplication() {
    override val buildInfo = LabBuildInfo(
        course = "coroutines",
        versionName = BuildConfig.VERSION_NAME,
        feedbackUrl = BuildConfig.FEEDBACK_URL,
        configFolder = BuildConfig.CONFIG_FOLDER,
        updateFolder = BuildConfig.UPDATE_FOLDER,
        buildTime = BuildConfig.BUILD_TIME,
        buildNumber = BuildConfig.BUILD_NUMBER,
        debug = BuildConfig.DEBUG,
    )

    /** Какие опыты запускали — один на приложение, как прогресс чтения теории. */
    val experimentProgress by lazy { ExperimentProgress.of(this) }

    /** Что пройдено в уроках (эксперимент) — отдельно от «Опытов»: те же опыты там и тут считаются по-своему. */
    val lessonProgress by lazy { ExperimentProgress.of(this, name = "lessons_progress") }

    override fun onCreate() {
        // Debug-режим корутин: к имени потока дописывается имя корутины ("main @screen#3"),
        // а в toString() Job'а видно имя и id. Очень помогает в Logcat и отладчике.
        // Включать нужно ДО первого использования корутин. В релизе обычно не включают.
        System.setProperty(DEBUG_PROPERTY_NAME, DEBUG_PROPERTY_VALUE_ON)
        super.onCreate()
    }
}
