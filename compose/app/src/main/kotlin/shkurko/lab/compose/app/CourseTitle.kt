package shkurko.lab.compose.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import shkurko.lab.kit.shell.HomeTitle

/** Название на главном — плашкой цвета курса, чтобы приложения курсов не путались: у Compose Lab — красный. */
@Composable
@ReadOnlyComposable
internal fun courseTitle(): HomeTitle = if (isSystemInDarkTheme()) DarkTitle else LightTitle

private val LightTitle = HomeTitle("Compose Lab", color = Color(0xFFB3261E), contentColor = Color(0xFFFFFFFF))
private val DarkTitle = HomeTitle("Compose Lab", color = Color(0xFF93000A), contentColor = Color(0xFFFFDAD6))
