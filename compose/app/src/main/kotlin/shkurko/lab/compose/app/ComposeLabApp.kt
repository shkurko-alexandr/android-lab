package shkurko.lab.compose.app

import shkurko.lab.kit.shell.LabApplication
import shkurko.lab.kit.shell.LabBuildInfo

/** Прогресс чтения, отзывы, обновления — LabApplication из ../lab-kit/shell. Адреса — local.properties. */
class ComposeLabApp : LabApplication() {
    override val buildInfo = LabBuildInfo(
        course = "compose",
        versionName = BuildConfig.VERSION_NAME,
        feedbackUrl = BuildConfig.FEEDBACK_URL,
        configFolder = BuildConfig.CONFIG_FOLDER,
        updateFolder = BuildConfig.UPDATE_FOLDER,
        buildTime = BuildConfig.BUILD_TIME,
        buildNumber = BuildConfig.BUILD_NUMBER,
        debug = BuildConfig.DEBUG,
    )
}
