package shkurko.lab.coroutines

import android.app.Application
import kotlinx.coroutines.DEBUG_PROPERTY_NAME
import kotlinx.coroutines.DEBUG_PROPERTY_VALUE_ON
import shkurko.lab.coroutines.theory.ReadProgress

class CoroutineLabApp : Application() {
    /** Статус прочтения карточек теории — один на всё приложение. */
    val readProgress: ReadProgress by lazy { ReadProgress(this) }

    override fun onCreate() {
        // Debug-режим корутин: к имени потока дописывается имя корутины ("main @screen#3"),
        // а в toString() Job'а видно имя и id. Очень помогает в Logcat и отладчике.
        // Включать нужно ДО первого использования корутин. В релизе обычно не включают.
        System.setProperty(DEBUG_PROPERTY_NAME, DEBUG_PROPERTY_VALUE_ON)
        super.onCreate()
    }
}
