package shkurko.lab.coroutines

import android.app.Application
import kotlinx.coroutines.DEBUG_PROPERTY_NAME
import kotlinx.coroutines.DEBUG_PROPERTY_VALUE_ON
import shkurko.lab.kit.shell.LabServices
import shkurko.lab.kit.shell.UpdateConfig

class CoroutineLabApp : Application() {
    /**
     * Прогресс чтения, отзывы и scope приложения (карточка «applicationScope» в теории) — из ../lab-kit/shell.
     * Адрес таблицы отзывов — из local.properties (docs/FEEDBACK.md).
     */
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
        // Debug-режим корутин: к имени потока дописывается имя корутины ("main @screen#3"),
        // а в toString() Job'а видно имя и id. Очень помогает в Logcat и отладчике.
        // Включать нужно ДО первого использования корутин. В релизе обычно не включают.
        System.setProperty(DEBUG_PROPERTY_NAME, DEBUG_PROPERTY_VALUE_ON)
        super.onCreate()
        services.start()
    }
}
