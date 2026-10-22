package shkurko.lab.compose

import android.app.Application
import shkurko.lab.kit.shell.LabServices
import shkurko.lab.kit.shell.UpdateConfig

class ComposeLabApp : Application() {
    /** Прогресс чтения, отзывы и scope приложения — из ../lab-kit/shell. Адрес таблицы — local.properties. */
    val services: LabServices by lazy {
        LabServices(
            this,
            BuildConfig.FEEDBACK_URL,
            UpdateConfig(
                BuildConfig.UPDATE_FOLDER,
                BuildConfig.BUILD_TIME,
                BuildConfig.DEBUG,
                BuildConfig.BUILD_NUMBER,
            ),
        )
    }

    override fun onCreate() {
        super.onCreate()
        services.start()
    }
}
