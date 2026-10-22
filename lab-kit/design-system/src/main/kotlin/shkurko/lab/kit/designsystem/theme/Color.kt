package shkurko.lab.kit.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * Цветовые схемы Material 3, построенные от одного «seed»-цвета (индиго #3F51B5)
 * по правилам Material Theme Builder: primary / secondary / tertiary и их «контейнеры»,
 * плюс набор поверхностей surface → surfaceContainerHighest.
 *
 * Правило M3: на цвете X текст и иконки рисуются цветом onX
 * (primary → onPrimary, primaryContainer → onPrimaryContainer, surface → onSurface).
 */

internal val LightColors = lightColorScheme(
    primary = Color(0xFF4355B9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDEE0FF),
    onPrimaryContainer = Color(0xFF00105C),
    inversePrimary = Color(0xFFBAC3FF),
    secondary = Color(0xFF5B5D72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF77536D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD7F1),
    onTertiaryContainer = Color(0xFF2D1228),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE3E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    surfaceTint = Color(0xFF4355B9),
    inverseSurface = Color(0xFF303036),
    inverseOnSurface = Color(0xFFF3F0F7),
    outline = Color(0xFF767680),
    outlineVariant = Color(0xFFC7C5D0),
    surfaceBright = Color(0xFFFBF8FF),
    surfaceDim = Color(0xFFDBD9E0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2FA),
    surfaceContainer = Color(0xFFEFEDF4),
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE4E1E9),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFBAC3FF),
    onPrimary = Color(0xFF08218A),
    primaryContainer = Color(0xFF293CA0),
    onPrimaryContainer = Color(0xFFDEE0FF),
    inversePrimary = Color(0xFF4355B9),
    secondary = Color(0xFFC3C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF434659),
    onSecondaryContainer = Color(0xFFE0E1F9),
    tertiary = Color(0xFFE6BAD7),
    onTertiary = Color(0xFF44263D),
    tertiaryContainer = Color(0xFF5D3C55),
    onTertiaryContainer = Color(0xFFFFD7F1),
    background = Color(0xFF121318),
    onBackground = Color(0xFFE4E1E9),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    surfaceTint = Color(0xFFBAC3FF),
    inverseSurface = Color(0xFFE4E1E9),
    inverseOnSurface = Color(0xFF303036),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF46464F),
    surfaceBright = Color(0xFF38393F),
    surfaceDim = Color(0xFF121318),
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1B1B21),
    surfaceContainer = Color(0xFF1F1F25),
    surfaceContainerHigh = Color(0xFF29292F),
    surfaceContainerHighest = Color(0xFF34343A),
)

/**
 * Цвета, которых нет в стандартной схеме M3, но которые нужны приложению:
 * статусы корутин на таймлайне, подсветка примеров «плохо / хорошо», палитра потоков.
 * Доступны через `LabTheme.colors`.
 */
@Immutable
data class LabColors(
    /** Корутина выполняется и занимает поток. */
    val running: Color,
    /** Корутина приостановлена — поток свободен. */
    val suspended: Color,
    /** Поток заблокирован (Thread.sleep и т.п.). */
    val blocked: Color,
    /** Корутина упала с ошибкой. */
    val failed: Color,
    /** Фон и текст блоков кода «плохо» / «хорошо» — приглушённые, чтобы код читался. */
    val badContainer: Color,
    val onBadContainer: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    /**
     * Плашка с названием курса на главном экране — у каждого курса свой цвет, чтобы приложения
     * не путались: Compose Lab — красный, Coroutines Lab — фиолетовый Kotlin.
     */
    val composeBadge: Color,
    val onComposeBadge: Color,
    val coroutinesBadge: Color,
    val onCoroutinesBadge: Color,
    /** Различимые цвета для режима «цвет по потокам». */
    val threadPalette: List<Color>,
    /** Подсветка синтаксиса в блоках кода. */
    val code: CodeColors,
)

/** Цвета подсветки кода — близко к стандартным темам Android Studio (Light / Darcula). */
@Immutable
data class CodeColors(
    val keyword: Color,
    val string: Color,
    val comment: Color,
    val number: Color,
    val annotation: Color,
    val function: Color,
)

internal val LightLabColors = LabColors(
    running = Color(0xFF2E7D32),
    suspended = Color(0xFF90A4AE),
    blocked = Color(0xFFEF6C00),
    failed = Color(0xFFC62828),
    badContainer = Color(0xFFFFE4E0),
    onBadContainer = Color(0xFF410002),
    successContainer = Color(0xFFDCF3DC),
    onSuccessContainer = Color(0xFF002106),
    composeBadge = Color(0xFFB3261E),
    onComposeBadge = Color(0xFFFFFFFF),
    coroutinesBadge = Color(0xFF7F52FF),
    onCoroutinesBadge = Color(0xFFFFFFFF),
    threadPalette = listOf(
        Color(0xFF1E88E5), Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFF4511E),
        Color(0xFF6D4C41), Color(0xFFAFB42B), Color(0xFFD81B60), Color(0xFF3949AB),
        Color(0xFF00ACC1), Color(0xFF7CB342),
    ),
    code = CodeColors(
        keyword = Color(0xFF0033B3),
        string = Color(0xFF067D17),
        comment = Color(0xFF7A7A80),
        number = Color(0xFF1750EB),
        annotation = Color(0xFF8A7500),
        function = Color(0xFF00627A),
    ),
)

internal val DarkLabColors = LabColors(
    running = Color(0xFF81C784),
    suspended = Color(0xFF78909C),
    blocked = Color(0xFFFFB74D),
    failed = Color(0xFFFF8A80),
    badContainer = Color(0xFF3A2224),
    onBadContainer = Color(0xFFFFDAD6),
    successContainer = Color(0xFF1F3323),
    onSuccessContainer = Color(0xFFC8F0C9),
    composeBadge = Color(0xFF93000A),
    onComposeBadge = Color(0xFFFFDAD6),
    coroutinesBadge = Color(0xFF5B3BC4),
    onCoroutinesBadge = Color(0xFFEADDFF),
    threadPalette = listOf(
        Color(0xFF64B5F6), Color(0xFFCE93D8), Color(0xFF4DB6AC), Color(0xFFFF8A65),
        Color(0xFFBCAAA4), Color(0xFFDCE775), Color(0xFFF48FB1), Color(0xFF9FA8DA),
        Color(0xFF4DD0E1), Color(0xFFAED581),
    ),
    code = CodeColors(
        keyword = Color(0xFFCF8E6D),
        string = Color(0xFF6AAB73),
        comment = Color(0xFF8C8F96),
        number = Color(0xFF2AACB8),
        annotation = Color(0xFFB3AE60),
        function = Color(0xFF56A8F5),
    ),
)
