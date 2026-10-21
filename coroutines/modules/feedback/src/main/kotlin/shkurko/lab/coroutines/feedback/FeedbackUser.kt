package shkurko.lab.coroutines.feedback

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Кто оставляет отзывы: имя (спрашиваем один раз при первом запуске), id установки и телефон.
 * Хранится в SharedPreferences, как ReadProgress в :theory.
 */
class FeedbackUser(context: Context) {
    private val prefs = context.getSharedPreferences("feedback_user", Context.MODE_PRIVATE)

    private val _name = MutableStateFlow(prefs.getString(KEY_NAME, "").orEmpty())
    val name: StateFlow<String> = _name.asStateFlow()

    /** Спрашивали ли имя: «Пропустить» — тоже ответ, второй раз не спрашиваем. */
    val nameAsked: Boolean get() = prefs.getBoolean(KEY_ASKED, false)

    /** Случайный id установки — различает анонимных пользователей. */
    val installId: String = prefs.getString(KEY_INSTALL_ID, null) ?: UUID.randomUUID().toString().take(8).also {
        prefs.edit { putString(KEY_INSTALL_ID, it) }
    }

    val device: String = "${Build.MANUFACTURER} ${Build.MODEL}"
    val android: String = "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"

    fun saveName(name: String) {
        _name.value = name.trim()
        prefs.edit {
            putString(KEY_NAME, name.trim())
            putBoolean(KEY_ASKED, true)
        }
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_ASKED = "name_asked"
        const val KEY_INSTALL_ID = "install_id"
    }
}
