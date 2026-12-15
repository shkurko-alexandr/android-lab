package shkurko.lab.kit.shell

import android.content.Context
import androidx.core.content.edit
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Выбор палитры тёмной темы хранится на телефоне (docs/product/specs/home.md, правило 3): новый [ThemeSettings] —
 * как после перезапуска приложения — читает то, что записал прошлый. Нужны настоящие SharedPreferences.
 * Запуск: ANDROID_SERIAL=emulator-5554 ./gradlew :lab-kit:shell:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class ThemeSettingsTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun clearSavedChoice() {
        context.getSharedPreferences("theme", Context.MODE_PRIVATE).edit { clear() }
    }

    @Test
    fun chosenPaletteSurvivesRestart() {
        val chosen = NightPalette.entries.last { it != NightPalette.fromKey(null) }
        ThemeSettings(context).setNight(chosen)

        val afterRestart = ThemeSettings(context)

        assertEquals(chosen, afterRestart.night.value)
    }
}
