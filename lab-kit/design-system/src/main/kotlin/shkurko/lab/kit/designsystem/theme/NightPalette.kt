package shkurko.lab.kit.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Палитры тёмной темы — каждый выбирает себе (главный экран, значок луны на карточке). Светлая тема одна (индиго).
 * Тёплые — чтобы вечером было меньше синего: Янтарь контрастный, Мёд средний, Сепия нейтральная; Индиго — прежняя.
 * Текст чуть приглушён: белый в темноте режет глаза. Значения в духе тёмных схем Material Theme Builder.
 * [key] хранится в настройках: переименовывать [title] можно, [key] — нет.
 */
enum class NightPalette(val key: String, val title: String, val scheme: ColorScheme) {
    Amber(
        "amber",
        "Янтарь",
        nightScheme(
            primary = Tones(0xFFFFB870, 0xFF4A2800, 0xFF6A3C00, 0xFFFFDCBE),
            inversePrimary = 0xFF8B5000,
            secondary = Tones(0xFFE2C0A4, 0xFF412C19, 0xFF5A422D, 0xFFFFDCC2),
            tertiary = Tones(0xFFC3CA94, 0xFF2D330B, 0xFF434A1F, 0xFFDFE6AE),
            neutral = Neutrals(
                background = 0xFF17130F, lowest = 0xFF120E0A, low = 0xFF201B16, container = 0xFF241F1A,
                high = 0xFF2F2924, highest = 0xFF3A342E, bright = 0xFF3F3833, text = 0xFFDCCFC5,
                textVariant = 0xFFC9B6A9, outline = 0xFF9F8D81, variant = 0xFF52443A, inverseText = 0xFF362F29,
            ),
        ),
    ),
    Honey(
        "honey",
        "Мёд",
        nightScheme(
            primary = Tones(0xFFEBC36E, 0xFF3F2E00, 0xFF4E3A14, 0xFFF3DDAF),
            inversePrimary = 0xFF785A00,
            secondary = Tones(0xFFD7C5A0, 0xFF3A2F15, 0xFF52452A, 0xFFF4E0BB),
            tertiary = Tones(0xFFBDCCA3, 0xFF283417, 0xFF3E4A2B, 0xFFD9E8BE),
            neutral = Neutrals(
                background = 0xFF16130B, lowest = 0xFF110E07, low = 0xFF1F1B13, container = 0xFF231F17,
                high = 0xFF2E2A21, highest = 0xFF38342B, bright = 0xFF3D392F, text = 0xFFD9D0C3,
                textVariant = 0xFFC0B6A6, outline = 0xFF989080, variant = 0xFF4D4639, inverseText = 0xFF343027,
            ),
        ),
    ),
    Sepia(
        "sepia",
        "Сепия",
        nightScheme(
            primary = Tones(0xFFE8C9A0, 0xFF3F2D14, 0xFF5E4528, 0xFFFFDDB8),
            inversePrimary = 0xFF6C5B48,
            secondary = Tones(0xFFD0C4B6, 0xFF362F25, 0xFF4D453A, 0xFFEDE0D1),
            tertiary = Tones(0xFFBCCBB5, 0xFF283426, 0xFF3E4A3A, 0xFFD8E8D2),
            neutral = Neutrals(
                background = 0xFF15120F, lowest = 0xFF100D0B, low = 0xFF231E1A, container = 0xFF221E1B,
                high = 0xFF2C2825, highest = 0xFF36322E, bright = 0xFF3B3733, text = 0xFFD6CFC9,
                textVariant = 0xFFC0B8AF, outline = 0xFF978F87, variant = 0xFF4B463F, inverseText = 0xFF33302C,
            ),
        ),
    ),
    Indigo(
        "indigo",
        "Индиго",
        nightScheme(
            primary = Tones(0xFFBAC3FF, 0xFF08218A, 0xFF293CA0, 0xFFDEE0FF),
            inversePrimary = 0xFF4355B9,
            secondary = Tones(0xFFC3C5DD, 0xFF2D2F42, 0xFF434659, 0xFFE0E1F9),
            tertiary = Tones(0xFFE6BAD7, 0xFF44263D, 0xFF5D3C55, 0xFFFFD7F1),
            neutral = Neutrals(
                background = 0xFF121318, lowest = 0xFF0D0E13, low = 0xFF1B1B21, container = 0xFF1F1F25,
                high = 0xFF29292F, highest = 0xFF34343A, bright = 0xFF38393F, text = 0xFFE4E1E9,
                textVariant = 0xFFC7C5D0, outline = 0xFF90909A, variant = 0xFF46464F, inverseText = 0xFF303036,
            ),
        ),
    ),
    ;

    companion object {
        /** Палитра по умолчанию — тёплая, вечером без синего. */
        val Default = Amber

        /** Из сохранённого ключа; неизвестный или пустой — [Default]. */
        fun fromKey(key: String?): NightPalette = entries.firstOrNull { it.key == key } ?: Default
    }
}

/** Цвет и его пара: main / onMain / container / onContainer — по правилу M3 «на X текст цветом onX». */
internal data class Tones(val main: Long, val on: Long, val container: Long, val onContainer: Long)

/** Нейтральные цвета: фон и поверхности от самой тёмной до самой светлой, текст и линии. */
internal data class Neutrals(
    val background: Long,
    val lowest: Long,
    val low: Long,
    val container: Long,
    val high: Long,
    val highest: Long,
    val bright: Long,
    val text: Long,
    val textVariant: Long,
    val outline: Long,
    val variant: Long,
    val inverseText: Long,
)

/** Тёмная схема M3 из тонов: одна функция на все палитры, чтобы не копировать по 30 строк. */
internal fun nightScheme(
    primary: Tones,
    inversePrimary: Long,
    secondary: Tones,
    tertiary: Tones,
    neutral: Neutrals,
): ColorScheme = darkColorScheme(
    primary = Color(primary.main),
    onPrimary = Color(primary.on),
    primaryContainer = Color(primary.container),
    onPrimaryContainer = Color(primary.onContainer),
    inversePrimary = Color(inversePrimary),
    secondary = Color(secondary.main),
    onSecondary = Color(secondary.on),
    secondaryContainer = Color(secondary.container),
    onSecondaryContainer = Color(secondary.onContainer),
    tertiary = Color(tertiary.main),
    onTertiary = Color(tertiary.on),
    tertiaryContainer = Color(tertiary.container),
    onTertiaryContainer = Color(tertiary.onContainer),
    background = Color(neutral.background),
    onBackground = Color(neutral.text),
    surface = Color(neutral.background),
    onSurface = Color(neutral.text),
    surfaceVariant = Color(neutral.variant),
    onSurfaceVariant = Color(neutral.textVariant),
    surfaceTint = Color(primary.main),
    inverseSurface = Color(neutral.text),
    inverseOnSurface = Color(neutral.inverseText),
    outline = Color(neutral.outline),
    outlineVariant = Color(neutral.variant),
    surfaceBright = Color(neutral.bright),
    surfaceDim = Color(neutral.background),
    surfaceContainerLowest = Color(neutral.lowest),
    surfaceContainerLow = Color(neutral.low),
    surfaceContainer = Color(neutral.container),
    surfaceContainerHigh = Color(neutral.high),
    surfaceContainerHighest = Color(neutral.highest),
)
