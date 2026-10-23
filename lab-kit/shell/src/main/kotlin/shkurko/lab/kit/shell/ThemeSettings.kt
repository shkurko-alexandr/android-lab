package shkurko.lab.kit.shell

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import shkurko.lab.kit.designsystem.theme.NightPalette

/** Выбранная палитра тёмной темы — в SharedPreferences; LabShell отдаёт её в тему, сменилась — тема сразу другая. */
class ThemeSettings(context: Context) {
    private val prefs = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
    private val _night = MutableStateFlow(NightPalette.fromKey(prefs.getString(NIGHT, null)))
    val night: StateFlow<NightPalette> = _night.asStateFlow()

    fun setNight(palette: NightPalette) {
        _night.value = palette
        prefs.edit { putString(NIGHT, palette.key) }
    }

    private companion object {
        const val NIGHT = "night_palette"
    }
}
