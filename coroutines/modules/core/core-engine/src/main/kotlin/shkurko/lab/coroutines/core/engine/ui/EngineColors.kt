package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** Цвета опыта, которых нет в общей теме (`LabTheme`): состояния корутин, потоки, кнопка второго шага. */
@Immutable
internal class EngineColors(
    /** Корутина выполняется и занимает поток. */
    val running: Color,
    /** Корутина упала с ошибкой. */
    val failed: Color,
    /** Кнопка второго шага опыта: рядом с синей кнопкой первого шага и красной отменой — свой, зелёный. */
    val secondAction: Color,
    val onSecondAction: Color,
    /** Различимые цвета для режима «цвет по потокам». */
    val threadPalette: List<Color>,
)

@Composable
@ReadOnlyComposable
internal fun engineColors(): EngineColors = if (isSystemInDarkTheme()) DarkEngineColors else LightEngineColors

private val LightEngineColors = EngineColors(
    running = Color(0xFF2E7D32),
    failed = Color(0xFFC62828),
    secondAction = Color(0xFF00796B),
    onSecondAction = Color(0xFFFFFFFF),
    threadPalette = listOf(
        Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFF4511E),
        Color(0xFF6D4C41), Color(0xFFAFB42B), Color(0xFFD81B60), Color(0xFF3949AB),
        Color(0xFF00ACC1), Color(0xFF7CB342),
    ),
)

private val DarkEngineColors = EngineColors(
    running = Color(0xFF81C784),
    failed = Color(0xFFFF8A80),
    secondAction = Color(0xFF4DB6AC),
    onSecondAction = Color(0xFF00201C),
    threadPalette = listOf(
        Color(0xFF64B5F6), Color(0xFFCE93D8), Color(0xFF4DB6AC), Color(0xFFFF8A65),
        Color(0xFFBCAAA4), Color(0xFFDCE775), Color(0xFFF48FB1), Color(0xFF9FA8DA),
        Color(0xFF4DD0E1), Color(0xFFAED581),
    ),
)
