package shkurko.lab.coroutines.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/*
 * Шрифты по шкале Material 3: display / headline / title / body / label.
 * Правило: в экранах не пишем fontSize = 12.sp, а берём стиль из шкалы —
 * MaterialTheme.typography.bodyMedium и т.п. Так размеры везде согласованы.
 *
 *   headline — заголовок экрана (большая шапка главной)
 *   title    — заголовки карточек и разделов
 *   body     — основной текст
 *   label    — подписи, кнопки, чипы, мелкие пояснения
 *
 * Шрифт — системный (Roboto), как рекомендует Material. Меняем только начертания там,
 * где стандарт слишком «лёгкий» для коротких заголовков.
 */
internal val LabTypography: Typography = Typography().run {
    copy(
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Моноширинные стили: код, лог, имена потоков. Доступны через `LabTheme.codeTypography`. */
@Immutable
data class CodeTypography(
    /** Блоки кода в Best practices. */
    val code: TextStyle,
    /** Строки лога и подписи на таймлайне — компактнее. */
    val log: TextStyle,
)

internal val LabCodeTypography = CodeTypography(
    code = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp),
    log = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp),
)
