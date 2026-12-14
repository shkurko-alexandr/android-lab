package shkurko.lab.coroutines.app.home

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import shkurko.lab.kit.shell.HomeTitle

/** Название на главном — плашкой цвета курса, чтобы приложения курсов не путались: у Coroutines Lab — фиолетовый Kotlin. */
@Composable
@ReadOnlyComposable
internal fun courseTitle(): HomeTitle = if (isSystemInDarkTheme()) DarkTitle else LightTitle

private val LightTitle = HomeTitle("Coroutines Lab", color = Color(0xFF7F52FF), contentColor = Color(0xFFFFFFFF))
private val DarkTitle = HomeTitle("Coroutines Lab", color = Color(0xFF5B3BC4), contentColor = Color(0xFFEADDFF))
