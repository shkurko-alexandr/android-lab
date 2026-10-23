package shkurko.lab.kit.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Тема приложения. Оборачивает весь UI один раз — в MainActivity.
 *
 * @param darkTheme по умолчанию следует системной настройке.
 * @param dynamicColor true — цвета из обоев (Android 12+, Material You).
 *   Выключено, чтобы приложение выглядело одинаково на всех устройствах и совпадало со скриншотами.
 * @param nightPalette палитра тёмной темы — выбирают на главном экране; светлая тема одна.
 */
@Composable
fun LabAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    nightPalette: NightPalette = NightPalette.Default,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> nightPalette.scheme

        else -> LightColors
    }
    CompositionLocalProvider(
        LocalLabColors provides if (darkTheme) DarkLabColors else LightLabColors,
        LocalCodeTypography provides LabCodeTypography,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LabTypography,
            content = content,
        )
    }
}

/**
 * Дополнения к MaterialTheme. Стандартное берём из MaterialTheme, своё — отсюда:
 * ```
 * MaterialTheme.colorScheme.primary   // стандартный цвет M3
 * LabTheme.colors.running             // цвет статуса корутины
 * LabTheme.codeTypography.log         // моноширинный шрифт лога
 * LabTheme.spacing.screen             // отступ от края экрана
 * ```
 */
object LabTheme {
    val colors: LabColors
        @Composable @ReadOnlyComposable
        get() = LocalLabColors.current

    val codeTypography: CodeTypography
        @Composable @ReadOnlyComposable
        get() = LocalCodeTypography.current

    val spacing: Spacing get() = Spacing
}

/** Отступы на сетке 4 dp (Material). 16 dp — стандартный отступ от края на телефоне. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp

    /** Горизонтальный отступ содержимого от края экрана. */
    val screen = l
}

private val LocalLabColors = staticCompositionLocalOf { LightLabColors }
private val LocalCodeTypography = staticCompositionLocalOf { LabCodeTypography }
