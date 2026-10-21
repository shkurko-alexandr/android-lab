package shkurko.lab.compose

import android.app.Application
import shkurko.lab.kit.shell.LabServices

class ComposeLabApp : Application() {
    /** Прогресс чтения, отзывы и scope приложения — из ../lab-kit/shell. Адрес таблицы — local.properties. */
    val services: LabServices by lazy { LabServices(this, BuildConfig.FEEDBACK_URL) }

    override fun onCreate() {
        super.onCreate()
        services.start()
    }
}
