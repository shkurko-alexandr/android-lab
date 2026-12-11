package shkurko.lab.kit.shell

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import shkurko.lab.kit.designsystem.theme.NightPalette

/** Выбранная палитра тёмной темы — в SharedPreferences; LabShell отдаёт её в тему, сменилась — тема сразу другая. */
class ThemeSettings(context: Context) {
    private val prefs = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
    val night: StateFlow<NightPalette>
        field = MutableStateFlow(NightPalette.fromKey(prefs.getString(NIGHT, null)))

    fun setNight(palette: NightPalette) {
        night.value = palette
        prefs.edit { putString(NIGHT, palette.key) }
    }

    private companion object {
        const val NIGHT = "night_palette"
    }
}
